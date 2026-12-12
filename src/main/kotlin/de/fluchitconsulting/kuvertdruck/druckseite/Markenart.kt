package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.bogen.Marke
import de.fluchitconsulting.kuvertdruck.kuvert.Zone
import de.fluchitconsulting.kuvertdruck.kuvert.fitsFrankierzone

/** Ob eine Marke Absender und Empfänger trägt, und die Zone, in die sie ohne `--zone` kommt. */
enum class Markenart(val zone: Zone) {
    MIT_ANSCHRIFT(Zone.LESEZONE),
    OHNE_ANSCHRIFT(Zone.FRANKIERZONE),
    ;

    companion object {
        /** Die Größe entscheidet, nicht der Text auf der Marke (ADR-0007). */
        fun of(marke: Marke): Markenart = if (fitsFrankierzone(marke.widthMm, marke.heightMm)) OHNE_ANSCHRIFT else MIT_ANSCHRIFT
    }
}
