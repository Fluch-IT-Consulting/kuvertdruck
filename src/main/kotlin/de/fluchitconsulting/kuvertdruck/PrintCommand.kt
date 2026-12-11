package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.types.path
import de.fluchitconsulting.kuvertdruck.printer.Cups
import de.fluchitconsulting.kuvertdruck.printer.PrintJob
import de.fluchitconsulting.kuvertdruck.settings.Selection
import java.nio.file.Files

/** Ein Unterkommando je Art von Ergebnis: Dieses hinterlässt keine Datei, sondern einen Druckauftrag (#7). */
class PrintCommand(private val environment: Environment) : CoreCliktCommand(name = "drucke") {
    private val bogen by argument("bogen", help = "Das PDF der Post mit den Marken")
        .path(mustExist = true, canBeDir = false, mustBeReadable = true)
    private val selection by SelectionOptions()
    private val number by markeNumberOption()

    override fun help(context: Context) = "Druckt aus einem Bogen je Marke eine Druckseite auf den Drucker des Profils."

    override fun run() {
        val chosen = selection.select(environment)
        val temporary = Files.createTempFile("kuvertdruck-", ".pdf")
        // Die Datei trägt Anschriften und gültiges Porto; finally läuft bei Ctrl-C nicht, deleteOnExit schon.
        temporary.toFile().deleteOnExit()
        try {
            val empfaenger = writeDruckseiten(bogen, number, chosen.placement, temporary)
            Cups(environment.runner).print(temporary, chosen.printJob())
            empfaenger.forEachIndexed { index, lines -> echo(druckseiteLine(index + 1, lines)) }
            echo(insertHint(chosen))
        } finally {
            Files.deleteIfExists(temporary)
        }
    }
}

internal fun Selection.printJob() = PrintJob(profile.printer, profile.tray, profile.mediaType)

/** Wie die Kuverts in den Drucker kommen; nur so trifft der eingemessene Versatz. */
internal fun insertHint(selection: Selection): String =
    "Kuverts ${selection.placement.format.name} mittig in Fach ${selection.profile.tray} einlegen, " +
        "${selection.placement.einzug.description}."
