package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.bogen.Marke
import de.fluchitconsulting.kuvertdruck.bogen.empfaenger
import de.fluchitconsulting.kuvertdruck.bogen.findMarken
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
import org.apache.pdfbox.Loader
import org.apache.pdfbox.multipdf.LayerUtility
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject
import org.apache.pdfbox.util.Matrix
import java.awt.geom.AffineTransform
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Path

/** Ein Bogen, aus dem keine Druckseiten werden; die Meldung ist für den Benutzer. */
class DruckseitenException(message: String) : RuntimeException(message)

/** Die [number]-te Seite der erzeugten Datei, ab 1, mit dem Empfänger ihrer Marke; leer, wenn er nicht erkannt ist. */
data class Druckseite(val number: Int, val empfaenger: List<String>)

/** Die Druckseiten als fertiges PDF und, in derselben Reihenfolge, was auf jeder steht. */
class Druckseiten(val pdf: ByteArray, val pages: List<Druckseite>)

/**
 * Je Marke des [bogen] eine Druckseite, alle oder nur die [number]-te in der Druckreihenfolge der Post. Scheitert
 * mit [DruckseitenException], bevor etwas entsteht, wenn der Bogen nicht taugt oder eine Marke nicht passt.
 */
fun druckseiten(bogen: Path, placement: KuvertPlacement, number: Int? = null): Druckseiten =
    loadBogen(bogen).use { document ->
        val marken = chooseMarken(findMarken(document), number, bogen)
        checkUpright(document, marken)
        checkFits(marken, placement)
        val pages = marken.mapIndexed { index, marke -> Druckseite(index + 1, empfaenger(document, marke)) }
        Druckseiten(render(document, marken, placement), pages)
    }

private fun loadBogen(path: Path): PDDocument =
    try {
        Loader.loadPDF(path.toFile())
    } catch (e: IOException) {
        fail("$path ist kein lesbares PDF: ${e.message}")
    }

/** Alle Marken des Bogens oder nur die [number]-te; ohne Marke gibt es keine Druckseite. */
private fun chooseMarken(marken: List<Marke>, number: Int?, bogen: Path): List<Marke> {
    if (marken.isEmpty()) fail("$bogen trägt keine Schnittmarken und damit keine Marke.")
    if (number == null) return marken
    val chosen = marken.getOrNull(number - 1) ?: fail("Marke $number gibt es nicht; $bogen trägt ${marken.size}.")
    return listOf(chosen)
}

/** Die Erkennung liest die Seite, wie sie im PDF steht; eine mit /Rotate gedrehte stünde quer auf dem Kuvert. */
private fun checkUpright(bogen: PDDocument, marken: List<Marke>) {
    val rotated = marken.map { it.pageIndex }.distinct().filter { bogen.getPage(it).rotation % 360 != 0 }
    if (rotated.isNotEmpty()) fail("Seite ${rotated.joinToString { "${it + 1}" }} des Bogens ist gedreht; das kann Kuvertdruck nicht.")
}

private fun checkFits(marken: List<Marke>, placement: KuvertPlacement) {
    val all = marken.flatMap { placement.problems(it.widthMm, it.heightMm) }.distinct()
    if (all.isNotEmpty()) fail(all.joinToString("\n"))
}

private fun fail(message: String): Nothing = throw DruckseitenException(message)

/**
 * Je Marke eine A4-Druckseite: die Seite des Bogens als Vektorgrafik im Maßstab 1:1, so verschoben und gedreht,
 * dass die Marke an ihrer Markenlage auf dem Kuvert liegt, und auf den Inhalt der Marke beschnitten (ADR-0003).
 *
 * Gespeichert, nicht als Dokument: Die Seiten verweisen auf Inhalte des [bogen], und der wird danach geschlossen.
 */
private fun render(bogen: PDDocument, marken: List<Marke>, placement: KuvertPlacement): ByteArray =
    PDDocument().use { result ->
        val layers = LayerUtility(result)
        val forms = mutableMapOf<Int, PDFormXObject>()
        for (marke in marken) {
            val form = forms.getOrPut(marke.pageIndex) { importPage(layers, bogen, marke.pageIndex) }
            val page = PDPage(PDRectangle.A4)
            result.addPage(page)
            PDPageContentStream(result, page).use { stream ->
                stream.transform(Matrix(bogenToPage(marke, placement)))
                stream.addRect(
                    (marke.left + marke.inset).toFloat(),
                    (marke.bottom + marke.inset).toFloat(),
                    (marke.width - 2 * marke.inset).toFloat(),
                    (marke.height - 2 * marke.inset).toFloat(),
                )
                stream.clip()
                stream.drawForm(form)
            }
        }
        ByteArrayOutputStream().also { result.save(it) }.toByteArray()
    }

/**
 * Die Seite als Form in ihren eigenen Koordinaten, wie sie die Erkennung der Marken sieht. `importPageAsForm` legt
 * sonst eine Matrix darüber, die eine Seitenbox außerhalb von 0,0 verschiebt; die Marke landete daneben.
 */
private fun importPage(layers: LayerUtility, bogen: PDDocument, pageIndex: Int): PDFormXObject =
    layers.importPageAsForm(bogen, pageIndex).apply { setMatrix(AffineTransform()) }

/** Seitenkoordinaten des Bogens in PDF-Punkten → Seitenkoordinaten der Druckseite, über das Kuvert in mm. */
internal fun bogenToPage(marke: Marke, placement: KuvertPlacement): AffineTransform {
    val k = PT_PER_MM
    val onKuvert = placement.markeOnKuvert(marke.widthMm, marke.heightMm)
    // Der Bogen zählt y nach oben, das Kuvert v nach unten.
    val bogenToKuvert = AffineTransform(1 / k, 0.0, 0.0, -1 / k, onKuvert.x - marke.left / k, onKuvert.y + marke.top / k)
    return placement.toPage().apply { concatenate(bogenToKuvert) }
}
