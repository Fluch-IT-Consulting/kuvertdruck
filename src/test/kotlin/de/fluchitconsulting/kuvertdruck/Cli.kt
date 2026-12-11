package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.settings.SettingsFile
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Path

data class CliResult(val exitCode: Int, val out: String, val err: String)

/** Eine Umgebung, die nur [directory] berührt. */
fun testEnvironment(directory: Path) = Environment(SettingsFile(directory.resolve("kuvertdruck.yaml")))

fun runCli(environment: Environment, vararg args: String): CliResult {
    val out = ByteArrayOutputStream()
    val err = ByteArrayOutputStream()
    val code = execute(arrayOf(*args), PrintStream(out, true, Charsets.UTF_8), PrintStream(err, true, Charsets.UTF_8), environment)
    return CliResult(code, out.toString(Charsets.UTF_8), err.toString(Charsets.UTF_8))
}
