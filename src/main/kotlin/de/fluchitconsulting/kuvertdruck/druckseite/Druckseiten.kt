package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.bogen.Marke
import de.fluchitconsulting.kuvertdruck.bogen.empfaenger
import de.fluchitconsulting.kuvertdruck.bogen.findMarken
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.MarkePlacement
import de.fluchitconsulting.kuvertdruck.kuvert.Zone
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

/** Ein Bogen, aus dem keine Druckseiten werden; die Meldung ist für den Benutzer. */
class DruckseitenException(message: String) : RuntimeException(message)

/**
 * Die [number]-te Seite der erzeugten Datei, ab 1, mit der Art und dem Empfänger ihrer Marke. Leer ist er, wenn er
 * nicht erkannt ist oder die Marke ohne Anschrift ist.
 */
data class Druckseite(val number: Int, val markenart: Markenart, val empfaenger: List<String>)

/** Die Druckseiten als fertiges PDF und, in derselben Reihenfolge, was auf jeder steht. */
class Druckseiten(val pdf: ByteArray, val pages: List<Druckseite>)

/** Eine Marke des Bogens und wo sie auf die Druckseite kommt: Bogenkoordinaten → Seitenkoordinaten der Druckseite. */
private class PlacedMarke(val marke: Marke, val bogenToPage: AffineTransform)

/**
 * Je Marke des [bogen], dem PDF der Post, eine Druckseite, alle oder nur die [number]-te in der Druckreihenfolge der
 * Post. Jede Marke kommt in die Zone ihrer Art, mit [zone] alle in diese. Scheitert mit [DruckseitenException], bevor
 * etwas entsteht, wenn der Bogen nicht taugt oder eine Marke nicht passt.
 */
fun druckseiten(bogen: ByteArray, placement: KuvertPlacement, number: Int? = null, zone: Zone? = null): Druckseiten =
    loadBogen(bogen).use { document ->
        val marken = chooseMarken(findMarken(document), number)
        checkUpright(document, marken)
        val placed = placeAll(marken, placement, zone)
        val pages =
            marken.mapIndexed {
                index,
                marke,
                ->
                Markenart.of(marke).let { Druckseite(index + 1, it, empfaengerOf(document, marke, it)) }
            }
        Druckseiten(render(document, placed), pages)
    }

/** Auf einer Marke ohne Anschrift läse ADR-0004 die Codezeilen als Empfänger. */
private fun empfaengerOf(bogen: PDDocument, marke: Marke, art: Markenart): List<String> =
    when (art) {
        Markenart.MIT_ANSCHRIFT -> empfaenger(bogen, marke)
        Markenart.OHNE_ANSCHRIFT -> emptyList()
    }

private fun loadBogen(pdf: ByteArray): PDDocument =
    try {
        Loader.loadPDF(pdf)
    } catch (e: IOException) {
        fail("Der Bogen ist kein lesbares PDF: ${e.message}")
    }

/** Alle Marken des Bogens oder nur die [number]-te; ohne Marke gibt es keine Druckseite. */
private fun chooseMarken(marken: List<Marke>, number: Int?): List<Marke> {
    if (marken.isEmpty()) fail("Der Bogen trägt keine Schnittmarken und damit keine Marke.")
    if (number == null) return marken
    val chosen = marken.getOrNull(number - 1) ?: fail("Marke $number gibt es nicht; der Bogen trägt ${marken.size}.")
    return listOf(chosen)
}

/** Die Erkennung liest die Seite, wie sie im PDF steht; eine mit /Rotate gedrehte stünde quer auf dem Kuvert. */
private fun checkUpright(bogen: PDDocument, marken: List<Marke>) {
    val rotated = marken.map { it.pageIndex }.distinct().filter { bogen.getPage(it).rotation % 360 != 0 }
    if (rotated.isNotEmpty()) fail("Seite ${rotated.joinToString { "${it + 1}" }} des Bogens ist gedreht; das kann Kuvertdruck nicht.")
}

/** Jede Marke auf ihren Platz; passt eine nicht, nennt die Meldung die Probleme aller. */
private fun placeAll(marken: List<Marke>, placement: KuvertPlacement, zone: Zone?): List<PlacedMarke> {
    val placements = marken.map { placement.place(it.size, zone) }
    val problems = placements.filterIsInstance<MarkePlacement.Rejected>().flatMap { it.problems }.distinct()
    if (problems.isNotEmpty()) fail(problems.joinToString("\n") { it.message })
    return marken.zip(placements.filterIsInstance<MarkePlacement.Placed>()) { marke, placed ->
        PlacedMarke(marke, bogenToPage(marke, placed))
    }
}

private fun fail(message: String): Nothing = throw DruckseitenException(message)

/**
 * Je Marke eine A4-Druckseite: die Seite des Bogens als Vektorgrafik im Maßstab 1:1, so verschoben und gedreht,
 * dass die Marke an der Markenlage ihrer Zone auf dem Kuvert liegt, und auf den Inhalt der Marke beschnitten (ADR-0003).
 *
 * Gespeichert, nicht als Dokument: Die Seiten verweisen auf Inhalte des [bogen], und der wird danach geschlossen.
 */
private fun render(bogen: PDDocument, marken: List<PlacedMarke>): ByteArray =
    PDDocument().use { result ->
        val layers = LayerUtility(result)
        val forms = mutableMapOf<Int, PDFormXObject>()
        for (placed in marken) {
            val marke = placed.marke
            val form = forms.getOrPut(marke.pageIndex) { importPage(layers, bogen, marke.pageIndex) }
            val page = PDPage(PDRectangle.A4)
            result.addPage(page)
            PDPageContentStream(result, page).use { stream ->
                stream.transform(Matrix(placed.bogenToPage))
                val content = marke.content
                stream.addRect(content.x.toFloat(), content.y.toFloat(), content.width.toFloat(), content.height.toFloat())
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

/** Seitenkoordinaten des Bogens in PDF-Punkten → Seitenkoordinaten der Druckseite, über die Marke in mm. */
private fun bogenToPage(marke: Marke, placed: MarkePlacement.Placed): AffineTransform {
    val k = PT_PER_MM
    // Der Bogen zählt y nach oben, die Marke v nach unten.
    val bogenToMarke = AffineTransform(1 / k, 0.0, 0.0, -1 / k, -marke.left / k, marke.top / k)
    return placed.toPage().apply { concatenate(bogenToMarke) }
}
