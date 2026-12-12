package de.fluchitconsulting.kuvertdruck.kuvert

import de.fluchitconsulting.kuvertdruck.units.formatMm

/** Abstand der Marke vom rechten und vom oberen Rand des Kuverts, in Leserichtung und in mm. */
data class Markenlage(val rightMm: Double, val topMm: Double) {
    override fun toString() = "${rightMm.formatMm()} mm von rechts, ${topMm.formatMm()} mm von oben"
}

/**
 * Ein Kuvert in Leserichtung: [widthMm] von links nach rechts, [heightMm] von oben nach unten. [markenlage] gilt in
 * der Lesezone; wo eine Marke sitzt, sagt [markenlageIn].
 */
data class Kuvertformat(val name: String, val widthMm: Double, val heightMm: Double, val markenlage: Markenlage) {
    val size: String get() = "${widthMm.formatMm()} × ${heightMm.formatMm()} mm"

    fun markenlageIn(zone: Zone): Markenlage =
        when (zone) {
            Zone.FRANKIERZONE -> FRANKIERZONE_MARKENLAGE
            Zone.LESEZONE -> markenlage
        }

    override fun toString() = "$name ($size)"

    companion object {
        /**
         * Die Markenlage folgt docs/recherche/markenlage.md, Abschnitt 3.3: 20 mm von rechts, die Unterkante der
         * Marke 20 mm über der des Kuverts. Wer sie ändert, prüft dort Lesezone und Codierzone nach.
         */
        val BUILT_IN: List<Kuvertformat> =
            listOf(
                Kuvertformat("DL", 220.0, 110.0, Markenlage(20.0, 43.0)),
                Kuvertformat("C6", 162.0, 114.0, Markenlage(20.0, 47.0)),
                Kuvertformat("C6/5", 229.0, 114.0, Markenlage(20.0, 47.0)),
                Kuvertformat("C5", 229.0, 162.0, Markenlage(20.0, 95.0)),
                Kuvertformat("B6", 176.0, 125.0, Markenlage(20.0, 58.0)),
            )
    }
}
