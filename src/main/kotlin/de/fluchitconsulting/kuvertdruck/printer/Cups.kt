package de.fluchitconsulting.kuvertdruck.printer

import java.io.IOException
import java.nio.file.Path

/** Die Meldung ist für den Benutzer. */
class PrinterException(message: String) : RuntimeException(message)

data class ProcessResult(val exitCode: Int, val output: String)

/** Tests ersetzen ihn, damit nie wirklich gedruckt wird. */
fun interface CommandRunner {
    /** Wirft [IOException], wenn es das Programm nicht gibt. */
    fun run(command: List<String>): ProcessResult
}

object SystemCommandRunner : CommandRunner {
    override fun run(command: List<String>): ProcessResult {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        val output =
            process.inputStream
                .bufferedReader()
                .readText()
                .trim()
        return ProcessResult(process.waitFor(), output)
    }
}

data class PrintJob(val printer: String, val tray: String, val mediaType: String)

/**
 * Der Aufruf von `lp` mit den festen Optionen aus ADR-0002: Keine Skalierung und keine Zentrierung bleibt dem
 * Treiber überlassen, sonst verschiebt sich die Marke gegenüber dem eingemessenen Versatz.
 */
fun lpCommand(file: Path, job: PrintJob): List<String> =
    listOf("lp", "-d", job.printer) +
        listOf(
            "media=A4",
            "InputSlot=${job.tray}",
            "MediaType=${job.mediaType}",
            "sides=one-sided",
            "print-scaling=none",
        ).flatMap { listOf("-o", it) } +
        file.toString()

/** Drucken und Drucker prüfen über die Kommandos von CUPS. */
class Cups(private val runner: CommandRunner) {
    fun print(file: Path, job: PrintJob) {
        val result = run(lpCommand(file, job))
        if (result.exitCode != 0) {
            throw PrinterException("Der Druckauftrag an ${job.printer} ist gescheitert (lp: ${result.exitCode}). ${result.output}".trim())
        }
    }

    /** Bricht ab, wenn CUPS den Drucker nicht kennt. */
    fun requirePrinter(printer: String) {
        val result = run(listOf("lpstat", "-p", printer))
        if (result.exitCode != 0) {
            throw PrinterException("CUPS findet den Drucker „$printer“ nicht; lpstat -p nennt die vorhandenen. ${result.output}".trim())
        }
    }

    private fun run(command: List<String>): ProcessResult =
        try {
            runner.run(command)
        } catch (e: IOException) {
            throw PrinterException(
                "${command.first()} lässt sich nicht starten (${e.message}). Kuvertdruck braucht dafür CUPS, das es unter macOS und Linux gibt.",
            )
        }
}
