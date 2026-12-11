package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.kuvert.Versatz
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class EinmessenCommandTest : FunSpec({

    test("einmessen rechnet den Korrekturschritt, speichert ihn und zeigt alten und neuen Versatz") {
        val directory = tempdir().toPath()
        val environment = workspace(directory)

        val result = runCli(environment, "einmessen", "--links", "9", "--rechts", "11", "--oben", "10.5", "--unten", "9.5")

        result.exitCode shouldBe 0
        result.err shouldBe ""
        result.out.lines().take(3) shouldBe listOf("Versatz für DL im Druckerprofil buero:", "  x 0 → 1 mm", "  y 0 → -0,5 mm")
        environment.settingsFile
            .load()
            .profiles
            .getValue("buero")
            .formats
            .getValue("DL")
            .versatz shouldBe Versatz(1.0, -0.5)
    }

    test("einmessen ein zweites Mal rechnet vom gespeicherten Versatz aus weiter") {
        val directory = tempdir().toPath()
        val environment = workspace(directory)
        runCli(environment, "einmessen", "--links", "9", "--rechts", "11", "--oben", "10", "--unten", "10")

        val result = runCli(environment, "einmessen", "--links", "9.5", "--rechts", "10.5", "--oben", "10", "--unten", "10")

        result.out shouldContain "x 1 → 1,5 mm"
    }

    test("misst das Kuvert anders, warnt einmessen auf stderr und rechnet trotzdem") {
        val directory = tempdir().toPath()
        val environment = workspace(directory)

        val result = runCli(environment, "einmessen", "--links", "10", "--rechts", "10", "--oben", "9", "--unten", "9")

        result.exitCode shouldBe 0
        result.err shouldBe "Warnung: Das Kuvert ist vermutlich 108 statt 110 mm hoch.\n"
        result.out shouldContain "y 0 → 0 mm"
    }

    test("ohne alle vier Abstände lehnt die Kommandozeile ab und speichert nichts") {
        val directory = tempdir().toPath()
        val environment = workspace(directory)

        val result = runCli(environment, "einmessen", "--links", "9", "--rechts", "11", "--oben", "10")

        result.exitCode shouldBe 1
        result.err shouldContain "--unten"
        environment.settingsFile
            .load()
            .profiles
            .getValue("buero")
            .formats
            .getValue("DL")
            .versatz shouldBe Versatz()
    }

    test("Abstände mit Dezimalkomma gelten, und der Versatz wird auf 0,01 mm gerundet gespeichert") {
        val directory = tempdir().toPath()
        val environment = workspace(directory)

        runCli(environment, "einmessen", "--links", "10,2", "--rechts", "10,4", "--oben", "10", "--unten", "10").exitCode shouldBe 0

        environment.settingsFile
            .load()
            .profiles
            .getValue("buero")
            .formats
            .getValue("DL")
            .versatz.xMm shouldBe 0.1
    }

    test("ein Abstand, der keine Zahl ist, wird abgelehnt") {
        val directory = tempdir().toPath()

        val result = runCli(workspace(directory), "einmessen", "--links", "NaN", "--rechts", "10", "--oben", "10", "--unten", "10")

        result.exitCode shouldBe 1
        result.err shouldContain "kein Abstand"
    }
})
