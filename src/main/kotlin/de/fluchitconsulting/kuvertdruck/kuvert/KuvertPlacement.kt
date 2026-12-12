package de.fluchitconsulting.kuvertdruck.kuvert

import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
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
    private val trayWidthMm: Double get() = if (einzug.shortEdgeLeads) format.heightMm else format.widthMm

    /** Die Länge in Einzugsrichtung, also auf der Druckseite von oben nach unten. */
    private val feedLengthMm: Double get() = if (einzug.shortEdgeLeads) format.widthMm else format.heightMm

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

    /**
     * Wo eine Marke dieser [size] auf dem Kuvert sitzt: in der [zone], ohne die Angabe in der, die ihre Größe vorgibt
     * (ADR-0007). Ob das Kuvert ins Fach passt, sagt [trayProblem].
     */
    fun place(size: MarkeSize, zone: Zone? = null): MarkePlacement {
        val chosen = zone ?: Zone.forSize(size)
        val onKuvert = markeOnKuvert(size, chosen)
        val problems = listOfNotNull(markeOffKuvert(onKuvert, chosen), markeOffPage(onKuvert))
        return if (problems.isEmpty()) MarkePlacement.Placed(chosen, onKuvert, toPage()) else MarkePlacement.Rejected(problems)
    }

    /** Ob das Kuvert mit diesem Einzug ins Fach und auf die A4-Seite passt; null, wenn ja. */
    fun trayProblem(): PlacementProblem? =
        when {
            trayWidthMm > MAX_TRAY_WIDTH_MM -> PlacementProblem.TooWideForTray(format, einzug, trayWidthMm)
            feedLengthMm > A4_HEIGHT_MM -> PlacementProblem.LongerThanPage(format, einzug, feedLengthMm)
            else -> null
        }

    private fun markeOnKuvert(size: MarkeSize, zone: Zone): Rectangle2D {
        val markenlage = format.markenlageIn(zone)
        return Rectangle2D.Double(format.widthMm - markenlage.rightMm - size.widthMm, markenlage.topMm, size.widthMm, size.heightMm)
    }

    private fun markeOffKuvert(marke: Rectangle2D, zone: Zone): PlacementProblem? =
        if (Rectangle2D.Double(0.0, 0.0, format.widthMm, format.heightMm).contains(marke)) {
            null
        } else {
            PlacementProblem.MarkeOffKuvert(format, zone, marke.width, marke.height)
        }

    private fun markeOffPage(marke: Rectangle2D): PlacementProblem? {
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
            PlacementProblem.MarkeOffPage
        }
    }
}
