package de.fluchitconsulting.kuvertdruck

import io.kotest.core.spec.style.FunSpec
import io.kotest.core.test.Enabled
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import java.nio.file.Path

private const val VERSION_PROPERTY = "projectVersion"

// Übersprungen, nicht bestanden: Nur Gradle setzt die Eigenschaft, der Editor nicht.
private val withVersionFromBuild =
    if (System.getProperty(VERSION_PROPERTY) != null) {
        Enabled.enabled
    } else {
        Enabled.disabled("Die Fassung aus dem Build steht nur unter Gradle zur Verfügung (./gradlew test).")
    }

/** Weder --version noch die Hilfe lesen die Einstellungen. */
private fun runCli(vararg args: String) = runCli(testEnvironment(Path.of("gibt-es-nicht")), *args)

class MainTest : FunSpec({

    test("--version nennt das Programm und endet mit 0") {
        val result = runCli("--version")

        result.exitCode shouldBe 0
        result.out shouldStartWith "kuvertdruck "
        result.err shouldBe ""
    }

    test("--version nennt die Fassung aus build.gradle.kts").config(enabledOrReasonIf = { withVersionFromBuild }) {
        runCli("--version").out.trim() shouldBe "kuvertdruck ${System.getProperty(VERSION_PROPERTY)}"
    }

    test("ohne Unterkommando steht die Hilfe auf stderr und der Exitcode ist 1") {
        val result = runCli()

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldStartWith "Usage: kuvertdruck"
    }
})
