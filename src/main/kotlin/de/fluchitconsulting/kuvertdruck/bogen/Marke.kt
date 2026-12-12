package de.fluchitconsulting.kuvertdruck.bogen

import de.fluchitconsulting.kuvertdruck.units.ptToMm
import java.awt.geom.Rectangle2D

/**
 * Eine Marke auf einer Seite des Bogens: das Rechteck durch die Mittelpunkte ihrer vier Schnittmarken, in
 * PDF-Punkten mit dem Ursprung unten links. Die Arme der Schnittmarken liegen auf seinen Kanten; [content] ist, was
 * davon innen bleibt, wenn von den Armen nichts mehr übrig ist.
 */
data class Marke(
    val pageIndex: Int,
    val left: Double,
    val bottom: Double,
    val right: Double,
    val top: Double,
    private val inset: Double,
) {
    val width: Double get() = right - left
    val height: Double get() = top - bottom
    val widthMm: Double get() = width.ptToMm()
    val heightMm: Double get() = height.ptToMm()

    /** Der Inhalt der Marke ohne die Arme ihrer Schnittmarken, in Bogenkoordinaten, y nach oben (ADR-0003). */
    val content: Rectangle2D get() = Rectangle2D.Double(left + inset, bottom + inset, width - 2 * inset, height - 2 * inset)
}
