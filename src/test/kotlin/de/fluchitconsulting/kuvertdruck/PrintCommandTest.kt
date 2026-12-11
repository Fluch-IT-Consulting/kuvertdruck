package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.bogen.TestBogen
import de.fluchitconsulting.kuvertdruck.printer.ProcessResult
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.apache.pdfbox.Loader
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText

class PrintCommandTest : FunSpec({

    test("lp bekommt genau die Optionen aus ADR-0002 und eine Datei mit den Druckseiten") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.sideBySide().saveTo(directory.resolve("zwei.pdf"))
        var pages = 0
        val runner =
            RecordingRunner { command ->
                Loader.loadPDF(Path.of(command.last()).toFile()).use { pages = it.numberOfPages }
                ProcessResult(0, "request id is HP_LaserJet-1")
            }
        workspace(directory)

        val result = runCli(testEnvironment(directory, runner), "drucke", bogen.toString())

        result.exitCode shouldBe 0
        val command = runner.commands.single()
        command.dropLast(1) shouldBe
            listOf(
                "lp",
                "-d",
                "HP_LaserJet",
                "-o",
                "media=A4",
                "-o",
                "InputSlot=Tray1",
                "-o",
                "MediaType=Envelope",
                "-o",
                "sides=one-sided",
                "-o",
                "print-scaling=none",
            )
        pages shouldBe 2
    }

    test("die Datei für lp ist danach weg, und neben dem Bogen entsteht keine") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val runner = RecordingRunner()
        workspace(directory)

        runCli(testEnvironment(directory, runner), "drucke", bogen.toString()).exitCode shouldBe 0

        Path.of(runner.commands.single().last()).exists() shouldBe false
        directory.listDirectoryEntries().map { it.fileName.toString() }.sorted() shouldBe listOf("kuvertdruck.yaml", "marke.pdf")
    }

    test("Fach und Papiersorte kommen aus dem Profil") {
        val directory = tempdir().toPath()
        directory.resolve("kuvertdruck.yaml").writeText(
            "profile:\n  p:\n    drucker: M602\n    fach: Tray1_Man\n    papiersorte: Heavy\n    formate:\n      DL:\n        einzug: links\n",
        )
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val runner = RecordingRunner()

        runCli(testEnvironment(directory, runner), "drucke", bogen.toString()).exitCode shouldBe 0

        runner.commands.single() shouldContainRun listOf("-d", "M602")
        runner.commands.single() shouldContainRun listOf("-o", "InputSlot=Tray1_Man", "-o", "MediaType=Heavy")
    }

    test("stdout nennt die Druckseiten mit Empfänger und wie die Kuverts einzulegen sind") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.sideBySide().saveTo(directory.resolve("zwei.pdf"))

        val result = runCli(workspace(directory), "drucke", bogen.toString(), "--nr", "1")

        result.out.lines().filter { it.isNotEmpty() } shouldBe
            listOf(
                "Druckseite 1: Empfänger 1 GmbH, Musterstraße 1, 12345 Musterstadt",
                "Kuverts DL mittig in Fach Tray1 einlegen, rechte Kante voraus.",
            )
        result.err shouldBe ""
    }

    test("fehlt lp, steht eine klare Meldung auf stderr") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val runner = RecordingRunner { throw IOException("Cannot run program \"lp\"") }
        workspace(directory)

        val result = runCli(testEnvironment(directory, runner), "drucke", bogen.toString())

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldContain "lp lässt sich nicht starten"
        Path.of(runner.commands.single().last()).exists() shouldBe false
    }

    test("scheitert der Auftrag, steht die Meldung von lp auf stderr") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val runner = RecordingRunner { ProcessResult(1, "lp: The printer or class does not exist.") }
        workspace(directory)

        val result = runCli(testEnvironment(directory, runner), "drucke", bogen.toString())

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldContain "The printer or class does not exist."
        Path.of(runner.commands.single().last()).exists() shouldBe false
    }

    test("passt eine Marke nicht, wird nichts gedruckt") {
        val directory = tempdir().toPath()
        directory.resolve("kuvertdruck.yaml").writeText("profile:\n  p:\n    drucker: x\n    formate:\n      DL:\n        einzug: oben\n")
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val runner = RecordingRunner()

        val result = runCli(testEnvironment(directory, runner), "drucke", bogen.toString())

        result.exitCode shouldBe 1
        result.err shouldContain "ins Fach passen höchstens"
        runner.commands.shouldBeEmpty()
    }

    test("ohne Druckerprofil wird nichts gedruckt") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val runner = RecordingRunner()

        val result = runCli(testEnvironment(directory, runner), "drucke", bogen.toString())

        result.exitCode shouldBe 1
        result.err shouldContain "kein Druckerprofil"
        runner.commands shouldHaveSize 0
    }
})

private infix fun List<String>.shouldContainRun(part: List<String>) {
    windowed(part.size).any { it == part } shouldBe true
}
