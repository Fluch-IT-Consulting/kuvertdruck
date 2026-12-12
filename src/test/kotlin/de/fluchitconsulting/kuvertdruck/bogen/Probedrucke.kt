package de.fluchitconsulting.kuvertdruck.bogen

import com.charleskorn.kaml.Yaml
import io.kotest.core.NamedTag
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.extension
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.readText

/** Echte Bögen der Post liegen nur lokal; siehe CLAUDE.md. Relativ, weil Gradle und Editor im Projekt starten. */
val PROBEDRUCKE_DIRECTORY: Path = Path.of("privat", "musterboegen")

val PROBEDRUCKE = NamedTag("Probedrucke")

/** Was ein Probedruck liefern muss, aus der YAML-Datei neben ihm; die Reihenfolge der Marken ist die Druckreihenfolge. */
@Serializable
data class Expectation(
    @SerialName("seiten") val pages: Int,
    val marken: List<ExpectedMarke>,
) {
    companion object {
        fun parse(yaml: String): Expectation = Yaml.default.decodeFromString(serializer(), yaml)
    }
}

/** Maße in mm, die Seite ab 1. Ohne [empfaenger] ist es eine Marke ohne Anschrift. */
@Serializable
data class ExpectedMarke(
    @SerialName("seite") val page: Int,
    @SerialName("breite") val widthMm: Double,
    @SerialName("hoehe") val heightMm: Double,
    val empfaenger: List<String> = emptyList(),
)

data class Probedruck(val pdf: Path, val expectation: Expectation) {
    val name: String get() = pdf.fileName.toString()
}

/** Der Inhalt des Ordners: ein Probedruck je Paar aus PDF und YAML gleichen Namens, der Rest ohne Partner. */
sealed interface ProbedruckScan {
    data class Skipped(val reason: String) : ProbedruckScan

    data class Found(val probedrucke: List<Probedruck>, val unpaired: List<Path>) : ProbedruckScan

    companion object {
        fun of(directory: Path): ProbedruckScan {
            if (!directory.exists()) return Skipped("$directory fehlt – Probedrucke gibt es nur lokal, siehe CLAUDE.md.")
            val files = directory.listDirectoryEntries().filter { it.extension in setOf("pdf", "yaml") }
            if (files.isEmpty()) return Skipped("$directory enthält keine Probedrucke.")
            val byName = files.groupBy { it.nameWithoutExtension }.values
            val (pairs, unpaired) = byName.partition { it.size == 2 }
            val probedrucke =
                pairs.map { pair ->
                    val pdf = pair.single { it.extension == "pdf" }
                    val yaml = pair.single { it.extension == "yaml" }
                    Probedruck(pdf, Expectation.parse(yaml.readText()))
                }
            return Found(probedrucke.sortedBy { it.name }, unpaired.flatten().sorted())
        }
    }
}
