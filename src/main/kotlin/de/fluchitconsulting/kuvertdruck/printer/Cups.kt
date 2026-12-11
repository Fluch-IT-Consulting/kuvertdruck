package de.fluchitconsulting.kuvertdruck.printer

import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.io.path.writeBytes

/** Die Meldung ist für den Benutzer. */
class PrinterException(message: String) : RuntimeException(message)

data class ProcessResult(val exitCode: Int, val output: String)

/** Tests ersetzen ihn, damit nie wirklich gedruckt oder geöffnet wird. */
fun interface CommandRunner {
    /** Wirft [IOException], wenn es das Programm nicht gibt. */
    fun run(command: List<String>): ProcessResult

    /**
     * Startet ein Programm, das weiterlaufen darf, etwa einen Betrachter. Endet es binnen kurzem mit einem Fehler, ist
     * das das Ergebnis; läuft es noch, gilt es als gestartet.
     */
    fun launch(command: List<String>): ProcessResult = run(command)
}

/** So lange wartet [SystemCommandRunner.launch], ob ein gestartetes Programm gleich wieder scheitert. */
private const val LAUNCH_GRACE_SECONDS = 5L

object SystemCommandRunner : CommandRunner {
    // xdg-open ohne Desktop hält den Betrachter im Vordergrund; mit seiner Ausgabe an einer Pipe warteten wir, bis
    // er geschlossen ist.
    override fun launch(command: List<String>): ProcessResult {
        val process =
            ProcessBuilder(command)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start()
        val ended = process.waitFor(LAUNCH_GRACE_SECONDS, TimeUnit.SECONDS)
        return ProcessResult(if (ended) process.exitValue() else 0, "")
    }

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

/** Die CUPS-Papiersorte für den Probedruck mit Umriss auf Normalpapier. */
const val PLAIN_MEDIA_TYPE = "Plain"

data class PrintJob(val printer: String, val tray: String, val mediaType: String)

/**
 * Der Aufruf von `lp` mit den festen Optionen aus ADR-0002: Keine Skalierung und keine Zentrierung bleibt dem
 * Treiber überlassen, sonst verschiebt sich die Marke gegenüber dem eingemessenen Versatz.
 *
 * Eine neue Option gehört auch in [printDialogHint]: Wer über den Betrachter druckt, muss sie im Dialog wählen.
 */
private fun lpCommand(file: Path, job: PrintJob): List<String> =
    listOf("lp", "-d", job.printer) +
        listOf(
            "media=A4",
            "InputSlot=${job.tray}",
            "MediaType=${job.mediaType}",
            "sides=one-sided",
            "print-scaling=none",
        ).flatMap { listOf("-o", it) } +
        file.toString()

/**
 * Was im Druckdialog des Betrachters zu wählen ist, damit er druckt wie [lpCommand] (ADR-0002). Der Dialog zeigt Fach
 * und Papiersorte mit den Texten des Treibers; die Schlüsselwörter aus dem Profil nennt `lpoptions -l`.
 */
fun printDialogHint(tray: String, mediaType: String) =
    "Im Druckdialog: Papierformat A4, „Skalieren: 100 %“ statt „Einpassen“, einseitig, Fach und Papiersorte wie im " +
        "Druckerprofil (InputSlot $tray, MediaType $mediaType) – sonst stimmt die eingemessene Lage nicht."

/** Drucken und Drucker prüfen über die Kommandos von CUPS. */
class Cups(private val runner: CommandRunner) {
    /** Druckt [pdf] über eine temporäre Datei, die danach wieder verschwindet. */
    fun print(pdf: ByteArray, job: PrintJob) =
        withTemporaryPdf { file ->
            file.writeBytes(pdf)
            val result = run(lpCommand(file, job))
            if (result.exitCode != 0) {
                throw PrinterException(
                    "Der Druckauftrag an ${job.printer} ist gescheitert (lp: ${result.exitCode}). ${result.output}".trim(),
                )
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

private fun <T> withTemporaryPdf(use: (Path) -> T): T {
    val temporary = Files.createTempFile("kuvertdruck-", ".pdf")
    // Die Datei kann Anschriften und gültiges Porto tragen; finally läuft bei Ctrl-C nicht, deleteOnExit schon.
    temporary.toFile().deleteOnExit()
    try {
        return use(temporary)
    } finally {
        Files.deleteIfExists(temporary)
    }
}
