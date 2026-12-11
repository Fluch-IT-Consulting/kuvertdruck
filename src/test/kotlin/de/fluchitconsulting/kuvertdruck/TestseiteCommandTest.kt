package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.printer.PLAIN_MEDIA_TYPE
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.apache.pdfbox.Loader
import org.apache.pdfbox.contentstream.operator.Operator
import org.apache.pdfbox.pdfparser.PDFStreamParser
import kotlin.io.path.writeText

class TestseiteCommandTest : FunSpec({

    test("testseite druckt den Rahmen für das eingemessene Format auf den Drucker des Profils") {
        val directory = tempdir().toPath()
        val runner = RecordingRunner()
        workspace(directory)

        val result = runCli(testEnvironment(directory, runner), "testseite")

        result.exitCode shouldBe 0
        Loader.loadPDF(runner.printed.single()).use { it.numberOfPages shouldBe 1 }
        runner.commands.single().take(3) shouldBe listOf("lp", "-d", "HP_LaserJet")
        runner.commands.single() shouldContainRun listOf("-o", "MediaType=Envelope")
        result.out shouldContain "Kuverts DL mittig in Fach Tray1 einlegen, rechte Kante voraus."
        result.out shouldContain "kuvertdruck einmessen --profil buero --kuvert DL"
    }

    test("testseite --umriss druckt den Umriss auf Normalpapier, ohne zum Einmessen aufzufordern") {
        val directory = tempdir().toPath()
        val runner = RecordingRunner()
        workspace(directory)

        val result = runCli(testEnvironment(directory, runner), "testseite", "--umriss")

        result.exitCode shouldBe 0
        runner.commands.single() shouldContainRun listOf("-o", "MediaType=$PLAIN_MEDIA_TYPE")
        result.out shouldContain "Normalpapier"
        result.out shouldNotContain "einmessen"
        // Nur der Umriss ist gestrichelt.
        Loader.loadPDF(runner.printed.single()).use { pdf ->
            PDFStreamParser(pdf.getPage(0)).parse().filterIsInstance<Operator>().any { it.name == "d" } shouldBe true
        }
    }

    test("testseite für ein Format, das nicht ins Fach passt, druckt nichts") {
        val directory = tempdir().toPath()
        directory.resolve("kuvertdruck.yaml").writeText("profile:\n  p:\n    drucker: x\n    formate:\n      C5:\n        einzug: oben\n")
        val runner = RecordingRunner()

        val result = runCli(testEnvironment(directory, runner), "testseite")

        result.exitCode shouldBe 1
        result.err shouldContain "ins Fach passen höchstens"
        runner.commands.shouldBeEmpty()
    }
})
