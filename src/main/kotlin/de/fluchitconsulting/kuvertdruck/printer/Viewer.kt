package de.fluchitconsulting.kuvertdruck.printer

import java.io.IOException
import java.nio.file.Path

/** Öffnet eine PDF-Datei im Betrachter des Systems, damit sie über dessen Druckdialog gedruckt wird (#10). */
class Viewer(private val runner: CommandRunner, private val osName: String) {
    /** Absolut, damit ein Dateiname, der mit - beginnt, nicht als Option gilt. */
    fun command(file: Path): List<String> =
        when {
            osName.startsWith("Mac") -> listOf("open", "-a", "Preview", file.toAbsolutePath().toString())
            osName.startsWith("Linux") -> listOf("xdg-open", file.toAbsolutePath().toString())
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

/**
 * Ohne diese Einstellungen im Druckdialog stimmt die eingemessene Lage nicht (ADR-0002). Der Dialog zeigt Fach und
 * Papiersorte mit den Texten des Treibers; die Schlüsselwörter aus dem Profil nennt `lpoptions -l`.
 */
fun printDialogHint(tray: String, mediaType: String) =
    "Im Druckdialog: Papierformat A4, „Skalieren: 100 %“ statt „Einpassen“, einseitig, Fach und Papiersorte wie im " +
        "Druckerprofil (InputSlot $tray, MediaType $mediaType) – sonst stimmt die eingemessene Lage nicht."
