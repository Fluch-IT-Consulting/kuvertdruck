package de.fluchitconsulting.kuvertdruck.settings

import de.fluchitconsulting.kuvertdruck.kuvert.Kuvertformat
import de.fluchitconsulting.kuvertdruck.kuvert.Markenlage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Ein Eintrag unter `formate`: ein eigenes Kuvertformat mit Breite, Höhe und Markenlage, oder, unter dem Namen eines
 * eingebauten, nur dessen Markenlage. Die Markenlage hängt vom Kuvert ab, nicht vom Drucker; deshalb steht sie hier
 * und nicht im Druckerprofil (#11).
 */
@Serializable
data class FormatEntry(
    @SerialName("breite") val widthMm: Double? = null,
    @SerialName("hoehe") val heightMm: Double? = null,
    @SerialName("markenlage") val markenlage: MarkenlageEntry? = null,
) {
    init {
        listOfNotNull(widthMm, heightMm).forEach { require(it.isFinite() && it > 0) { "Breite und Höhe müssen größer als 0 sein." } }
    }
}

@Serializable
data class MarkenlageEntry(
    @SerialName("rechts") val rightMm: Double,
    @SerialName("oben") val topMm: Double,
) {
    init {
        require(rightMm.isFinite() && topMm.isFinite() && rightMm >= 0 && topMm >= 0) {
            "Die Markenlage misst vom Rand nach innen, sie ist 0 oder größer."
        }
    }

    fun toMarkenlage() = Markenlage(rightMm, topMm)
}

/** Woher ein Kuvertformat des Katalogs kommt. */
enum class FormatOrigin { BUILT_IN, OVERRIDDEN, OWN }

data class CatalogEntry(val format: Kuvertformat, val origin: FormatOrigin)

/** Die eingebauten Kuvertformate, mit einer Markenlage aus den Einstellungen, wo es eine gibt, dann die eigenen. */
fun Settings.catalog(): List<CatalogEntry> {
    requireDistinctNames()
    val builtIn =
        Kuvertformat.BUILT_IN.map { format ->
            val entry = formats.entryNamed(format.name) ?: return@map CatalogEntry(format, FormatOrigin.BUILT_IN)
            CatalogEntry(format.copy(markenlage = overriddenMarkenlage(entry.key, entry.value)), FormatOrigin.OVERRIDDEN)
        }
    val own =
        formats
            .filterKeys { name -> Kuvertformat.BUILT_IN.none { it.name.equals(name, ignoreCase = true) } }
            .map { CatalogEntry(ownFormat(it.key, it.value), FormatOrigin.OWN) }
    return (builtIn + own).onEach { requireMarkenlageInside(it.format) }
}

/** Ein Name in zwei Schreibweisen hieße für die Wahl ohne Rücksicht auf Groß- und Kleinschreibung zweimal dasselbe. */
private fun Settings.requireDistinctNames() {
    formats.keys.groupBy { it.lowercase() }.values.firstOrNull { it.size > 1 }?.let { names ->
        throw SettingsException("formate: ${names.joinToString(" und ") { "„$it“" }} sind dasselbe Kuvertformat.")
    }
}

private fun requireMarkenlageInside(format: Kuvertformat) {
    if (format.markenlage.rightMm >= format.widthMm || format.markenlage.topMm >= format.heightMm) {
        throw SettingsException("formate: Die Markenlage von ${format.name} (${format.markenlage}) liegt nicht auf dem Kuvert.")
    }
}

/** Das Kuvertformat [name] aus dem Katalog, ohne Rücksicht auf Groß- und Kleinschreibung. */
fun Settings.format(name: String): Kuvertformat {
    val catalog = catalog()
    return catalog.firstOrNull { it.format.name.equals(name, ignoreCase = true) }?.format
        ?: throw SettingsException("Kuvertformat „$name“ gibt es nicht; bekannt: ${catalog.joinToString { it.format.name }}.")
}

private fun overriddenMarkenlage(name: String, entry: FormatEntry): Markenlage {
    if (entry.widthMm != null || entry.heightMm != null) {
        throw SettingsException(
            "formate: „$name“ verdeckt ein eingebautes Kuvertformat. Ein eigenes braucht einen anderen Namen; " +
                "für ein eingebautes lässt sich nur die markenlage angeben.",
        )
    }
    return entry.markenlage?.toMarkenlage() ?: throw SettingsException("formate: „$name“ braucht eine markenlage.")
}

private fun ownFormat(name: String, entry: FormatEntry): Kuvertformat {
    if (!isUsableName(name)) {
        throw SettingsException("formate: „$name“ taugt nicht als Name eines Kuvertformats; ohne Leerzeichen, nicht mit - vorn.")
    }
    val width = entry.widthMm ?: incomplete(name)
    val height = entry.heightMm ?: incomplete(name)
    val markenlage = entry.markenlage ?: incomplete(name)
    return Kuvertformat(name, width, height, markenlage.toMarkenlage())
}

/** Ein Name, der auf der Kommandozeile als ein Argument ankommt und nicht als Option gilt. */
private fun isUsableName(name: String) = name.isNotBlank() && !name.startsWith("-") && name.none { it.isWhitespace() }

private fun incomplete(name: String): Nothing =
    throw SettingsException("formate: Das eigene Kuvertformat „$name“ braucht breite, hoehe und markenlage.")
