package de.fluchitconsulting.kuvertdruck.bogen

import de.fluchitconsulting.kuvertdruck.units.ptToMm

/**
 * Eine Marke auf einer Seite des Bogens: das Rechteck durch die Mittelpunkte ihrer vier Schnittmarken, in
 * PDF-Punkten mit dem Ursprung unten links. Die Arme der Schnittmarken liegen auf seinen Kanten; um [inset] nach
 * innen gerückt bleibt von ihnen nichts, und was darin liegt, ist der Inhalt der Marke.
 */
data class Marke(
    val pageIndex: Int,
    val left: Double,
    val bottom: Double,
    val right: Double,
    val top: Double,
    val inset: Double,
) {
    val width: Double get() = right - left
    val height: Double get() = top - bottom
    val widthMm: Double get() = width.ptToMm()
    val heightMm: Double get() = height.ptToMm()
}
