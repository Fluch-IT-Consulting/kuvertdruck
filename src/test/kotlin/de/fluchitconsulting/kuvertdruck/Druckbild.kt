package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.MarkePlacement
import de.fluchitconsulting.kuvertdruck.kuvert.MarkeSize
import de.fluchitconsulting.kuvertdruck.kuvert.Zone
import org.apache.pdfbox.Loader
import org.apache.pdfbox.rendering.ImageType
import org.apache.pdfbox.rendering.PDFRenderer
import java.awt.geom.Point2D

/** Ab hier gilt ein Pixel als bedruckt; 0 ist Schwarz. */
private const val INK_BELOW = 160

/**
 * In welcher Zone eine Marke der Größe [size] auf der [page]-ten Druckseite (ab 0) sitzt: die
 * Mitte dessen, was gedruckt wird, aufs Kuvert zurückgerechnet. Null, wenn sie in keiner oder in beiden läge.
 */
fun zoneOnPage(pdf: ByteArray, page: Int, placement: KuvertPlacement, size: MarkeSize): Zone? {
    val onKuvert = placement.toPage().inverseTransform(inkCentre(pdf, page), null)
    return Zone.entries.singleOrNull { (placement.place(size, it) as? MarkePlacement.Placed)?.onKuvert?.contains(onKuvert) == true }
}

/** Die Mitte der bedruckten Fläche in PDF-Punkten, Ursprung unten links; bei 72 dpi ist ein Pixel ein Punkt. */
private fun inkCentre(pdf: ByteArray, page: Int): Point2D {
    val image = Loader.loadPDF(pdf).use { PDFRenderer(it).renderImageWithDPI(page, 72f, ImageType.GRAY) }
    val inked =
        (0 until image.width).flatMap { x ->
            (0 until image.height).filter { y -> image.raster.getSample(x, y, 0) < INK_BELOW }.map { y -> x to y }
        }
    check(inked.isNotEmpty()) { "Druckseite ${page + 1} ist leer" }
    val x = (inked.minOf { it.first } + inked.maxOf { it.first } + 1) / 2.0
    val y = (inked.minOf { it.second } + inked.maxOf { it.second } + 1) / 2.0
    return Point2D.Double(x, image.height - y)
}
