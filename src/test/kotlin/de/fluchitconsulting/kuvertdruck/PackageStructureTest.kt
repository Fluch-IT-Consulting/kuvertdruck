package de.fluchitconsulting.kuvertdruck

import com.lemonappdev.konsist.api.Konsist
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

/**
 * Welches Paket welches importieren darf (#4). `bogen` und `kuvert` kennen weder Drucker noch Kommandozeile noch
 * Einstellungen. Die Tabelle vergleicht exakte Paketnamen.
 */
class PackageStructureTest : FunSpec({

    val root = "de.fluchitconsulting.kuvertdruck"
    val units = "$root.units"
    val bogen = "$root.bogen"
    val kuvert = "$root.kuvert"
    val druckseite = "$root.druckseite"
    val settings = "$root.settings"
    val printer = "$root.printer"

    val allowedImports =
        mapOf(
            root to setOf(units, bogen, kuvert, druckseite, settings, printer),
            printer to emptySet(),
            settings to setOf(kuvert, printer),
            druckseite to setOf(units, bogen, kuvert),
            kuvert to setOf(units),
            bogen to setOf(units),
            units to emptySet(),
        )

    // Nur src/main dieses Checkouts: scopeFromProduction() läse auch Worktrees unter .claude/worktrees.
    val sourceFiles =
        Konsist.scopeFromDirectory("src/main/kotlin").files.map { file ->
            SourceFile(
                name = file.name,
                packageName = checkNotNull(file.packagee?.name) { "${file.name} hat keine package-Zeile" },
                imports = file.imports.map { it.name }.filter { it.startsWith("$root.") },
                allImports = file.imports.map { it.name },
            )
        }

    fun packageOf(importName: String): String? = allowedImports.keys.filter { importName.startsWith("$it.") }.maxByOrNull { it.length }

    test("die Tabelle nennt genau die Pakete, die es gibt") {
        sourceFiles.map { it.packageName }.toSet() shouldBe allowedImports.keys
    }

    test("jede Kante zwischen den Paketen ist erlaubt") {
        val violations =
            sourceFiles.flatMap { file ->
                val allowed = allowedImports.getValue(file.packageName)
                file.imports
                    .filter { packageOf(it) != file.packageName && packageOf(it) !in allowed }
                    .map { "${file.name} in ${file.packageName} importiert $it" }
            }
        violations.shouldBeEmpty()
    }

    test("die Kommandozeile kennt nur das Wurzelpaket") {
        sourceFiles
            .filter { it.packageName != root }
            .flatMap { file -> file.allImports.filter { it.startsWith("com.github.ajalt.clikt") }.map { "${file.name} importiert $it" } }
            .shouldBeEmpty()
    }
})

private data class SourceFile(val name: String, val packageName: String, val imports: List<String>, val allImports: List<String>)
