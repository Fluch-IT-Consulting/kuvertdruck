package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.printer.CommandRunner
import de.fluchitconsulting.kuvertdruck.printer.ProcessResult
import de.fluchitconsulting.kuvertdruck.settings.SettingsFile
import io.kotest.matchers.shouldBe
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Path
import kotlin.io.path.readBytes

data class CliResult(val exitCode: Int, val out: String, val err: String)

/**
 * Merkt sich jeden Aufruf, statt ihn auszuführen; [answer] sagt, was das Programm zurückgibt. Bei `lp` hält er
 * das übergebene PDF in [printed] fest, solange es die Datei noch gibt.
 */
class RecordingRunner(private val answer: (List<String>) -> ProcessResult = { ProcessResult(0, "") }) : CommandRunner {
    val commands = mutableListOf<List<String>>()
    val printed = mutableListOf<ByteArray>()

    override fun run(command: List<String>): ProcessResult {
        commands += command
        if (command.first() == "lp") printed += Path.of(command.last()).readBytes()
        return answer(command)
    }
}

/** Eine Umgebung, die nur [directory] berührt und nichts startet. */
fun testEnvironment(directory: Path, runner: CommandRunner = RecordingRunner(), osName: String = "Mac OS X") =
    Environment(SettingsFile(directory.resolve("kuvertdruck.yaml")), runner, osName)

fun runCli(environment: Environment, vararg args: String): CliResult {
    val out = ByteArrayOutputStream()
    val err = ByteArrayOutputStream()
    val code = execute(arrayOf(*args), PrintStream(out, true, Charsets.UTF_8), PrintStream(err, true, Charsets.UTF_8), environment)
    return CliResult(code, out.toString(Charsets.UTF_8), err.toString(Charsets.UTF_8))
}

/** Die Argumente [part] stehen am Stück im Aufruf. */
infix fun List<String>.shouldContainRun(part: List<String>) {
    windowed(part.size).any { it == part } shouldBe true
}
