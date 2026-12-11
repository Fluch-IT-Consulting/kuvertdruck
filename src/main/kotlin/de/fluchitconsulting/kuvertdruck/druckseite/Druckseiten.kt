package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.bogen.Marke
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
import org.apache.pdfbox.multipdf.LayerUtility
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject
import org.apache.pdfbox.util.Matrix
import java.awt.geom.AffineTransform

/**
 * Je Marke eine A4-Druckseite: die Seite des Bogens als Vektorgrafik im Maßstab 1:1, so verschoben und gedreht,
 * dass die Marke an ihrer Markenlage auf dem Kuvert liegt, und auf den Inhalt der Marke beschnitten (ADR-0003).
 *
 * Das Ergebnis verweist auf Inhalte des [bogen]; der muss offen bleiben, bis es gespeichert ist.
 */
fun druckseiten(bogen: PDDocument, marken: List<Marke>, placement: KuvertPlacement): PDDocument {
    val result = PDDocument()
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
    return result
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
