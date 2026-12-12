package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.bogen.Marke
import de.fluchitconsulting.kuvertdruck.kuvert.MarkeSize
import de.fluchitconsulting.kuvertdruck.kuvert.fitsFrankierzone

/** Ob eine Marke Absender und Empfänger trägt. */
internal enum class Markenart {
    MIT_ANSCHRIFT,
    OHNE_ANSCHRIFT,
    ;

    companion object {
        /** Die Größe entscheidet, nicht der Text auf der Marke (ADR-0007). */
        fun of(marke: Marke): Markenart = if (fitsFrankierzone(marke.size)) OHNE_ANSCHRIFT else MIT_ANSCHRIFT
    }
}

internal val Marke.size: MarkeSize get() = MarkeSize(widthMm, heightMm)
