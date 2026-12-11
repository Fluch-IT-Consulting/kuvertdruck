package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.printer.CommandRunner
import de.fluchitconsulting.kuvertdruck.printer.SystemCommandRunner
import de.fluchitconsulting.kuvertdruck.settings.Settings
import de.fluchitconsulting.kuvertdruck.settings.SettingsFile
import java.nio.file.Path

/** Liest die Einstellungen, ändert sie und schreibt sie zurück; Werte bleiben, Kommentare nicht. */
internal fun Environment.updateSettings(change: (Settings) -> Settings): Settings {
    val updated = change(settingsFile.load())
    settingsFile.save(updated)
    return updated
}

/** Was das Programm von außen braucht; Tests reichen eine eigene Umgebung herein. */
class Environment(val settingsFile: SettingsFile, val runner: CommandRunner, val osName: String) {
    companion object {
        fun system() =
            Environment(
                SettingsFile.locate(System.getenv(), Path.of(System.getProperty("user.home"))),
                SystemCommandRunner,
                System.getProperty("os.name"),
            )
    }
}
