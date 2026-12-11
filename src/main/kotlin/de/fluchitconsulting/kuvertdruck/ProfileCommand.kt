package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.core.PrintHelpMessage
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.choice
import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.printer.Cups
import de.fluchitconsulting.kuvertdruck.settings.DEFAULT_MEDIA_TYPE
import de.fluchitconsulting.kuvertdruck.settings.DEFAULT_TRAY
import de.fluchitconsulting.kuvertdruck.settings.Druckerprofil
import de.fluchitconsulting.kuvertdruck.settings.Settings
import de.fluchitconsulting.kuvertdruck.settings.effectiveDefaultProfile
import de.fluchitconsulting.kuvertdruck.settings.profile
import de.fluchitconsulting.kuvertdruck.settings.withDefaultProfile
import de.fluchitconsulting.kuvertdruck.settings.withFormat
import de.fluchitconsulting.kuvertdruck.settings.withNewProfile
import de.fluchitconsulting.kuvertdruck.settings.withoutProfile
import de.fluchitconsulting.kuvertdruck.units.formatMm

/** Ohne Unterkommando die Hilfe und Exitcode 1, wie beim Programm selbst. */
class ProfileCommand(environment: Environment) : CoreCliktCommand(name = "profil") {
    override val invokeWithoutSubcommand = true

    init {
        subcommands(
            NewProfileCommand(environment),
            ProfileFormatCommand(environment),
            ListProfilesCommand(environment),
            ShowProfileCommand(environment),
            DefaultProfileCommand(environment),
            DeleteProfileCommand(environment),
        )
    }

    override fun help(context: Context) = "Legt Druckerprofile an, zeigt sie und stellt sie um."

    override fun run() {
        if (currentContext.invokedSubcommand == null) throw PrintHelpMessage(currentContext, statusCode = 1)
    }
}

/** Liest die Einstellungen, ändert sie und schreibt sie zurück; Werte bleiben, Kommentare nicht. */
private fun Environment.updateSettings(change: (Settings) -> Settings): Settings {
    val updated = change(settingsFile.load())
    settingsFile.save(updated)
    return updated
}

private class NewProfileCommand(private val environment: Environment) : CoreCliktCommand(name = "neu") {
    private val name by argument("name", help = "Der Name des Druckerprofils")
    private val printer by option("--drucker", help = "Der Name des Druckers in CUPS, wie ihn lpstat -p nennt").required()
    private val tray by option("--fach", help = "Das Fach, die CUPS-Option InputSlot").default(DEFAULT_TRAY)
    private val mediaType by option("--papiersorte", help = "Die Papiersorte, die CUPS-Option MediaType").default(DEFAULT_MEDIA_TYPE)

    override fun help(context: Context) = "Legt ein Druckerprofil an; das erste wird Standardprofil."

    override fun run() {
        val profile = settingsValue { Druckerprofil(printer = printer, tray = tray, mediaType = mediaType) }
        val settings = environment.settingsFile.load().withNewProfile(name, profile)
        Cups(environment.runner).requirePrinter(printer)
        environment.settingsFile.save(settings)
        echo(profileLines(settings, name).joinToString("\n"))
        echo("Als Nächstes: kuvertdruck profil format $name <kuvert> --einzug <kante>")
    }
}

private class ProfileFormatCommand(private val environment: Environment) : CoreCliktCommand(name = "format") {
    private val name by argument("name", help = "Der Name des Druckerprofils")
    private val format by argument("kuvert", help = "Das Kuvertformat")
    private val einzug by option("--einzug", help = "Welche Kante des Kuverts zuerst in den Drucker geht")
        .choice(Einzug.entries.associateBy { it.cliName })
        .required()

    override fun help(context: Context) =
        "Trägt ein Kuvertformat mit seinem Einzug ins Druckerprofil ein, neu oder mit anderem Einzug mit Versatz 0; " +
            "danach testseite und einmessen."

    override fun run() {
        val settings = environment.updateSettings { it.withFormat(name, format, einzug) }
        echo(profileLines(settings, name).joinToString("\n"))
        echo("Als Nächstes: kuvertdruck testseite --profil $name --kuvert $format")
    }
}

private class ListProfilesCommand(private val environment: Environment) : CoreCliktCommand(name = "liste") {
    override fun help(context: Context) = "Nennt die Druckerprofile und markiert das Standardprofil."

    override fun run() {
        val settings = environment.settingsFile.load()
        if (settings.profiles.isEmpty()) echo("Es gibt noch kein Druckerprofil; anlegen mit kuvertdruck profil neu.", err = true)
        settings.profiles.keys.forEach { echo(it + defaultMark(settings, it)) }
    }
}

private class ShowProfileCommand(private val environment: Environment) : CoreCliktCommand(name = "zeige") {
    private val name by argument("name", help = "Der Name des Druckerprofils")

    override fun help(context: Context) = "Zeigt ein Druckerprofil mit seinen eingemessenen Kuvertformaten."

    override fun run() = echo(profileLines(environment.settingsFile.load(), name).joinToString("\n"))
}

private class DefaultProfileCommand(private val environment: Environment) : CoreCliktCommand(name = "standard") {
    private val name by argument("name", help = "Der Name des Druckerprofils")

    override fun help(context: Context) = "Macht ein Druckerprofil zum Standardprofil."

    override fun run() {
        val settings = environment.updateSettings { it.withDefaultProfile(name) }
        echo("Standardprofil: ${settings.defaultProfile}")
    }
}

private class DeleteProfileCommand(private val environment: Environment) : CoreCliktCommand(name = "loesche") {
    private val name by argument("name", help = "Der Name des Druckerprofils")

    override fun help(context: Context) = "Löscht ein Druckerprofil; war es das Standardprofil, wird das erste übrige eines."

    override fun run() {
        val removed =
            environment.settingsFile
                .load()
                .profile(name)
                .name
        val settings = environment.updateSettings { it.withoutProfile(name) }
        echo("Gelöscht: $removed")
        echo("Standardprofil: ${settings.defaultProfile ?: "keines"}")
    }
}

private fun defaultMark(settings: Settings, name: String) = if (settings.effectiveDefaultProfile() == name) " (Standardprofil)" else ""

/** Ein Druckerprofil, wie `zeige` es ausgibt. */
private fun profileLines(settings: Settings, name: String): List<String> {
    val named = settings.profile(name)
    val profile = named.profile
    val header =
        listOf(
            "Druckerprofil ${named.name}${defaultMark(settings, named.name)}",
            "  Drucker: ${profile.printer}",
            "  Fach: ${profile.tray}",
            "  Papiersorte: ${profile.mediaType}",
            "  Ausrichtung: ${profile.ausrichtung.label}",
        )
    val formats =
        profile.formats.map { entry ->
            val versatz = entry.value.versatz
            "  ${entry.key}: ${entry.value.einzug.description}, Versatz x ${versatz.xMm.formatMm()} mm, y ${versatz.yMm.formatMm()} mm"
        }
    return header + formats.ifEmpty { listOf("  noch kein Kuvertformat eingemessen") }
}

/** Was die Einstellungen beim Lesen ablehnen, lehnt auch das Kommando ab, mit derselben Meldung. */
private fun <T> settingsValue(build: () -> T): T =
    try {
        build()
    } catch (e: IllegalArgumentException) {
        fail(e.message ?: "ungültiger Wert")
    }
