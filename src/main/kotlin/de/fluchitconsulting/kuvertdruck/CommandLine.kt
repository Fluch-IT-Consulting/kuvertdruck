package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import de.fluchitconsulting.kuvertdruck.druckseite.Druckseite
import de.fluchitconsulting.kuvertdruck.printer.PrintJob
import de.fluchitconsulting.kuvertdruck.settings.Selection
import de.fluchitconsulting.kuvertdruck.settings.SettingsException
import de.fluchitconsulting.kuvertdruck.settings.select
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.writeBytes

/** Welches Druckerprofil und welches Kuvertformat ein Aufruf nimmt. */
class SelectionOptions : OptionGroup("Profil und Kuvert") {
    val profile by option("--profil", help = "Das Druckerprofil; ohne die Angabe das Standardprofil")
    val format by option(
        "--kuvert",
        help = "Das Kuvertformat; ohne die Angabe das Standardformat, sonst das einzige eingemessene des Profils",
    )

    fun select(environment: Environment): Selection {
        val file = environment.settingsFile
        val settings = file.load()
        return try {
            settings.select(profile, format)
        } catch (e: SettingsException) {
            throw SettingsException("${e.message} Einstellungen: ${file.path}")
        }
    }
}

internal fun druckseiteLine(page: Druckseite): String =
    "Druckseite ${page.number}: ${page.empfaenger.joinToString(", ").ifEmpty { "(Empfänger nicht erkannt)" }}"

/** `--nr N` wählt eine einzelne Marke, 1 ist die erste in der Druckreihenfolge der Post. */
internal fun CoreCliktCommand.markeNumberOption() =
    option("--nr", metavar = "N", help = "Nur die N-te Marke, gezählt in der Druckreihenfolge der Post ab 1").int().restrictTo(min = 1)

/** Erst vollständig schreiben, dann ersetzen: Scheitert das Schreiben, bleibt eine vorhandene Datei, wie sie war. */
internal fun saveReplacing(pdf: ByteArray, target: Path) {
    val temporary = Files.createTempFile(target.toAbsolutePath().parent, ".${target.fileName}", ".tmp")
    try {
        temporary.writeBytes(pdf)
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    } finally {
        Files.deleteIfExists(temporary)
    }
}

internal fun Selection.printJob() = PrintJob(profile.printer, profile.tray, profile.mediaType)

/** Wie die Kuverts in den Drucker kommen; nur so trifft der eingemessene Versatz. */
internal fun insertHint(selection: Selection): String =
    "Kuverts ${selection.placement.format.name} mittig in Fach ${selection.profile.tray} einlegen, " +
        "${selection.placement.einzug.description}."
