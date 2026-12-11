package de.fluchitconsulting.kuvertdruck.settings

import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Eine Einstellung, die fehlt, nicht stimmt oder nicht zum Aufruf passt; die Meldung ist für den Benutzer. */
class SettingsException(message: String) : RuntimeException(message)

/** Ohne die Vorgaben: Eine von Hand knapp gehaltene Datei bleibt knapp. */
private val yaml = Yaml(configuration = YamlConfiguration(encodeDefaults = false, strictMode = true))

/**
 * Die Einstellungsdatei; fehlt sie, gelten leere Einstellungen. Wer sie schreibt, schreibt sie neu: Werte bleiben,
 * Kommentare und Formatierung nicht. Jeder Fehler beim Lesen, Wählen und Ändern nennt die Datei.
 */
class SettingsFile(val path: Path) {
    /** Was [query] aus den Einstellungen liest. */
    fun <T> read(query: (Settings) -> T): T {
        val settings = load()
        return try {
            query(settings)
        } catch (e: SettingsException) {
            throw SettingsException("${e.message} Einstellungen: $path")
        }
    }

    /** Profil und Kuvertformat für einen Aufruf, wie [Settings.select] sie wählt. */
    fun select(profileName: String?, formatName: String?): Selection = read { it.select(profileName, formatName) }

    /** Ändert die Einstellungen und schreibt sie zurück. Wirft [change], wird nichts geschrieben. */
    fun update(change: (Settings) -> Settings): Settings = read(change).also { save(it) }

    fun load(): Settings {
        val text = if (path.exists()) path.readText() else ""
        if (text.isBlank()) return Settings()
        // SerializationException, auch die von kaml, ist eine IllegalArgumentException, wie die aus den init-Blöcken.
        return try {
            decode(text)
        } catch (e: IllegalArgumentException) {
            throw SettingsException("$path ist ungültig: ${e.message}")
        } catch (e: SettingsException) {
            throw SettingsException("$path ist ungültig: ${e.message}")
        }
    }

    /** Prüft den Katalog gleich mit; sonst schriebe ein Kommando, das keins der Formate braucht, den Fehler zurück. */
    private fun decode(text: String): Settings = yaml.decodeFromString(Settings.serializer(), text).also { it.catalog() }

    private fun save(settings: Settings) {
        path.parent?.createDirectories()
        // Erst ganz schreiben, dann ersetzen: Ein Abbruch mittendrin ließe sonst halbe Einstellungen zurück.
        val temporary = Files.createTempFile(path.toAbsolutePath().parent, ".${path.fileName}", ".tmp")
        try {
            temporary.writeText(yaml.encodeToString(Settings.serializer(), settings) + "\n")
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    companion object {
        /** Nach der XDG-Basisverzeichnis-Spezifikation: `$XDG_CONFIG_HOME`, wenn absolut, sonst `~/.config`. */
        fun locate(environment: Map<String, String>, home: Path): SettingsFile {
            val xdg = environment["XDG_CONFIG_HOME"]?.takeIf { it.isNotBlank() }?.let(Path::of)?.takeIf { it.isAbsolute }
            val base = xdg ?: home.resolve(".config")
            return SettingsFile(base.resolve("kuvertdruck").resolve("kuvertdruck.yaml"))
        }
    }
}
