package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import de.fluchitconsulting.kuvertdruck.kuvert.FRANKIERZONE_MARKENLAGE
import de.fluchitconsulting.kuvertdruck.settings.CatalogEntry
import de.fluchitconsulting.kuvertdruck.settings.FormatOrigin
import de.fluchitconsulting.kuvertdruck.settings.catalog

class FormatsCommand(private val environment: Environment) : CoreCliktCommand(name = "formate") {
    override fun help(context: Context) =
        "Nennt die Kuvertformate mit Maßen und Markenlage in der Lesezone, die eingebauten und die eigenen aus den " +
            "Einstellungen, und die Markenlage in der Frankierzone."

    override fun run() {
        val catalog = environment.settingsFile.load().catalog()
        val nameWidth = catalog.maxOf { it.format.name.length }
        val sizeWidth = catalog.maxOf { it.format.size.length }
        catalog.forEach { echo(formatLine(it, nameWidth, sizeWidth)) }
        echo("Frankierzone auf jedem Kuvertformat $FRANKIERZONE_MARKENLAGE")
    }
}

private fun formatLine(entry: CatalogEntry, nameWidth: Int, sizeWidth: Int): String {
    val format = entry.format
    val origin =
        when (entry.origin) {
            FormatOrigin.BUILT_IN -> ""
            FormatOrigin.OVERRIDDEN -> "  (Markenlage aus den Einstellungen)"
            FormatOrigin.OWN -> "  (eigenes)"
        }
    return "${format.name.padEnd(nameWidth)}  ${format.size.padEnd(sizeWidth)}  Lesezone ${format.markenlage}$origin"
}
