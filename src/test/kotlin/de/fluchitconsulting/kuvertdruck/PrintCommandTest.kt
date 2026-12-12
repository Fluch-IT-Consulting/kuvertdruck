package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.bogen.OhneAnschriftGeometry
import de.fluchitconsulting.kuvertdruck.bogen.TestBogen
import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.Kuvertformat
import de.fluchitconsulting.kuvertdruck.kuvert.MarkeSize
import de.fluchitconsulting.kuvertdruck.kuvert.Zone
import de.fluchitconsulting.kuvertdruck.printer.ProcessResult
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.apache.pdfbox.Loader
import java.io.IOException
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText

class PrintCommandTest : FunSpec({

    test("gedruckt wird je Marke eine Druckseite") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.sideBySide().saveTo(directory.resolve("zwei.pdf"))
        val runner = RecordingRunner { ProcessResult(0, "request id is HP_LaserJet-1") }
        workspace(directory)

        val result = runCli(testEnvironment(directory, runner), "drucke", bogen.toString())

        result.exitCode shouldBe 0
        Loader.loadPDF(runner.printed.single()).use { it.numberOfPages shouldBe 2 }
    }

    test("neben dem Bogen entsteht keine Datei") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        workspace(directory)

        runCli(testEnvironment(directory), "drucke", bogen.toString()).exitCode shouldBe 0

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

    test("--zone setzt auch beim Drucken die Marken in diese Zone, und eine Marke ohne Anschrift nennt keinen Empfänger") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.ohneAnschrift().saveTo(directory.resolve("ohne.pdf"))
        val runner = RecordingRunner()
        workspace(directory)

        val result = runCli(testEnvironment(directory, runner), "drucke", bogen.toString(), "--zone", "lesezone")

        result.exitCode shouldBe 0
        result.out.lines().first() shouldBe "Druckseite 1: Marke ohne Anschrift"
        val dl = KuvertPlacement(Kuvertformat.BUILT_IN.first { it.name == "DL" }, Einzug.RIGHT)
        zoneOnPage(
            runner.printed.single(),
            0,
            dl,
            MarkeSize(OhneAnschriftGeometry.MARKE_WIDTH_MM, OhneAnschriftGeometry.MARKE_HEIGHT_MM),
        ) shouldBe
            Zone.LESEZONE
    }
})
