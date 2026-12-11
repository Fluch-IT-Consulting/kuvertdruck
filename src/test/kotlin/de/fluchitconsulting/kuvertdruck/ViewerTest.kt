package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.bogen.TestBogen
import de.fluchitconsulting.kuvertdruck.printer.PrinterException
import de.fluchitconsulting.kuvertdruck.printer.ProcessResult
import de.fluchitconsulting.kuvertdruck.printer.Viewer
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.IOException
import java.nio.file.Path

class ViewerTest : FunSpec({

    test("unter macOS öffnet --zeigen die Datei in der Vorschau") {
        Viewer(RecordingRunner(), "Mac OS X").command(Path.of("/tmp/a.kuvert.pdf")) shouldBe
            listOf("open", "-a", "Preview", "/tmp/a.kuvert.pdf")
    }

    test("ein relativer Pfad wird absolut, damit -x.pdf keine Option ist") {
        Viewer(RecordingRunner(), "Linux").command(Path.of("-x.kuvert.pdf")).last() shouldBe
            Path.of("-x.kuvert.pdf").toAbsolutePath().toString()
    }

    test("unter Linux mit xdg-open") {
        Viewer(RecordingRunner(), "Linux").command(Path.of("/tmp/a.kuvert.pdf")) shouldBe listOf("xdg-open", "/tmp/a.kuvert.pdf")
    }

    test("anderswo ist --zeigen ein Fehler, und das zeigt sich vorab") {
        shouldThrow<PrinterException> { Viewer(RecordingRunner(), "Windows 11").requireSupported() }.message shouldContain
            "macOS und Linux"
        shouldThrow<PrinterException> { Viewer(RecordingRunner(), "Windows 11").command(Path.of("a.pdf")) }
    }

    test("erzeuge --zeigen öffnet die erzeugte Datei und nennt auf stderr, was im Druckdialog zu wählen ist") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val runner = RecordingRunner()
        workspace(directory)

        val result = runCli(testEnvironment(directory, runner), "erzeuge", bogen.toString(), "--zeigen")

        result.exitCode shouldBe 0
        runner.commands.single() shouldBe listOf("open", "-a", "Preview", directory.resolve("marke.kuvert.pdf").toString())
        result.out shouldBe
            "${directory.resolve("marke.kuvert.pdf")}\nDruckseite 1: Empfänger 1 GmbH, Musterstraße 1, 12345 Musterstadt\n"
        result.err shouldContain "„Skalieren: 100 %“ statt „Einpassen“"
        result.err shouldContain "einseitig"
        result.err shouldContain "InputSlot Tray1, MediaType Envelope"
        result.err shouldContain "Kuverts DL mittig in Fach Tray1 einlegen, rechte Kante voraus."
    }

    test("ohne --zeigen öffnet erzeuge nichts") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val runner = RecordingRunner()
        workspace(directory)

        runCli(testEnvironment(directory, runner), "erzeuge", bogen.toString()).exitCode shouldBe 0

        runner.commands.shouldBeEmpty()
    }

    test("lässt sich der Betrachter nicht öffnen, steht das auf stderr, und die Datei bleibt") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        workspace(directory)
        val linux = testEnvironment(directory, RecordingRunner { throw IOException("Cannot run program \"xdg-open\"") }, "Linux")

        val result = runCli(linux, "erzeuge", bogen.toString(), "--zeigen")

        result.exitCode shouldBe 1
        result.err shouldContain "xdg-open lässt sich nicht starten"
        directory.resolve("marke.kuvert.pdf").toFile().exists() shouldBe true
    }

    test("scheitert der Betrachter, steht seine Meldung auf stderr") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        workspace(directory)
        val failing = testEnvironment(directory, RecordingRunner { ProcessResult(1, "Unable to find application named 'Preview'") })

        val result = runCli(failing, "erzeuge", bogen.toString(), "--zeigen")

        result.exitCode shouldBe 1
        result.err shouldContain "Unable to find application"
        directory.resolve("marke.kuvert.pdf").toFile().exists() shouldBe true
    }

    test("auf einem System ohne Betrachter bricht --zeigen ab, bevor etwas geschrieben ist") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        workspace(directory)
        val runner = RecordingRunner()

        val result = runCli(testEnvironment(directory, runner, "Windows 11"), "erzeuge", bogen.toString(), "--zeigen")

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldContain "nur unter macOS und Linux"
        directory.resolve("marke.kuvert.pdf").toFile().exists() shouldBe false
        runner.commands.shouldBeEmpty()
    }
})
