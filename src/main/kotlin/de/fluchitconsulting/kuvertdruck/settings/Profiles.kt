package de.fluchitconsulting.kuvertdruck.settings

import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement

/** Das Standardprofil, wie es gilt: das eingetragene, wenn es das Profil gibt, ohne Eintrag das einzige. */
fun Settings.effectiveDefaultProfile(): String? =
    if (defaultProfile != null) profiles.entryNamed(defaultProfile)?.key else profiles.keys.singleOrNull()

/**
 * Ein neues Druckerprofil. Das erste wird Standardprofil; ein Standardprofil, das schon gilt, bleibt es, auch wenn
 * es nur gilt, weil es das einzige ist.
 */
fun Settings.withNewProfile(name: String, profile: Druckerprofil): Settings {
    if (name.isBlank() || name.startsWith("-")) throw SettingsException("„$name“ taugt nicht als Name eines Druckerprofils.")
    profiles.entryNamed(name)?.let { throw SettingsException("Druckerprofil „${it.key}“ gibt es schon.") }
    val default = effectiveDefaultProfile() ?: name.takeIf { profiles.isEmpty() }
    return copy(profiles = profiles + (name to profile), defaultProfile = default)
}

fun Settings.withDefaultProfile(name: String): Settings = copy(defaultProfile = profile(name).name)

/** Ohne das Profil. War es das Standardprofil, wird das erste übrige eines, damit es eines gibt, solange es Profile gibt. */
fun Settings.withoutProfile(name: String): Settings {
    val removed = profile(name).name
    val rest = profiles - removed
    val current = effectiveDefaultProfile()
    val default = if (current == removed) rest.keys.firstOrNull() else current
    return copy(profiles = rest, defaultProfile = default)
}

/**
 * Trägt das Kuvertformat mit [einzug] ins Profil ein, an seiner bisherigen Stelle. Neu oder mit anderem Einzug ist
 * der Versatz 0, denn ein eingemessener stimmt dann nicht mehr; bei gleichem Einzug bleibt er. Passt das Kuvert so
 * nicht ins Fach, ist das ein Fehler.
 */
fun Settings.withFormat(profileName: String, formatName: String, einzug: Einzug): Settings {
    val named = profile(profileName)
    val format = format(formatName)
    KuvertPlacement(format, einzug).trayProblem()?.let { throw SettingsException(it) }
    val old = named.profile.formats.entryNamed(format.name)
    val entry = old?.value?.takeIf { it.einzug == einzug } ?: EingemessenesFormat(einzug)
    val formats =
        if (old == null) {
            named.profile.formats + (format.name to entry)
        } else {
            named.profile.formats.mapValues { if (it.key == old.key) entry else it.value }
        }
    return copy(profiles = profiles + (named.name to named.profile.copy(formats = formats)))
}
