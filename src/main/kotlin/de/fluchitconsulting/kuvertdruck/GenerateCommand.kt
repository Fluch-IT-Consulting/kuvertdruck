package de.fluchitconsulting.kuvertdruck

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.path
import com.github.ajalt.clikt.parameters.types.restrictTo
import de.fluchitconsulting.kuvertdruck.bogen.Marke
import de.fluchitconsulting.kuvertdruck.bogen.empfaenger
import de.fluchitconsulting.kuvertdruck.bogen.findMarken
import de.fluchitconsulting.kuvertdruck.druckseite.druckseiten
import de.fluchitconsulting.kuvertdruck.settings.Selection
import de.fluchitconsulting.kuvertdruck.settings.SettingsException
import de.fluchitconsulting.kuvertdruck.settings.select
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import kotlin.io.path.exists
import kotlin.io.path.nameWithoutExtension
import kotlin.io.path.outputStream

/** Welches Druckerprofil und welches Kuvertformat ein Aufruf nimmt. */
class SelectionOptions : OptionGroup("Profil und Kuvert") {
    val profile by option("--profil", help = "Das Druckerprofil; ohne die Angabe das Standardprofil")
    val format by option(
        "--kuvert",
        help = "Das Kuvertformat; ohne die Angabe das Standardformat, sonst das einzige eingemessene des Profils",
    )

    fun select(environment: Environment): Selection {
        val file = environment.settingsFile
        val settings = file.load()
        return try {
            settings.select(profile, format)
        } catch (e: SettingsException) {
            throw SettingsException("${e.message} Einstellungen: ${file.path}")
        }
    }
}

class GenerateCommand(private val environment: Environment) : CoreCliktCommand(name = "erzeuge") {
    private val bogen by argument("bogen", help = "Das PDF der Post mit den Marken")
        .path(mustExist = true, canBeDir = false, mustBeReadable = true)
    private val selection by SelectionOptions()
    private val number by markeNumberOption()
    private val output by option("-o", "--ausgabe", help = "Die Datei mit den Druckseiten; ohne die Angabe <bogen>.kuvert.pdf")
        .path(canBeDir = false)

    override fun help(context: Context) = "Erzeugt aus einem Bogen je Marke eine Druckseite und schreibt sie in eine PDF-Datei."

    override fun run() {
        val placement = selection.select(environment).placement
        val target = output ?: bogen.resolveSibling("${bogen.nameWithoutExtension}.kuvert.pdf")
        if (target.exists() && Files.isSameFile(target, bogen)) fail("Die Druckseiten würden den Bogen $bogen überschreiben.")
        val empfaenger =
            loadBogen(bogen).use { document ->
                val marken = chooseMarken(findMarken(document), number, bogen)
                checkUpright(document, marken)
                checkFits(marken) { width, height -> placement.problems(width, height) }
                val empfaenger = marken.map { empfaenger(document, it) }
                druckseiten(document, marken, placement).use { pages -> saveReplacing(pages, target) }
                empfaenger
            }
        echo(target.toString())
        empfaenger.forEachIndexed { index, lines -> echo(druckseiteLine(index + 1, lines)) }
    }
}

internal fun druckseiteLine(number: Int, empfaenger: List<String>): String =
    "Druckseite $number: ${empfaenger.joinToString(", ").ifEmpty { "(Empfänger nicht erkannt)" }}"

/** `--nr N` wählt eine einzelne Marke, 1 ist die erste in der Druckreihenfolge der Post. */
internal fun CoreCliktCommand.markeNumberOption() =
    option("--nr", metavar = "N", help = "Nur die N-te Marke, gezählt in der Druckreihenfolge der Post ab 1").int().restrictTo(min = 1)

/** Alle Marken des Bogens oder nur die mit `--nr` gewählte; ohne Marke bricht der Aufruf ab. */
internal fun chooseMarken(marken: List<Marke>, number: Int?, bogen: Path): List<Marke> {
    if (marken.isEmpty()) fail("$bogen trägt keine Schnittmarken und damit keine Marke.")
    if (number == null) return marken
    val chosen = marken.getOrNull(number - 1) ?: fail("Marke $number gibt es nicht; $bogen trägt ${marken.size}.")
    return listOf(chosen)
}

internal fun loadBogen(path: Path): PDDocument =
    try {
        Loader.loadPDF(path.toFile())
    } catch (e: IOException) {
        fail("$path ist kein lesbares PDF: ${e.message}")
    }

/** Die Erkennung liest die Seite, wie sie im PDF steht; eine mit /Rotate gedrehte stünde quer auf dem Kuvert. */
internal fun checkUpright(bogen: PDDocument, marken: List<Marke>) {
    val rotated = marken.map { it.pageIndex }.distinct().filter { bogen.getPage(it).rotation % 360 != 0 }
    if (rotated.isNotEmpty()) fail("Seite ${rotated.joinToString { "${it + 1}" }} des Bogens ist gedreht; das kann Kuvertdruck nicht.")
}

/** Erst vollständig schreiben, dann ersetzen: Scheitert das Schreiben, bleibt eine vorhandene Datei, wie sie war. */
internal fun saveReplacing(document: PDDocument, target: Path) {
    val temporary = Files.createTempFile(target.toAbsolutePath().parent, ".${target.fileName}", ".tmp")
    try {
        temporary.outputStream().buffered().use { document.save(it) }
        Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    } finally {
        Files.deleteIfExists(temporary)
    }
}

/** Bricht ab, wenn eine der Marken nicht auf Kuvert und Druckseite passt. */
internal fun checkFits(marken: List<Marke>, problems: (Double, Double) -> List<String>) {
    val all = marken.flatMap { problems(it.widthMm, it.heightMm) }.distinct()
    if (all.isNotEmpty()) fail(all.joinToString("\n"))
}
