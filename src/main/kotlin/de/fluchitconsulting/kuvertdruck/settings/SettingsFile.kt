package de.fluchitconsulting.kuvertdruck.settings

import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import kotlinx.serialization.SerializationException
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Eine Einstellung, die fehlt, nicht stimmt oder nicht zum Aufruf passt; die Meldung ist für den Benutzer. */
class SettingsException(message: String) : RuntimeException(message)

private val yaml = Yaml(configuration = YamlConfiguration(encodeDefaults = true, strictMode = true))

/** Die Einstellungsdatei; fehlt sie, gelten leere Einstellungen. */
class SettingsFile(val path: Path) {
    fun load(): Settings {
        if (!path.exists()) return Settings()
        val text = path.readText()
        if (text.isBlank()) return Settings()
        return try {
            yaml.decodeFromString(Settings.serializer(), text)
        } catch (e: SerializationException) {
            throw SettingsException("$path ist ungültig: ${e.message}")
        } catch (e: IllegalArgumentException) {
            throw SettingsException("$path ist ungültig: ${e.message}")
        }
    }

    fun save(settings: Settings) {
        path.parent?.createDirectories()
        path.writeText(yaml.encodeToString(Settings.serializer(), settings) + "\n")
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
