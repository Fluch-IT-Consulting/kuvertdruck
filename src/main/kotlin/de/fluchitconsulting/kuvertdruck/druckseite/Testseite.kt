package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.kuvert.FRAME_INSET_MM
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.MARKE_HEIGHT_MM
import de.fluchitconsulting.kuvertdruck.kuvert.MARKE_WIDTH_MM
import de.fluchitconsulting.kuvertdruck.kuvert.MarkePlacement
import de.fluchitconsulting.kuvertdruck.kuvert.MarkeSize
import de.fluchitconsulting.kuvertdruck.kuvert.Zone
import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
import de.fluchitconsulting.kuvertdruck.units.formatMm
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.pdfbox.util.Matrix
import java.awt.geom.AffineTransform
import java.awt.geom.Point2D
import java.awt.geom.Rectangle2D
import java.io.ByteArrayOutputStream

/**
 * Die Testseite zum Einmessen: ein Rahmen genau [FRAME_INSET_MM] innerhalb der Kuvertkanten, der Platz der Marke mit
 * Beschriftung in Leserichtung und eine kurze Anleitung. Nichts liegt außerhalb des Kuverts, damit kein Toner
 * daneben geht; nur mit [outline] kommt der Umriss des Kuverts dazu, für einen Probedruck auf Normalpapier.
 */
fun testseite(placement: KuvertPlacement, outline: Boolean): ByteArray =
    PDDocument().use { document ->
        val page = PDPage(PDRectangle.A4)
        document.addPage(page)
        PDPageContentStream(document, page).use { stream ->
            val canvas = KuvertCanvas(stream, placement.toPage())
            val format = placement.format
            val kuvert = Rectangle2D.Double(0.0, 0.0, format.widthMm, format.heightMm)
            if (outline) canvas.dashedRect(kuvert)
            canvas.frame(kuvert)
            // Passt die Marke nicht, bleibt ihr Platz weg; zum Einmessen genügt der Rahmen.
            (placement.place(MarkeSize(MARKE_WIDTH_MM, MARKE_HEIGHT_MM), Zone.LESEZONE) as? MarkePlacement.Placed)
                ?.let { canvas.markePlace(it.onKuvert) }
            canvas.instructions(placement, outline)
        }
        ByteArrayOutputStream().also { document.save(it) }.toByteArray()
    }

private class TextStyle(val font: PDType1Font, val size: Float)

private val HEADING = TextStyle(PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 9f)
private val LABEL = TextStyle(PDType1Font(Standard14Fonts.FontName.HELVETICA), 7f)
private val INSTRUCTION_HEADING = TextStyle(PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 6.5f)
private val INSTRUCTION = TextStyle(PDType1Font(Standard14Fonts.FontName.HELVETICA), 6.5f)

/** Zeilenabstand der Anleitung in mm. */
private const val LEADING_MM = 3.6

/** Zeichnet in Kuvertkoordinaten (mm, v nach unten) auf die Druckseite. */
private class KuvertCanvas(private val stream: PDPageContentStream, private val toPage: AffineTransform) {
    fun frame(kuvert: Rectangle2D) {
        val i = FRAME_INSET_MM
        stream.setLineWidth(0.5f)
        rect(Rectangle2D.Double(kuvert.minX + i, kuvert.minY + i, kuvert.width - 2 * i, kuvert.height - 2 * i))
        stream.stroke()
    }

    fun dashedRect(rect: Rectangle2D) {
        stream.saveGraphicsState()
        stream.setLineWidth(0.5f)
        stream.setLineDashPattern(floatArrayOf(3f, 3f), 0f)
        rect(rect)
        stream.stroke()
        stream.restoreGraphicsState()
    }

    fun markePlace(marke: Rectangle2D) {
        stream.setLineWidth(1f)
        rect(marke)
        line(point(marke.minX, marke.minY), point(marke.maxX, marke.maxY))
        line(point(marke.minX, marke.maxY), point(marke.maxX, marke.minY))
        stream.stroke()
        // Über dem Platz, nicht darin: Dort kreuzen ihn die Diagonalen.
        text(point(marke.minX, marke.minY - 4.5), HEADING, "MARKE")
        text(point(marke.minX + 15, marke.minY - 4.5), LABEL, "${marke.width.formatMm()} × ${marke.height.formatMm()} mm")
    }

    fun instructions(placement: KuvertPlacement, outline: Boolean) {
        val heading = "Testseite ${placement.format}, ${placement.einzug.description}"
        val versatz = "Versatz x ${placement.versatz.xMm.formatMm()} mm, y ${placement.versatz.yMm.formatMm()} mm"
        // Auf Normalpapier liegt der Rahmen immer 10 mm im Umriss; einmessen lässt sich nur auf einem Kuvert.
        val lines =
            if (outline) {
                listOf(versatz, "Probedruck auf Normalpapier: Ein Kuvert auf den Umriss legen und prüfen, ob alles passt.")
            } else {
                listOf(
                    versatz,
                    "Den Abstand des Rahmens zu jeder Kante messen, dann:",
                    "kuvertdruck einmessen --links L --rechts R --oben O --unten U",
                )
            }
        val left = FRAME_INSET_MM + 3
        val top = FRAME_INSET_MM + 5
        text(point(left, top), INSTRUCTION_HEADING, heading)
        lines.forEachIndexed { index, line -> text(point(left, top + (index + 1) * LEADING_MM), INSTRUCTION, line) }
    }

    private fun point(u: Double, v: Double): Point2D = Point2D.Double(u, v)

    /** Ein geschlossener Pfad, damit die Ecken verbunden sind. */
    private fun rect(r: Rectangle2D) {
        val corners =
            listOf(point(r.minX, r.minY), point(r.maxX, r.minY), point(r.maxX, r.maxY), point(r.minX, r.maxY))
                .map { toPage.transform(it, null) }
        stream.moveTo(corners.first().x.toFloat(), corners.first().y.toFloat())
        corners.drop(1).forEach { stream.lineTo(it.x.toFloat(), it.y.toFloat()) }
        stream.closePath()
    }

    private fun line(from: Point2D, to: Point2D) {
        val a = toPage.transform(from, null)
        val b = toPage.transform(to, null)
        stream.moveTo(a.x.toFloat(), a.y.toFloat())
        stream.lineTo(b.x.toFloat(), b.y.toFloat())
    }

    /** In Leserichtung des Kuverts: v zeigt nach unten, also wird y gespiegelt. */
    private fun text(at: Point2D, style: TextStyle, text: String) {
        val matrix =
            AffineTransform(toPage).apply {
                translate(at.x, at.y)
                scale(1 / PT_PER_MM, -1 / PT_PER_MM)
            }
        stream.beginText()
        stream.setFont(style.font, style.size)
        stream.setTextMatrix(Matrix(matrix))
        stream.showText(text)
        stream.endText()
    }
}
