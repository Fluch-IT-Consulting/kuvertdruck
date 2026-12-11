package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.bogen.TestBogen
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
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
