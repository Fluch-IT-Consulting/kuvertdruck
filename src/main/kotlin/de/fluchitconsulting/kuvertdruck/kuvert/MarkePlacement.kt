package de.fluchitconsulting.kuvertdruck.kuvert

import java.awt.geom.AffineTransform
import java.awt.geom.Rectangle2D

/** Die Größe einer Marke in mm; mehr braucht ihre Lage auf dem Kuvert nicht von ihr. */
data class MarkeSize(val widthMm: Double, val heightMm: Double)

/** Wo eine Marke auf dem Kuvert und damit auf der Druckseite sitzt, oder warum sie dort nicht sitzen kann. */
sealed interface MarkePlacement {
    /** Die Marke sitzt in der [zone], auf dem Kuvert als [onKuvert] in Kuvertkoordinaten. */
    data class Placed(val zone: Zone, val onKuvert: Rectangle2D, private val kuvertToPage: AffineTransform) : MarkePlacement {
        /** Eigene Koordinaten der Marke in mm, Ursprung oben links, v nach unten → Seitenkoordinaten der Druckseite. */
        fun toPage(): AffineTransform = AffineTransform(kuvertToPage).apply { translate(onKuvert.x, onKuvert.y) }
    }

    /** Die Marke kann so nicht gedruckt werden; jedes Problem nennt den Grund für den Benutzer. */
    data class Rejected(val problems: List<PlacementProblem>) : MarkePlacement
}
