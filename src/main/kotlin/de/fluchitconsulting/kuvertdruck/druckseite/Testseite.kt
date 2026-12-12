package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.FRAME_INSET_MM
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.MARKE_HEIGHT_MM
import de.fluchitconsulting.kuvertdruck.kuvert.MARKE_WIDTH_MM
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
 * Wie weit der Maßstab an jedem Rand vom Rahmen zur Kante hin reicht, in mm (#28). Was über [FRAME_INSET_MM] liegt,
 * liegt hinter der Sollkante und geht auch auf einem genau eingemessenen Drucker neben das Kuvert: Mehr als 1 mm
 * darüber gibt das Toner auf die Walze.
 */
internal const val SCALE_FROM_MM = 7.0
internal const val SCALE_TO_MM = 11.0

/**
 * Die Testseite zum Einmessen: ein Rahmen genau [FRAME_INSET_MM] innerhalb der Kuvertkanten, an jedem Rand außer
 * dem vorausgehenden ein Maßstab zum Ablesen des Abstands, der Platz der Marke mit Beschriftung in Leserichtung und
 * eine kurze Anleitung. Außerhalb des Kuverts liegen nur die Striche der Maßstäbe über [FRAME_INSET_MM], damit sonst
 * kein Toner daneben geht; nur mit [outline] kommt der Umriss des Kuverts dazu, für einen Probedruck auf Normalpapier.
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
            canvas.scales(kuvert, placement.einzug)
            canvas.markePlace(placement.markeOnKuvert(MARKE_WIDTH_MM, MARKE_HEIGHT_MM))
            canvas.instructions(placement, outline)
        }
        ByteArrayOutputStream().also { document.save(it) }.toByteArray()
    }

private class TextStyle(val font: PDType1Font, val size: Float) {
    fun widthMm(text: String): Double = font.getStringWidth(text) / GLYPH_UNITS_PER_EM * size / PT_PER_MM

    /** Die Höhe der Versalien und Ziffern; die Schriften der Standard 14 bringen sie immer mit. */
    val capHeightMm: Double get() = checkNotNull(font.fontDescriptor).capHeight / GLYPH_UNITS_PER_EM * size / PT_PER_MM
}

/** Glyphenmaße stehen in Tausendsteln der Schriftgröße. */
private const val GLYPH_UNITS_PER_EM = 1000.0

private val HEADING = TextStyle(PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 9f)
private val LABEL = TextStyle(PDType1Font(Standard14Fonts.FontName.HELVETICA), 7f)
private val INSTRUCTION_HEADING = TextStyle(PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 6.5f)
private val INSTRUCTION = TextStyle(PDType1Font(Standard14Fonts.FontName.HELVETICA), 6.5f)
private val SCALE_LABEL = TextStyle(PDType1Font(Standard14Fonts.FontName.HELVETICA), 4.5f)

/** Halbe Länge der Striche des Maßstabs und Abstand der Zahlen zu ihnen, in mm. */
private const val LONG_TICK_HALF_MM = 1.5
private const val SHORT_TICK_HALF_MM = 0.75
private const val LABEL_GAP_MM = 0.5
private const val TICK_STEP_MM = 0.5

/**
 * Ein Rand des Kuverts, von der Mitte seiner Kante aus: [inward] zeigt zum Rahmen, [along] die Kante entlang. [leadsWith]
 * ist der Einzug, bei dem diese Kante vorausgeht.
 */
private class Rim(val leadsWith: Einzug, private val middle: Point2D, private val inward: Point2D, private val along: Point2D) {
    /** Oben und unten läuft die Kante waagrecht, der Maßstab also senkrecht. */
    val isHorizontal: Boolean get() = along.x != 0.0

    /** Der Punkt [distanceMm] vom Rahmen zur Kante hin und [alongMm] neben der Mitte des Maßstabs. */
    fun at(
        distanceMm: Double,
        alongMm: Double,
    ): Point2D {
        val depth = FRAME_INSET_MM - distanceMm
        return Point2D.Double(middle.x + inward.x * depth + along.x * alongMm, middle.y + inward.y * depth + along.y * alongMm)
    }
}

private fun rims(kuvert: Rectangle2D): List<Rim> {
    val horizontal = Point2D.Double(1.0, 0.0)
    val vertical = Point2D.Double(0.0, 1.0)
    return listOf(
        Rim(Einzug.TOP, Point2D.Double(kuvert.centerX, kuvert.minY), vertical, horizontal),
        Rim(Einzug.BOTTOM, Point2D.Double(kuvert.centerX, kuvert.maxY), Point2D.Double(0.0, -1.0), horizontal),
        Rim(Einzug.LEFT, Point2D.Double(kuvert.minX, kuvert.centerY), horizontal, vertical),
        Rim(Einzug.RIGHT, Point2D.Double(kuvert.maxX, kuvert.centerY), Point2D.Double(-1.0, 0.0), vertical),
    )
}

/** Von der Glyphe zum Kuvert: aufrecht in Leserichtung, oder von unten nach oben zu lesen. */
private val UPRIGHT = AffineTransform(1.0, 0.0, 0.0, -1.0, 0.0, 0.0)
private val TURNED = AffineTransform(0.0, -1.0, -1.0, 0.0, 0.0, 0.0)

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

    /** Je Rand Striche alle 0,5 mm von [SCALE_FROM_MM] bis [SCALE_TO_MM] ab dem Rahmen, lang an jedem ganzen. */
    fun scales(
        kuvert: Rectangle2D,
        einzug: Einzug,
    ) {
        stream.setLineWidth(0.3f)
        val ticks = (0..((SCALE_TO_MM - SCALE_FROM_MM) / TICK_STEP_MM).toInt()).map { SCALE_FROM_MM + it * TICK_STEP_MM }
        // Nicht an der vorausgehenden Kante: Sie ist die Oberkante der Seite (ADR-0001), und deren obere gut 4 mm
        // bedruckt kaum ein Laserdrucker – der HP 600 laut PPD 12 pt. Dort bleibt das Lineal.
        val rims = rims(kuvert).filter { it.leadsWith != einzug }
        rims.forEach { rim ->
            ticks.forEach { d ->
                val half = if (d % 1.0 == 0.0) LONG_TICK_HALF_MM else SHORT_TICK_HALF_MM
                line(rim.at(d, -half), rim.at(d, half))
            }
        }
        // Erst nach dem Strich: Text mitten in einem offenen Pfad ist im PDF nicht erlaubt.
        stream.stroke()
        // Zahlen nur bis zum Rahmenabstand: Was darüber steht, läge neben einem genau getroffenen Kuvert.
        rims.forEach { rim -> (SCALE_FROM_MM.toInt()..FRAME_INSET_MM.toInt()).forEach { mm -> scaleLabel(rim, mm) } }
    }

    /**
     * Die Zahl abwechselnd auf beiden Seiten des Maßstabs, sonst stießen die Zahlen aneinander. Sie liegt zum Rahmen hin
     * an ihrem Strich, damit auch die 10 auf dem Kuvert steht. Entlang des Maßstabs nimmt sie nur ihre Versalhöhe ein:
     * Am linken und rechten Rand ist sie dafür um 90° gedreht, in Leserichtung liefen dort 10 und 8 zu „108“ zusammen.
     */
    private fun scaleLabel(
        rim: Rim,
        mm: Int,
    ) {
        val label = mm.toString()
        val widthMm = SCALE_LABEL.widthMm(label)
        val capMm = SCALE_LABEL.capHeightMm
        val side = if (mm % 2 == 0) 1.0 else -1.0
        val center = rim.at(mm - capMm / 2, side * (LONG_TICK_HALF_MM + LABEL_GAP_MM + widthMm / 2))
        if (rim.isHorizontal) {
            text(point(center.x - widthMm / 2, center.y + capMm / 2), SCALE_LABEL, label)
        } else {
            text(point(center.x + capMm / 2, center.y + widthMm / 2), SCALE_LABEL, label, TURNED)
        }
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
                    "Abstand des Rahmens zu jeder Kante: am Maßstab den letzten ganz sichtbaren Strich ablesen;",
                    "an der vorausgehenden Kante und außerhalb von ${SCALE_FROM_MM.formatMm()} bis ${SCALE_TO_MM.formatMm()} mm " +
                        "mit dem Lineal messen, dann:",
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

    /** In Leserichtung des Kuverts, sofern [glyphToKuvert] nicht dreht: v zeigt nach unten, also wird y gespiegelt. */
    private fun text(
        at: Point2D,
        style: TextStyle,
        text: String,
        glyphToKuvert: AffineTransform = UPRIGHT,
    ) {
        val matrix =
            AffineTransform(toPage).apply {
                translate(at.x, at.y)
                concatenate(glyphToKuvert)
                scale(1 / PT_PER_MM, 1 / PT_PER_MM)
            }
        stream.beginText()
        stream.setFont(style.font, style.size)
        stream.setTextMatrix(Matrix(matrix))
        stream.showText(text)
        stream.endText()
    }
}
