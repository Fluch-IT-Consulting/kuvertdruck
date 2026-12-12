package de.fluchitconsulting.kuvertdruck.kuvert

import de.fluchitconsulting.kuvertdruck.units.formatMm

/** Warum ein Kuvert so nicht bedruckt werden kann; [message] ist für den Benutzer. */
sealed interface PlacementProblem {
    val message: String

    /** Eine Marke dieser Größe ragt an der Markenlage der [zone] über das Kuvert hinaus. */
    data class MarkeOffKuvert(
        val format: Kuvertformat,
        val zone: Zone,
        val markeWidthMm: Double,
        val markeHeightMm: Double,
    ) : PlacementProblem {
        override val message: String
            get() =
                "Eine Marke von ${markeWidthMm.formatMm()} × ${markeHeightMm.formatMm()} mm passt in der ${zone.description} " +
                    "mit der Markenlage ${format.markenlageIn(zone)} nicht auf das $format."
    }

    /** Der Versatz schiebt die Marke teilweise von der A4-Seite. */
    data object MarkeOffPage : PlacementProblem {
        override val message = "Die Marke läge mit diesem Versatz teilweise außerhalb der A4-Seite."
    }

    /** Quer zum Einzug ist das Kuvert breiter als das Fach. */
    data class TooWideForTray(val format: Kuvertformat, val einzug: Einzug, val trayWidthMm: Double) : PlacementProblem {
        override val message: String
            get() =
                "$format passt mit ${einzug.description} nicht ins Fach: quer zum Einzug ${trayWidthMm.formatMm()} mm breit, " +
                    "ins Fach passen höchstens ${MAX_TRAY_WIDTH_MM.formatMm()} mm."
    }

    /** In Einzugsrichtung ist das Kuvert länger als die A4-Seite. */
    data class LongerThanPage(val format: Kuvertformat, val einzug: Einzug, val feedLengthMm: Double) : PlacementProblem {
        override val message: String
            get() =
                "$format ist mit ${einzug.description} ${feedLengthMm.formatMm()} mm lang, länger als die A4-Seite " +
                    "(${A4_HEIGHT_MM.formatMm()} mm)."
    }
}
