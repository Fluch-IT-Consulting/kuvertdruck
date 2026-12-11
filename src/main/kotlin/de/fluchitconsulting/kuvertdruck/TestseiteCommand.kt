package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import de.fluchitconsulting.kuvertdruck.druckseite.testseite
import de.fluchitconsulting.kuvertdruck.printer.Cups

/** Die CUPS-Papiersorte für den Probedruck mit Umriss auf Normalpapier. */
const val PLAIN_MEDIA_TYPE = "Plain"

/** Ihr Zweck ist der Ausdruck, also druckt sie direkt (#9). */
class TestseiteCommand(private val environment: Environment) : CoreCliktCommand(name = "testseite") {
    private val selection by SelectionOptions()
    private val outline by option(
        "--umriss",
        help = "Auch den Umriss des Kuverts drucken, für einen Probedruck auf Normalpapier",
    ).flag()

    override fun help(context: Context) =
        "Druckt eine Testseite auf ein Kuvert: einen Rahmen 10 mm innerhalb seiner Kanten und den Platz der Marke."

    override fun run() {
        val chosen = selection.select(environment)
        chosen.placement.trayProblem()?.let { fail(it) }
        val job = chosen.printJob().let { if (outline) it.copy(mediaType = PLAIN_MEDIA_TYPE) else it }
        withTemporaryPdf { temporary ->
            testseite(chosen.placement, outline).use { saveReplacing(it, temporary) }
            Cups(environment.runner).print(temporary, job)
        }
        echo("Testseite für ${chosen.placement.format}, ${chosen.placement.einzug.description}, an ${job.printer}.")
        if (outline) {
            echo("Normalpapier mittig in Fach ${job.tray} einlegen, dann ein Kuvert auf den Umriss legen und prüfen, ob alles passt.")
        } else {
            echo(insertHint(chosen))
            echo(
                "Dann den Abstand des Rahmens zu jeder Kante messen und: kuvertdruck einmessen " +
                    "--profil ${chosen.profileName} --kuvert ${chosen.placement.format.name} --links L --rechts R --oben O --unten U",
            )
        }
    }
}
