package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.convert
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import de.fluchitconsulting.kuvertdruck.kuvert.FrameDistances
import de.fluchitconsulting.kuvertdruck.kuvert.corrected
import de.fluchitconsulting.kuvertdruck.kuvert.sizeWarnings
import de.fluchitconsulting.kuvertdruck.settings.withVersatz
import de.fluchitconsulting.kuvertdruck.units.formatMm

private const val MAX_DISTANCE_MM = 100.0

class EinmessenCommand(private val environment: Environment) : CoreCliktCommand(name = "einmessen") {
    private val selection by SelectionOptions()
    private val left by distance("--links", "linken")
    private val right by distance("--rechts", "rechten")
    private val top by distance("--oben", "oberen")
    private val bottom by distance("--unten", "unteren")

    override fun help(context: Context) =
        "Rechnet aus den gemessenen Abständen des Rahmens der Testseite den Versatz und speichert ihn im Druckerprofil."

    /** Mit Komma oder Punkt, wie man es abliest; nur, was auf einem Kuvert gemessen sein kann. */
    private fun distance(name: String, edge: String) =
        option(name, metavar = "MM", help = "Abstand des Rahmens zur $edge Kante des Kuverts, in mm")
            .convert("MM") { text ->
                text.replace(',', '.').toDoubleOrNull()?.takeIf { it in 0.0..MAX_DISTANCE_MM }
                    ?: fail("„$text“ ist kein Abstand zwischen 0 und ${MAX_DISTANCE_MM.formatMm()} mm.")
            }.required()

    override fun run() {
        val chosen = selection.select(environment)
        val format = chosen.placement.format
        val measured = FrameDistances(left, right, top, bottom)
        sizeWarnings(format, measured).forEach { echo("Warnung: ${it.message}", err = true) }
        val old = chosen.placement.versatz
        val new = old.corrected(measured)
        environment.settingsFile.update { it.withVersatz(chosen.profileName, format.name, new) }
        echo("Versatz für ${format.name} im Druckerprofil ${chosen.profileName}:")
        echo("  x ${old.xMm.formatMm()} → ${new.xMm.formatMm()} mm")
        echo("  y ${old.yMm.formatMm()} → ${new.yMm.formatMm()} mm")
        echo("Vor dem nächsten Einmessen eine neue Testseite drucken: Sie zeigt den neuen Versatz.")
    }
}
