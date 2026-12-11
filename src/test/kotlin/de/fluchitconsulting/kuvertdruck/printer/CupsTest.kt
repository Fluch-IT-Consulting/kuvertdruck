package de.fluchitconsulting.kuvertdruck.printer

import de.fluchitconsulting.kuvertdruck.RecordingRunner
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.exists

private val job = PrintJob("HP_LaserJet", "Tray1_Man", "Heavy")
private val pdf = "%PDF-1.7 Druckseiten".toByteArray()

class CupsTest : FunSpec({

    test("lp bekommt genau die Optionen aus ADR-0002 und eine Datei mit dem PDF") {
        val runner = RecordingRunner()

        Cups(runner).print(pdf, job)

        val command = runner.commands.single()
        command.dropLast(1) shouldBe
            listOf(
                "lp",
                "-d",
                "HP_LaserJet",
                "-o",
                "media=A4",
                "-o",
                "InputSlot=Tray1_Man",
                "-o",
                "MediaType=Heavy",
                "-o",
                "sides=one-sided",
                "-o",
                "print-scaling=none",
            )
        runner.printed.single() shouldBe pdf
    }

    context("die Datei für lp ist danach weg, auch wenn der Auftrag scheitert") {
        withData(
            mapOf(
                "gedruckt" to RecordingRunner(),
                "lp scheitert" to RecordingRunner { ProcessResult(1, "lp: The printer or class does not exist.") },
                "lp fehlt" to RecordingRunner { throw IOException("Cannot run program \"lp\"") },
            ),
        ) { runner ->
            runCatching { Cups(runner).print(pdf, job) }

            Path.of(runner.commands.single().last()).exists() shouldBe false
        }
    }

    test("scheitert der Auftrag, nennt die Meldung den Drucker und die Ausgabe von lp") {
        val runner = RecordingRunner { ProcessResult(1, "lp: The printer or class does not exist.") }

        shouldThrow<PrinterException> { Cups(runner).print(pdf, job) }.message shouldBe
            "Der Druckauftrag an HP_LaserJet ist gescheitert (lp: 1). lp: The printer or class does not exist."
    }

    test("fehlt lp, sagt die Meldung, dass es CUPS braucht") {
        val runner = RecordingRunner { throw IOException("Cannot run program \"lp\"") }

        shouldThrow<PrinterException> { Cups(runner).print(pdf, job) }.message shouldContain "lp lässt sich nicht starten"
    }

    context("ein Wert, den lp zerlegen oder als Option lesen würde, wird abgelehnt") {
        withData(nameFn = { "„$it“" }, "", "-d", "Manual Feed", "Tray\"1", "Tray'1", "a=b", "a,b", "a\\b") { value ->
            shouldThrow<IllegalArgumentException> { requireLpValue("fach", value) }.message shouldContain "fach: „$value“"
        }
    }

    test("ein Wert, wie ihn lpoptions -l nennt, taugt") {
        shouldNotThrowAny { requireLpValue("fach", "Tray1_Man") }
    }
})
