package de.fluchitconsulting.kuvertdruck.printer

import java.io.IOException
import java.util.concurrent.TimeUnit

data class ProcessResult(val exitCode: Int, val output: String)

/** Die Naht zu den Programmen des Systems (ADR-0005); Tests ersetzen ihn, damit nie wirklich gedruckt oder geöffnet wird. */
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
