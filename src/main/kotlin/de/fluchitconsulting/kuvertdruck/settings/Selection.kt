package de.fluchitconsulting.kuvertdruck.settings

import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.Kuvertformat

/** Was ein Aufruf aus den Einstellungen braucht: das Druckerprofil und wie das Kuvert auf der Druckseite liegt. */
data class Selection(val profileName: String, val profile: Druckerprofil, val placement: KuvertPlacement)

/** Ein Name, wie ihn der Benutzer schreibt, trifft unabhängig von Groß- und Kleinschreibung. */
internal fun <V> Map<String, V>.entryNamed(
    name: String,
): Map.Entry<String, V>? = entries.firstOrNull { it.key.equals(name, ignoreCase = true) }

/** Ein Druckerprofil unter dem Namen, wie er in den Einstellungen steht. */
data class NamedProfile(val name: String, val profile: Druckerprofil)

/** Das Druckerprofil [profileName], sonst das Standardprofil, sonst das einzige. */
fun Settings.profile(profileName: String?): NamedProfile {
    if (profiles.isEmpty()) {
        throw SettingsException(
            "Es gibt noch kein Druckerprofil; anlegen mit kuvertdruck profil neu <name> --drucker <cups-name>.",
        )
    }
    val name = profileName ?: defaultProfileName()
    val entry =
        profiles.entryNamed(name)
            ?: throw SettingsException("Druckerprofil „$name“ gibt es nicht; vorhanden: ${profiles.keys.joinToString()}.")
    return NamedProfile(entry.key, entry.value)
}

private fun Settings.defaultProfileName(): String =
    defaultProfile ?: profiles.keys.singleOrNull()
        ?: throw SettingsException("Kein Standardprofil gesetzt; --profil wählt eins von ${profiles.keys.joinToString()}.")

/** Das Kuvertformat [name] unter den eingebauten. */
fun format(name: String): Kuvertformat =
    Kuvertformat.BUILT_IN.firstOrNull { it.name.equals(name, ignoreCase = true) }
        ?: throw SettingsException("Kuvertformat „$name“ gibt es nicht; bekannt: ${Kuvertformat.BUILT_IN.joinToString { it.name }}.")

/**
 * Profil und Kuvertformat für einen Aufruf. Ohne [formatName] gilt das Standardformat der Einstellungen, sonst das
 * einzige im Profil eingemessene. Ein Format, das im Profil nicht eingemessen ist, ist ein Fehler.
 */
fun Settings.select(profileName: String?, formatName: String?): Selection {
    val (name, profile) = profile(profileName)
    val chosen = formatName ?: defaultFormat ?: onlyFormat(name, profile)
    val format = format(chosen)
    val einmessung =
        profile.formats.entryNamed(format.name)?.value
            ?: throw SettingsException("${format.name} ist im Druckerprofil „$name“ nicht eingemessen.")
    return Selection(name, profile, KuvertPlacement(format, einmessung.einzug, einmessung.versatz))
}

private fun onlyFormat(profileName: String, profile: Druckerprofil): String =
    when (profile.formats.size) {
        0 -> throw SettingsException("Im Druckerprofil „$profileName“ ist noch kein Kuvertformat eingemessen.")
        1 -> profile.formats.keys.single()
        else -> throw SettingsException(
            "Im Druckerprofil „$profileName“ sind ${profile.formats.keys.joinToString()} eingemessen; --kuvert wählt eins.",
        )
    }
