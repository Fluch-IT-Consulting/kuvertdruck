package de.fluchitconsulting.kuvertdruck.kuvert

import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
import de.fluchitconsulting.kuvertdruck.units.formatMm
import java.awt.geom.AffineTransform
import java.awt.geom.Rectangle2D

const val A4_WIDTH_MM = 210.0
const val A4_HEIGHT_MM = 297.0

/** So breit darf ein Kuvert quer zum Einzug sein, damit es ins Fach passt. */
const val MAX_TRAY_WIDTH_MM = 216.0

/** Rundungsreste der Umrechnung, in PDF-Punkten. */
private const val PAGE_TOLERANCE = 0.01

/**
 * Wie ein Kuvert auf der Druckseite liegt (ADR-0001): mittig, die vorausgehende Kante oben, um den [versatz]
 * verschoben.
 *
 * Kuvertkoordinaten gelten in Leserichtung, in mm: u nach rechts, v nach unten, Ursprung in der linken oberen Ecke.
 */
data class KuvertPlacement(val format: Kuvertformat, val einzug: Einzug, val versatz: Versatz = Versatz()) {
    /** Die Breite quer zum Einzug, also auf der Druckseite von links nach rechts. */
    val trayWidthMm: Double get() = if (einzug.shortEdgeLeads) format.heightMm else format.widthMm

    /** Kuvertkoordinaten in mm → Seitenkoordinaten der A4-Seite in PDF-Punkten, mit dem Ursprung unten links. */
    fun toPage(): AffineTransform {
        val k = PT_PER_MM
        val pageTop = A4_HEIGHT_MM * k
        val left = (A4_WIDTH_MM - trayWidthMm) / 2 * k
        val w = format.widthMm * k
        val h = format.heightMm * k
        // AffineTransform(m00, m10, m01, m11, m02, m12): x = m00·u + m01·v + m02, y = m10·u + m11·v + m12
        val transform =
            when (einzug) {
                Einzug.TOP -> AffineTransform(k, 0.0, 0.0, -k, left, pageTop)
                Einzug.BOTTOM -> AffineTransform(-k, 0.0, 0.0, k, left + w, pageTop - h)
                Einzug.LEFT -> AffineTransform(0.0, -k, -k, 0.0, left + h, pageTop)
                Einzug.RIGHT -> AffineTransform(0.0, k, k, 0.0, left, pageTop - w)
            }
        transform.translate(versatz.xMm, versatz.yMm)
        return transform
    }

    /** Wo eine Marke dieser Größe nach der Markenlage auf dem Kuvert sitzt, in Kuvertkoordinaten. */
    fun markeOnKuvert(widthMm: Double, heightMm: Double): Rectangle2D.Double =
        Rectangle2D.Double(format.widthMm - format.markenlage.rightMm - widthMm, format.markenlage.topMm, widthMm, heightMm)

    /**
     * Was eine Druckseite mit einer Marke dieser Größe verhindert; leer, wenn sie geht. Ob das Kuvert ins Fach passt,
     * sagt [trayProblem].
     */
    fun problems(widthMm: Double, heightMm: Double): List<String> {
        val marke = markeOnKuvert(widthMm, heightMm)
        return listOfNotNull(markeOffKuvert(marke), markeOffPage(marke))
    }

    /** Die Länge in Einzugsrichtung, also auf der Druckseite von oben nach unten. */
    val feedLengthMm: Double get() = if (einzug.shortEdgeLeads) format.widthMm else format.heightMm

    /** Ob das Kuvert mit diesem Einzug ins Fach und auf die A4-Seite passt; null, wenn ja. */
    fun trayProblem(): String? =
        when {
            trayWidthMm > MAX_TRAY_WIDTH_MM -> {
                "$format passt mit ${einzug.description} nicht ins Fach: quer zum Einzug ${trayWidthMm.formatMm()} mm breit, " +
                    "ins Fach passen höchstens ${MAX_TRAY_WIDTH_MM.formatMm()} mm."
            }
            feedLengthMm > A4_HEIGHT_MM -> {
                "$format ist mit ${einzug.description} ${feedLengthMm.formatMm()} mm lang, länger als die A4-Seite " +
                    "(${A4_HEIGHT_MM.formatMm()} mm)."
            }
            else -> {
                null
            }
        }

    private fun markeOffKuvert(marke: Rectangle2D): String? =
        if (Rectangle2D.Double(0.0, 0.0, format.widthMm, format.heightMm).contains(marke)) {
            null
        } else {
            "Eine Marke von ${marke.width.formatMm()} × ${marke.height.formatMm()} mm passt mit der Markenlage " +
                "${format.markenlage} nicht auf das $format."
        }

    private fun markeOffPage(marke: Rectangle2D): String? {
        val page =
            Rectangle2D.Double(
                -PAGE_TOLERANCE,
                -PAGE_TOLERANCE,
                A4_WIDTH_MM * PT_PER_MM + 2 * PAGE_TOLERANCE,
                A4_HEIGHT_MM * PT_PER_MM + 2 * PAGE_TOLERANCE,
            )
        return if (page.contains(toPage().createTransformedShape(marke).bounds2D)) {
            null
        } else {
            "Die Marke läge mit diesem Versatz teilweise außerhalb der A4-Seite."
        }
    }
}
