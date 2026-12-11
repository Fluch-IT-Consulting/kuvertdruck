package de.fluchitconsulting.kuvertdruck.settings

import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.Kuvertformat
import de.fluchitconsulting.kuvertdruck.kuvert.Markenlage
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.io.path.writeText

private fun own(width: Double? = 150.0, height: Double? = 110.0, markenlage: MarkenlageEntry? = MarkenlageEntry(20.0, 40.0)) =
    FormatEntry(width, height, markenlage)

class FormatsTest : FunSpec({

    test("ohne Einträge sind es die eingebauten, in ihrer Reihenfolge") {
        Settings().catalog().map { it.format } shouldBe Kuvertformat.BUILT_IN
        Settings().catalog().map { it.origin }.toSet() shouldBe setOf(FormatOrigin.BUILT_IN)
    }

    test("ein eigenes Format kommt nach den eingebauten") {
        val catalog = Settings(formats = mapOf("Karte" to own())).catalog()

        catalog.last() shouldBe CatalogEntry(Kuvertformat("Karte", 150.0, 110.0, Markenlage(20.0, 40.0)), FormatOrigin.OWN)
        Settings(formats = mapOf("Karte" to own())).format("karte").name shouldBe "Karte"
    }

    test("die Markenlage eines eingebauten lässt sich überschreiben, seine Maße bleiben") {
        val settings = Settings(formats = mapOf("dl" to FormatEntry(markenlage = MarkenlageEntry(25.0, 40.0))))

        val dl = settings.catalog().first { it.format.name == "DL" }

        dl.origin shouldBe FormatOrigin.OVERRIDDEN
        dl.format shouldBe Kuvertformat("DL", 220.0, 110.0, Markenlage(25.0, 40.0))
        settings.format("DL").markenlage shouldBe Markenlage(25.0, 40.0)
    }

    test("ein eigener Name, der ein eingebautes Format verdeckt, ist ein Fehler") {
        shouldThrow<SettingsException> { Settings(formats = mapOf("C6" to own())).catalog() }.message shouldContain
            "verdeckt ein eingebautes Kuvertformat"
    }

    test("ein eingebautes ohne Markenlage ist ein Fehler, denn der Eintrag sagte nichts") {
        shouldThrow<SettingsException> { Settings(formats = mapOf("C6" to FormatEntry())).catalog() }.message shouldContain
            "braucht eine markenlage"
    }

    test("einem eigenen fehlt etwas") {
        listOf(own(width = null), own(height = null), own(markenlage = null)).forEach { entry ->
            shouldThrow<SettingsException> { Settings(formats = mapOf("Karte" to entry)).catalog() }.message shouldContain
                "braucht breite, hoehe und markenlage"
        }
    }

    test("Maße, die keine sind, lehnt schon das Lesen der Datei ab") {
        listOf("breite: 0", "hoehe: .nan", "markenlage:\n      rechts: -1\n      oben: 40").forEach { line ->
            val file = tempdir().toPath().resolve("kuvertdruck.yaml")
            file.writeText("formate:\n  Karte:\n    $line\n")
            shouldThrow<SettingsException> { SettingsFile(file).load() }
        }
    }

    test("dasselbe Format in zwei Schreibweisen ist ein Fehler, auch ein eingebautes") {
        shouldThrow<SettingsException> { Settings(formats = mapOf("Karte" to own(), "KARTE" to own())).catalog() }.message shouldContain
            "„Karte“ und „KARTE“ sind dasselbe Kuvertformat"
        val lage = FormatEntry(markenlage = MarkenlageEntry(20.0, 40.0))
        shouldThrow<SettingsException> { Settings(formats = mapOf("DL" to lage, "dl" to own())).catalog() }
        shouldThrow<SettingsException> { Settings(formats = mapOf("DL" to lage, "dl" to lage)).catalog() }
    }

    test("auch kleingeschrieben verdeckt ein eigenes Format ein eingebautes") {
        shouldThrow<SettingsException> { Settings(formats = mapOf("c5" to own())).catalog() }.message shouldContain "verdeckt"
    }

    test("ein Name mit Leerzeichen, leer oder mit - vorn taugt nicht") {
        listOf("Karte groß", " ", "-x").forEach { name ->
            shouldThrow<SettingsException> { Settings(formats = mapOf(name to own())).catalog() }.message shouldContain "taugt nicht"
        }
    }

    test("eine Markenlage, die nicht auf dem Kuvert liegt, ist ein Fehler") {
        val far = FormatEntry(markenlage = MarkenlageEntry(500.0, 500.0))
        shouldThrow<SettingsException> { Settings(formats = mapOf("DL" to far)).catalog() }.message shouldContain
            "liegt nicht auf dem Kuvert"
    }

    test("ein fehlerhafter Katalog fällt schon beim Lesen auf, auch wenn kein Format gebraucht wird") {
        val file = tempdir().toPath().resolve("kuvertdruck.yaml")
        file.writeText("formate:\n  C5:\n    breite: 1\n    hoehe: 1\n")

        shouldThrow<SettingsException> { SettingsFile(file).load() }.message shouldContain "ist ungültig"
    }

    test("ein eigenes Format lässt sich mit --kuvert und als Standardformat wählen, eine überschriebene Markenlage gilt") {
        val profile =
            Druckerprofil(
                printer = "x",
                formats =
                    mapOf(
                        "karte" to EingemessenesFormat(Einzug.LEFT),
                        "DL" to EingemessenesFormat(Einzug.RIGHT),
                    ),
            )
        val settings =
            Settings(
                profiles = mapOf("p" to profile),
                formats = mapOf("Karte" to own(), "DL" to FormatEntry(markenlage = MarkenlageEntry(25.0, 40.0))),
            )

        settings
            .select(null, "KARTE")
            .placement.format.name shouldBe "Karte"
        settings
            .copy(defaultFormat = "karte")
            .select(null, null)
            .placement.format.name shouldBe "Karte"
        settings
            .select(null, "dl")
            .placement.format.markenlage shouldBe Markenlage(25.0, 40.0)
    }

    test("ein unbekanntes Format nennt die eigenen mit") {
        shouldThrow<SettingsException> { Settings(formats = mapOf("Karte" to own())).format("A4") }.message shouldContain
            "DL, C6, C6/5, C5, B6, Karte"
    }
})
