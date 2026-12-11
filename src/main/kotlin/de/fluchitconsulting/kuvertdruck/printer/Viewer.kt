package de.fluchitconsulting.kuvertdruck.printer

import java.io.IOException
import java.nio.file.Path

/** Öffnet eine PDF-Datei im Betrachter des Systems, damit sie über dessen Druckdialog gedruckt wird (#10). */
class Viewer(private val runner: CommandRunner, private val osName: String) {
    /** Bricht ab, wenn es auf diesem System keinen Betrachter gibt; das Gegenstück zu [Cups.requirePrinter]. */
    fun requireSupported() {
        program()
    }

    /** Absolut, damit ein Dateiname, der mit - beginnt, nicht als Option gilt. */
    fun command(file: Path): List<String> = program() + file.toAbsolutePath().toString()

    private fun program(): List<String> =
        when {
            osName.startsWith("Mac") -> listOf("open", "-a", "Preview")
            osName.startsWith("Linux") -> listOf("xdg-open")
            else -> throw PrinterException("--zeigen gibt es nur unter macOS und Linux, nicht unter $osName.")
        }

    fun show(file: Path) {
        val command = command(file)
        val result =
            try {
                runner.launch(command)
            } catch (e: IOException) {
                throw PrinterException("${command.first()} lässt sich nicht starten: ${e.message}")
            }
        if (result.exitCode != 0) {
            throw PrinterException("${command.first()} ist mit ${result.exitCode} gescheitert. ${result.output}".trim())
        }
    }
}
