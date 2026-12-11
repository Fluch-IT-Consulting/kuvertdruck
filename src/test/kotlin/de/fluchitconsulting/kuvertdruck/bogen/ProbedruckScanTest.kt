package de.fluchitconsulting.kuvertdruck.bogen

import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.io.path.createFile
import kotlin.io.path.writeText

private fun exampleYaml(): String =
    checkNotNull(ProbedruckScanTest::class.java.getResource("/probedruck-beispiel.yaml")).readText()

class ProbedruckScanTest : FunSpec({

    test("das Beispiel aus CLAUDE.md ist eine gültige Erwartung") {
        Expectation.parse(exampleYaml()) shouldBe
            Expectation(
                pages = 1,
                marken = listOf(ExpectedMarke(1, 90.0, 47.0, listOf("Erika Mustermann", "Musterstraße 1", "12345 Musterstadt"))),
            )
    }

    test("ein unbekannter Schlüssel ist ein Fehler, kein stilles Weglassen") {
        shouldThrowAny { Expectation.parse(exampleYaml() + "zusatz: 1\n") }
    }

    test("ohne Ordner übersprungen") {
        ProbedruckScan.of(tempdir().toPath().resolve("fehlt")).shouldBeInstanceOf<ProbedruckScan.Skipped>()
    }

    test("ein leerer Ordner übersprungen") {
        ProbedruckScan.of(tempdir().toPath()).shouldBeInstanceOf<ProbedruckScan.Skipped>()
    }

    test("PDF und YAML gleichen Namens sind ein Probedruck, alles andere bleibt ohne Partner") {
        val directory = tempdir().toPath()
        directory.resolve("paar.pdf").createFile()
        directory.resolve("paar.yaml").writeText(exampleYaml())
        directory.resolve("nur-pdf.pdf").createFile()
        directory.resolve("nur-yaml.yaml").writeText(exampleYaml())
        directory.resolve("notiz.txt").createFile()

        val scan = ProbedruckScan.of(directory).shouldBeInstanceOf<ProbedruckScan.Found>()

        scan.probedrucke.map { it.name } shouldContainExactly listOf("paar.pdf")
        scan.unpaired.map { it.fileName.toString() } shouldContainExactly listOf("nur-pdf.pdf", "nur-yaml.yaml")
    }
})
