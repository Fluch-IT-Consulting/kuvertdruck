package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.path
import java.nio.file.Files
import kotlin.io.path.exists
import kotlin.io.path.nameWithoutExtension

class GenerateCommand(private val environment: Environment) : CoreCliktCommand(name = "erzeuge") {
    private val bogen by argument("bogen", help = "Das PDF der Post mit den Marken")
        .path(mustExist = true, canBeDir = false, mustBeReadable = true)
    private val selection by SelectionOptions()
    private val number by markeNumberOption()
    private val output by option("-o", "--ausgabe", help = "Die Datei mit den Druckseiten; ohne die Angabe <bogen>.kuvert.pdf")
        .path(canBeDir = false)

    override fun help(context: Context) = "Erzeugt aus einem Bogen je Marke eine Druckseite und schreibt sie in eine PDF-Datei."

    override fun run() {
        val placement = selection.select(environment).placement
        val target = output ?: bogen.resolveSibling("${bogen.nameWithoutExtension}.kuvert.pdf")
        if (target.exists() && Files.isSameFile(target, bogen)) fail("Die Druckseiten würden den Bogen $bogen überschreiben.")
        val empfaenger = writeDruckseiten(bogen, number, placement, target)
        echo(target.toString())
        empfaenger.forEachIndexed { index, lines -> echo(druckseiteLine(index + 1, lines)) }
    }
}
