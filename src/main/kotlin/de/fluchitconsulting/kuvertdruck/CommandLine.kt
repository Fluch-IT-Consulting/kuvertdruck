package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.choice
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.restrictTo
import de.fluchitconsulting.kuvertdruck.druckseite.Anschrift
import de.fluchitconsulting.kuvertdruck.druckseite.Druckseite
import de.fluchitconsulting.kuvertdruck.druckseite.Druckseiten
import de.fluchitconsulting.kuvertdruck.druckseite.DruckseitenException
import de.fluchitconsulting.kuvertdruck.druckseite.druckseiten
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.Zone
import de.fluchitconsulting.kuvertdruck.printer.PrintJob
import de.fluchitconsulting.kuvertdruck.settings.Selection
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes

/** Welches Druckerprofil und welches Kuvertformat ein Aufruf nimmt. */
class SelectionOptions : OptionGroup("Profil und Kuvert") {
    val profile by option("--profil", help = "Das Druckerprofil; ohne die Angabe das Standardprofil")
    val format by option(
        "--kuvert",
        help = "Das Kuvertformat; ohne die Angabe das Standardformat, sonst das einzige eingemessene des Profils",
    )

    fun select(environment: Environment): Selection = environment.settingsFile.select(profile, format)
}

/** Die Druckseiten aus der Datei [bogen]; scheitern sie, nennt die Meldung die Datei. */
internal fun druckseitenFrom(bogen: Path, placement: KuvertPlacement, number: Int?, zone: Zone?): Druckseiten {
    val pdf = bogen.readBytes()
    return try {
        druckseiten(pdf, placement, number, zone)
    } catch (e: DruckseitenException) {
        throw DruckseitenException("${e.message} Bogen: $bogen")
    }
}

internal fun druckseiteLine(page: Druckseite): String = "Druckseite ${page.number}: ${aboutMarke(page)}"

private fun aboutMarke(page: Druckseite): String =
    when (val anschrift = page.anschrift) {
        Anschrift.Ohne -> "Marke ohne Anschrift"
        Anschrift.NichtErkannt -> "(Empfänger nicht erkannt)"
        is Anschrift.Erkannt -> anschrift.empfaenger.joinToString(", ")
    }

/** `--nr N` wählt eine einzelne Marke, 1 ist die erste in der Druckreihenfolge der Post. */
internal fun CoreCliktCommand.markeNumberOption() =
    option("--nr", metavar = "N", help = "Nur die N-te Marke, gezählt in der Druckreihenfolge der Post ab 1").int().restrictTo(min = 1)

/** `--zone` setzt die Marken in diese Zone statt in die ihrer Art (ADR-0007). */
internal fun CoreCliktCommand.zoneOption() =
    option("--zone", help = "Jede Marke in diese Zone setzen statt in die, die ihre Größe vorgibt")
        .choice(Zone.entries.associateBy { it.cliName })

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
