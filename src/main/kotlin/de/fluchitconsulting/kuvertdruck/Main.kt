package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.core.PrintHelpMessage
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.core.parse
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.options.versionOption
import de.fluchitconsulting.kuvertdruck.druckseite.DruckseitenException
import de.fluchitconsulting.kuvertdruck.printer.PrinterException
import de.fluchitconsulting.kuvertdruck.settings.SettingsException
import java.io.IOException
import java.io.PrintStream
import kotlin.system.exitProcess

// execute() bekommt die Kanäle gereicht und liefert den Exitcode, damit sich der ganze Weg ohne Prozess testet.
fun main(args: Array<String>) {
    exitProcess(execute(args, System.out, System.err, Environment.system()))
}

/**
 * parse() statt Clikts main(), das auch im Fehlerfall mit 0 endet. Was nicht mit 0 endet, steht auf stderr; dafür
 * ein eigener Ausgeber, weil `clikt-core` den Parameter `err` ignoriert.
 */
fun execute(args: Array<String>, out: PrintStream, err: PrintStream, environment: Environment): Int {
    val command = KuvertdruckCommand(environment)
    command.context {
        // Unterkommandos erben den Ausgeber, er gilt also für das ganze Programm.
        echoMessage = { _, message, trailingNewline, toErr ->
            val stream = if (toErr) err else out
            if (trailingNewline) stream.println(message) else stream.print(message)
        }
    }
    return try {
        command.parse(args)
        0
    } catch (e: CliktError) {
        command.getFormattedHelp(e)?.let { command.echo(it, err = e.statusCode != 0) }
        e.statusCode
    } catch (e: SettingsException) {
        err.println(e.message)
        1
    } catch (e: PrinterException) {
        err.println(e.message)
        1
    } catch (e: DruckseitenException) {
        err.println(e.message)
        1
    } catch (e: IOException) {
        err.println("Lesen oder Schreiben ist gescheitert: ${e.message}")
        1
    }
}

/** Bricht den Aufruf mit einer Meldung auf stderr und dem Exitcode 1 ab. */
internal fun fail(message: String): Nothing = throw CliktError(message, statusCode = 1)

/** Aus `version` in build.gradle.kts, als Ressource. Fehlt sie, ist das Programm falsch gebaut. */
private fun programVersion(): String {
    val path = "/kuvertdruck.version"
    return checkNotNull(KuvertdruckCommand::class.java.getResource(path)) {
        "$path fehlt – das Programm wurde ohne generateVersionResource gebaut"
    }.readText().trim()
}

/** Ohne Unterkommando zeigt das Programm die Hilfe und endet mit 1; Clikts `PrintHelpMessage` endet sonst mit 0. */
class KuvertdruckCommand(environment: Environment) : CoreCliktCommand(name = "kuvertdruck") {
    override val invokeWithoutSubcommand = true

    init {
        versionOption(
            programVersion(),
            help = "Die Fassung des Programms ausgeben und beenden",
            message = { "kuvertdruck $it" },
        )
        subcommands(
            GenerateCommand(environment),
            PrintCommand(environment),
            TestseiteCommand(environment),
            EinmessenCommand(environment),
            ProfileCommand(environment),
            FormatsCommand(environment),
        )
    }

    override fun help(context: Context) = "Druckt Internetmarken der Deutschen Post direkt auf Kuverts."

    override fun run() {
        if (currentContext.invokedSubcommand == null) {
            throw PrintHelpMessage(currentContext, statusCode = 1)
        }
    }
}
