package de.fluchitconsulting.kuvertdruck.kuvert

import de.fluchitconsulting.kuvertdruck.units.formatMm
import kotlin.math.abs
import kotlin.math.roundToLong

/** So groß ist eine Marke der Post; die Testseite zeigt ihren Platz. */
const val MARKE_WIDTH_MM = 90.0
const val MARKE_HEIGHT_MM = 47.0

/** So weit liegt der Rahmen der Testseite innerhalb der Kanten des Kuverts. */
const val FRAME_INSET_MM = 10.0

/** Ab dieser Abweichung von 2 × [FRAME_INSET_MM] misst das Kuvert vermutlich anders als sein Format. */
private const val SIZE_TOLERANCE_MM = 1.0

/** Die gemessenen Abstände vom Rahmen der Testseite zu den Kanten des Kuverts, in Leserichtung und in mm. */
data class FrameDistances(val leftMm: Double, val rightMm: Double, val topMm: Double, val bottomMm: Double)

/**
 * Der Korrekturschritt aus #9: Liegt der Rahmen um d zu weit rechts, misst man links 10 + d und rechts 10 − d, und
 * (rechts − links) / 2 = −d schiebt ihn zurück; senkrecht ebenso.
 */
fun Versatz.corrected(measured: FrameDistances): Versatz =
    Versatz(
        hundredths(xMm + (measured.rightMm - measured.leftMm) / 2),
        hundredths(yMm + (measured.bottomMm - measured.topMm) / 2),
    )

/** Genauer misst niemand; ohne Runden stünde 0.10000000000000053 in einer Datei, die Menschen lesen. */
private fun hundredths(mm: Double): Double = (mm * 100).roundToLong() / 100.0

/**
 * Passen die Abstände nicht zu den Maßen des Formats, misst das Kuvert vermutlich anders. Gerechnet wird trotzdem;
 * die Warnung sagt, welche Maße die Messung nahelegt.
 */
fun sizeWarnings(format: Kuvertformat, measured: FrameDistances): List<String> =
    listOfNotNull(
        sizeWarning("breit", format.widthMm, measured.leftMm + measured.rightMm),
        sizeWarning("hoch", format.heightMm, measured.topMm + measured.bottomMm),
    )

private fun sizeWarning(dimension: String, expectedMm: Double, marginsMm: Double): String? {
    val deviation = marginsMm - 2 * FRAME_INSET_MM
    if (abs(deviation) <= SIZE_TOLERANCE_MM) return null
    return "Das Kuvert ist vermutlich ${(expectedMm + deviation).formatMm()} statt ${expectedMm.formatMm()} mm $dimension."
}
