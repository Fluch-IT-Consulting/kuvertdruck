package de.fluchitconsulting.kuvertdruck.kuvert

/** Die Zone der Post, in der eine Marke auf dem Kuvert sitzt (ADR-0007). */
enum class Zone(val cliName: String, val description: String) {
    FRANKIERZONE("frankierzone", "Frankierzone"),
    LESEZONE("lesezone", "Lesezone"),
    ;

    internal companion object {
        /** Die Zone, in die eine Marke dieser Größe ohne `--zone` kommt (ADR-0007). */
        fun forSize(size: MarkeSize): Zone = if (fitsFrankierzone(size)) FRANKIERZONE else LESEZONE
    }
}

const val FRANKIERZONE_WIDTH_MM = 74.0
const val FRANKIERZONE_HEIGHT_MM = 40.0

/** Für jedes Kuvertformat dieselbe, weil die Post die Frankierzone von der rechten oberen Ecke aus misst (ADR-0007). */
val FRANKIERZONE_MARKENLAGE = Markenlage(10.0, 5.0)

/** Rundungsreste aus der Umrechnung von PDF-Punkten; ohne sie fiele eine Marke von genau 74 × 40 mm heraus. */
private const val SIZE_TOLERANCE_MM = 0.01

/** Ob eine Marke dieser Größe in die Frankierzone passt; verglichen wird die Größe, nicht die gesetzte Lage (ADR-0007). */
fun fitsFrankierzone(size: MarkeSize): Boolean =
    size.widthMm <= FRANKIERZONE_WIDTH_MM + SIZE_TOLERANCE_MM && size.heightMm <= FRANKIERZONE_HEIGHT_MM + SIZE_TOLERANCE_MM
