package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.bogen.GridSlot
import de.fluchitconsulting.kuvertdruck.bogen.Marke
import de.fluchitconsulting.kuvertdruck.bogen.TestBogen
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.common.PDRectangle
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.writeText

/** Ein Ordner mit Einstellungen, in denen DL im Profil „buero“ eingemessen ist. */
fun workspace(directory: Path): Environment {
    directory.resolve("kuvertdruck.yaml").writeText(
        """
        standardprofil: buero
        profile:
          buero:
            drucker: HP_LaserJet
            formate:
              DL:
                einzug: rechts
        """.trimIndent(),
    )
    return testEnvironment(directory)
}

fun TestBogen.saveTo(path: Path): Path {
    toPdf().use { it.save(path.toFile()) }
    return path
}

class GenerateCommandTest : FunSpec({

    test("neben dem Bogen entsteht <bogen>.kuvert.pdf, und stdout nennt die Datei") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))

        val result = runCli(workspace(directory), "erzeuge", bogen.toString())

        result.exitCode shouldBe 0
        result.err shouldBe ""
        val target = directory.resolve("marke.kuvert.pdf")
        result.out.lines().first() shouldBe target.toString()
        Loader.loadPDF(target.toFile()).use { it.numberOfPages shouldBe 1 }
    }

    test("-o wählt die Datei, eine vorhandene wird überschrieben, der Bogen bleibt unberührt") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val before = bogen.readBytes()
        val target = directory.resolve("ziel.pdf").also { it.writeText("alt") }

        val result = runCli(workspace(directory), "erzeuge", bogen.toString(), "-o", target.toString())

        result.exitCode shouldBe 0
        Loader.loadPDF(target.toFile()).use { it.numberOfPages shouldBe 1 }
        bogen.readBytes() shouldBe before
    }

    test("die Druckseiten überschreiben nie den Bogen") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))
        val before = bogen.readBytes()

        val result = runCli(workspace(directory), "erzeuge", bogen.toString(), "-o", bogen.toString())

        result.exitCode shouldBe 1
        result.err shouldContain "überschreiben"
        bogen.readBytes() shouldBe before
    }

    test("ein Bogen ohne Schnittmarken wird mit klarer Meldung abgelehnt") {
        val directory = tempdir().toPath()
        val leer = directory.resolve("leer.pdf")
        PDDocument().use {
            it.addPage(PDPage(PDRectangle.A4))
            it.save(leer.toFile())
        }

        val result = runCli(workspace(directory), "erzeuge", leer.toString())

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldContain "keine Schnittmarken"
        directory.resolve("leer.kuvert.pdf").exists() shouldBe false
    }

    test("eine Datei, die kein PDF ist, wird abgelehnt") {
        val directory = tempdir().toPath()
        val text = directory.resolve("text.pdf").also { it.writeText("kein PDF") }

        val result = runCli(workspace(directory), "erzeuge", text.toString())

        result.exitCode shouldBe 1
        result.err shouldContain "kein lesbares PDF"
    }

    test("ohne Druckerprofil ein Fehler auf stderr") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))

        val result = runCli(testEnvironment(directory), "erzeuge", bogen.toString())

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldContain "kein Druckerprofil"
    }

    test("--profil und --kuvert wählen Profil und Format") {
        val directory = tempdir().toPath()
        directory.resolve("kuvertdruck.yaml").writeText(
            """
            standardprofil: buero
            profile:
              buero:
                drucker: x
              zuhause:
                drucker: y
                formate:
                  DL:
                    einzug: rechts
                  C6:
                    einzug: oben
            """.trimIndent(),
        )
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))

        val result = runCli(testEnvironment(directory), "erzeuge", bogen.toString(), "--profil", "zuhause", "--kuvert", "C6")

        result.exitCode shouldBe 0
    }

    test("ohne Druckerprofil nennt der Fehler die Einstellungsdatei") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))

        val result = runCli(testEnvironment(directory), "erzeuge", bogen.toString())

        result.err shouldContain directory.resolve("kuvertdruck.yaml").toString()
    }

    test("ein Ziel in einem fehlenden Ordner ist eine Meldung und kein Stacktrace") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))

        val result = runCli(workspace(directory), "erzeuge", bogen.toString(), "-o", directory.resolve("fehlt/ziel.pdf").toString())

        result.exitCode shouldBe 1
        result.err shouldContain "Schreiben ist gescheitert"
    }

    test("ohne --nr wird jede Marke eine Druckseite, mit --nr nur die gewählte") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.sideBySide().saveTo(directory.resolve("zwei.pdf"))
        val target = directory.resolve("zwei.kuvert.pdf")

        runCli(workspace(directory), "erzeuge", bogen.toString()).exitCode shouldBe 0
        Loader.loadPDF(target.toFile()).use { it.numberOfPages shouldBe 2 }

        runCli(workspace(directory), "erzeuge", bogen.toString(), "--nr", "2").exitCode shouldBe 0
        Loader.loadPDF(target.toFile()).use { it.numberOfPages shouldBe 1 }
    }

    test("stdout nennt zu jeder Druckseite den Empfänger, mit Zusatz") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.sideBySide().saveTo(directory.resolve("zwei.pdf"))

        val result = runCli(workspace(directory), "erzeuge", bogen.toString())

        result.out
            .lines()
            .drop(1)
            .filter { it.isNotEmpty() } shouldBe
            listOf(
                "Druckseite 1: Empfänger 1 GmbH, Musterstraße 1, 12345 Musterstadt",
                "Druckseite 2: z. Hd. Abteilung 2, Empfänger 2 GmbH, Musterstraße 2, 12345 Musterstadt",
            )
    }

    test("mit --nr nennt die eine Druckseite den Empfänger der gewählten Marke") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.inGrid(GridSlot(0, 0), GridSlot(0, 1), GridSlot(1, 0)).saveTo(directory.resolve("drei.pdf"))

        val result = runCli(workspace(directory), "erzeuge", bogen.toString(), "--nr", "3")

        result.out.lines()[1] shouldBe "Druckseite 1: Empfänger 3 GmbH, Musterstraße 3, 12345 Musterstadt"
    }

    test("ohne erkennbaren Empfänger sagt die Zeile das, und die Druckseite entsteht trotzdem") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.withoutEmpfaenger().saveTo(directory.resolve("ohne.pdf"))

        val result = runCli(workspace(directory), "erzeuge", bogen.toString())

        result.exitCode shouldBe 0
        result.out
            .lines()
            .drop(1)
            .filter { it.isNotEmpty() } shouldBe
            listOf("Druckseite 1: (Empfänger nicht erkannt)", "Druckseite 2: (Empfänger nicht erkannt)")
        Loader.loadPDF(directory.resolve("ohne.kuvert.pdf").toFile()).use { it.numberOfPages shouldBe 2 }
    }

    test("--nr zählt ab 1 in der Reihenfolge der erkannten Marken") {
        val marken = (1..3).map { Marke(0, it * 100.0, 0.0, it * 100.0 + 90, 50.0, 7.0) }
        val bogen = Path.of("bogen.pdf")

        chooseMarken(marken, null, bogen) shouldBe marken
        chooseMarken(marken, 1, bogen) shouldBe listOf(marken[0])
        chooseMarken(marken, 3, bogen) shouldBe listOf(marken[2])
    }

    test("--nr hinter der letzten Marke ist ein Fehler, der die Anzahl nennt") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.sideBySide().saveTo(directory.resolve("zwei.pdf"))

        val result = runCli(workspace(directory), "erzeuge", bogen.toString(), "--nr", "3")

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldContain "Marke 3 gibt es nicht"
        result.err shouldContain "trägt 2"
    }

    test("--nr 0 lehnt schon die Kommandozeile ab") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.sideBySide().saveTo(directory.resolve("zwei.pdf"))

        val result = runCli(workspace(directory), "erzeuge", bogen.toString(), "--nr", "0")

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldContain "--nr"
        result.err shouldNotContain "gibt es nicht"
    }

    test("ein Format, das nicht ins Fach passt, ist ein Fehler") {
        val directory = tempdir().toPath()
        directory.resolve("kuvertdruck.yaml").writeText(
            "profile:\n  buero:\n    drucker: x\n    formate:\n      DL:\n        einzug: oben\n",
        )
        val bogen = TestBogen.registered().saveTo(directory.resolve("marke.pdf"))

        val result = runCli(testEnvironment(directory), "erzeuge", bogen.toString())

        result.exitCode shouldBe 1
        result.err shouldContain "ins Fach passen höchstens 216 mm"
    }
})
