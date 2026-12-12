package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.bogen.TestBogen
import de.fluchitconsulting.kuvertdruck.kuvert.Versatz
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlin.io.path.writeText

class FormatsCommandTest : FunSpec({

    test("formate nennt die eingebauten mit Maßen und beiden Markenlagen") {
        val result = runCli(testEnvironment(tempdir().toPath()), "formate")

        result.exitCode shouldBe 0
        result.out shouldBe
            """
            DL    220 × 110 mm  Lesezone 20 mm von rechts, 43 mm von oben
            C6    162 × 114 mm  Lesezone 20 mm von rechts, 47 mm von oben
            C6/5  229 × 114 mm  Lesezone 20 mm von rechts, 47 mm von oben
            C5    229 × 162 mm  Lesezone 20 mm von rechts, 95 mm von oben
            B6    176 × 125 mm  Lesezone 20 mm von rechts, 58 mm von oben
            Frankierzone auf jedem Kuvertformat 10 mm von rechts, 5 mm von oben

            """.trimIndent()
    }

    test("dazu die eigenen und überschriebene Markenlagen, jeweils gekennzeichnet") {
        val directory = tempdir().toPath()
        directory.resolve("kuvertdruck.yaml").writeText(
            """
            formate:
              DL:
                markenlage:
                  rechts: 25
                  oben: 40
              Karte:
                breite: 150
                hoehe: 110
                markenlage:
                  rechts: 20
                  oben: 40.5
            """.trimIndent(),
        )

        val lines = runCli(testEnvironment(directory), "formate").out.lines()

        lines.first() shouldBe "DL     220 × 110 mm  Lesezone 25 mm von rechts, 40 mm von oben  (Markenlage aus den Einstellungen)"
        lines[5] shouldBe "Karte  150 × 110 mm  Lesezone 20 mm von rechts, 40,5 mm von oben  (eigenes)"
    }

    test("ein eigener Name, der ein eingebautes verdeckt, ist ein Fehler auf stderr") {
        val directory = tempdir().toPath()
        directory.resolve("kuvertdruck.yaml").writeText("formate:\n  C5:\n    breite: 230\n    hoehe: 160\n")

        val result = runCli(testEnvironment(directory), "formate")

        result.exitCode shouldBe 1
        result.err shouldContain "verdeckt ein eingebautes Kuvertformat"
    }

    test("ein eigenes Format lässt sich in ein Profil eintragen, einmessen und drucken") {
        val directory = tempdir().toPath()
        directory.resolve("kuvertdruck.yaml").writeText(
            """
            formate:
              Karte:
                breite: 180
                hoehe: 120
                markenlage:
                  rechts: 20
                  oben: 50
            """.trimIndent(),
        )
        val runner = RecordingRunner()
        val environment = testEnvironment(directory, runner)
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))

        runCli(environment, "profil", "neu", "buero", "--drucker", "HP_LaserJet").exitCode shouldBe 0
        runCli(environment, "profil", "format", "buero", "karte", "--einzug", "links").exitCode shouldBe 0
        runCli(environment, "testseite").exitCode shouldBe 0
        runCli(environment, "einmessen", "--links", "10", "--rechts", "11", "--oben", "10", "--unten", "10").exitCode shouldBe 0
        val printed = runCli(environment, "drucke", bogen.toString())

        printed.exitCode shouldBe 0
        printed.out shouldContain "Kuverts Karte mittig in Fach Tray1 einlegen, linke Kante voraus."
        environment.settingsFile
            .load()
            .profiles
            .getValue("buero")
            .formats
            .getValue("Karte")
            .versatz shouldBe Versatz(0.5, 0.0)
        runner.commands.count { it.first() == "lp" } shouldBe 2
    }

    test("ein eigenes Format, das zu klein für die Marke ist, druckt nicht") {
        val directory = tempdir().toPath()
        directory.resolve("kuvertdruck.yaml").writeText(
            """
            formate:
              Klein:
                breite: 100
                hoehe: 80
                markenlage:
                  rechts: 20
                  oben: 20
            profile:
              p:
                drucker: x
                formate:
                  Klein:
                    einzug: oben
            """.trimIndent(),
        )
        val runner = RecordingRunner()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))

        val result = runCli(testEnvironment(directory, runner), "drucke", bogen.toString())

        result.exitCode shouldBe 1
        result.err shouldContain "passt in der Lesezone mit der Markenlage"
        runner.commands.count { it.first() == "lp" } shouldBe 0
    }
})
