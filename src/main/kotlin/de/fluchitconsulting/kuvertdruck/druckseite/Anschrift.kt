package de.fluchitconsulting.kuvertdruck.druckseite

/** Was eine Druckseite über die Anschrift ihrer Marke weiß. */
sealed interface Anschrift {
    /** Eine Marke ohne Anschrift: Sie passt in die Frankierzone (ADR-0007) und hat keinen Empfänger. */
    data object Ohne : Anschrift

    /** Eine Marke mit Anschrift, deren Empfänger sich lesen ließ, Zeile für Zeile. */
    data class Erkannt(val empfaenger: List<String>) : Anschrift {
        init {
            require(empfaenger.isNotEmpty()) { "ein erkannter Empfänger hat mindestens eine Zeile" }
        }
    }

    /** Eine Marke mit Anschrift, deren Empfänger sich nicht lesen ließ; die Druckseite entsteht trotzdem (#6). */
    data object NichtErkannt : Anschrift
}
