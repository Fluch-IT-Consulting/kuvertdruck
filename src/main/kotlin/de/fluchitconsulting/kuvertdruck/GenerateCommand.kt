package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.path
import de.fluchitconsulting.kuvertdruck.druckseite.druckseiten
import de.fluchitconsulting.kuvertdruck.printer.Viewer
import de.fluchitconsulting.kuvertdruck.printer.printDialogHint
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
    private val show by option(
        "--zeigen",
        help = "Die Datei danach im Betrachter des Systems öffnen, um über dessen Druckdialog zu drucken",
    ).flag()

    override fun help(context: Context) = "Erzeugt aus einem Bogen je Marke eine Druckseite und schreibt sie in eine PDF-Datei."

    override fun run() {
        val chosen = selection.select(environment)
        val placement = chosen.placement
        val target = output ?: bogen.resolveSibling("${bogen.nameWithoutExtension}.kuvert.pdf")
        if (target.exists() && Files.isSameFile(target, bogen)) fail("Die Druckseiten würden den Bogen $bogen überschreiben.")
        val viewer = Viewer(environment.runner, environment.osName)
        // Vor dem Schreiben: Auf einem System ohne Betrachter soll --zeigen gar nicht erst anfangen.
        if (show) viewer.requireSupported()
        val druckseiten = druckseiten(bogen, placement, number)
        saveReplacing(druckseiten.pdf, target)
        echo(target.toString())
        druckseiten.pages.forEach { echo(druckseiteLine(it)) }
        if (show) {
            echo(printDialogHint(chosen.profile.tray, chosen.profile.mediaType), err = true)
            echo(insertHint(chosen), err = true)
            viewer.show(target)
        }
    }
}
