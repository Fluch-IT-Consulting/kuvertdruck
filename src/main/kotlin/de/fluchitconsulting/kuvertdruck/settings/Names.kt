package de.fluchitconsulting.kuvertdruck.settings

/**
 * Ein Name für ein Druckerprofil oder ein Kuvertformat: Er kommt auf der Kommandozeile als ein Argument an und gilt
 * nicht als Option. Die Hinweise zum Kopieren setzen ihn ohne Anführungszeichen ein.
 */
internal fun isUsableName(name: String) = name.isNotBlank() && !name.startsWith("-") && name.none { it.isWhitespace() }

/** Was [isUsableName] verlangt, für Meldungen. */
internal const val NAME_RULE = "ohne Leerzeichen, nicht mit - vorn"

/** Namen, die die Wahl ohne Rücksicht auf Groß- und Kleinschreibung nicht unterscheidet; null, wenn es keine gibt. */
internal fun sameNames(names: Collection<String>): List<String>? = names.groupBy { it.lowercase() }.values.firstOrNull { it.size > 1 }
