package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.types.path
import de.fluchitconsulting.kuvertdruck.druckseite.druckseiten
import de.fluchitconsulting.kuvertdruck.printer.Cups

/** Ein Unterkommando je Art von Ergebnis: Dieses hinterlässt keine Datei, sondern einen Druckauftrag (#7). */
class PrintCommand(private val environment: Environment) : CoreCliktCommand(name = "drucke") {
    private val bogen by argument("bogen", help = "Das PDF der Post mit den Marken")
        .path(mustExist = true, canBeDir = false, mustBeReadable = true)
    private val selection by SelectionOptions()
    private val number by markeNumberOption()

    override fun help(context: Context) = "Druckt aus einem Bogen je Marke eine Druckseite auf den Drucker des Profils."

    override fun run() {
        val chosen = selection.select(environment)
        val druckseiten = druckseiten(bogen, chosen.placement, number)
        Cups(environment.runner).print(druckseiten.pdf, chosen.printJob())
        druckseiten.pages.forEach { echo(druckseiteLine(it)) }
        echo(insertHint(chosen))
    }
}
