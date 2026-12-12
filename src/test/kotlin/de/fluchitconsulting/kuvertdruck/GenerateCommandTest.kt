package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.bogen.GridSlot
import de.fluchitconsulting.kuvertdruck.bogen.OhneAnschriftGeometry
import de.fluchitconsulting.kuvertdruck.bogen.TestBogen
import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.Kuvertformat
import de.fluchitconsulting.kuvertdruck.kuvert.MarkeSize
import de.fluchitconsulting.kuvertdruck.kuvert.Zone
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

/** Die Lage aus [workspace]. */
private val workspaceDl = KuvertPlacement(Kuvertformat.BUILT_IN.first { it.name == "DL" }, Einzug.RIGHT)

/** Erst die Marke mit Anschrift, dann die ohne, wie [TestBogen.mixed]. */
private val mixedSizes =
    listOf(MarkeSize(90.0, 47.0), MarkeSize(OhneAnschriftGeometry.MARKE_WIDTH_MM, OhneAnschriftGeometry.MARKE_HEIGHT_MM))

/** Die Zonen, in denen die Marken auf den Druckseiten sitzen; [sizes] in derselben Reihenfolge. */
private fun Path.zones(sizes: List<MarkeSize>): List<Zone?> {
    val pdf = readBytes()
    return sizes.mapIndexed { page, size -> zoneOnPage(pdf, page, workspaceDl, size) }
}

private fun CliResult.druckseitenLines() = out.lines().drop(1).filter { it.isNotEmpty() }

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
        result.err shouldContain "Bogen: $leer"
        directory.resolve("leer.kuvert.pdf").exists() shouldBe false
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

    test("--nr 0 lehnt schon die Kommandozeile ab") {
        val directory = tempdir().toPath()
        val bogen = TestBogen.sideBySide().saveTo(directory.resolve("zwei.pdf"))

        val result = runCli(workspace(directory), "erzeuge", bogen.toString(), "--nr", "0")

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldContain "--nr"
        result.err shouldNotContain "gibt es nicht"
    }

    context("--zone") {
        fun mixed(directory: Path) = TestBogen.mixed().saveTo(directory.resolve("gemischt.pdf"))

        test("ohne die Angabe sitzt jede Marke in der Zone ihrer Art, und nur die mit Anschrift nennt einen Empfänger") {
            val directory = tempdir().toPath()

            val result = runCli(workspace(directory), "erzeuge", mixed(directory).toString())

            result.exitCode shouldBe 0
            result.druckseitenLines() shouldBe
                listOf("Druckseite 1: Empfänger 1 GmbH, Musterstraße 1, 12345 Musterstadt", "Druckseite 2: Marke ohne Anschrift")
            directory.resolve("gemischt.kuvert.pdf").zones(mixedSizes) shouldBe listOf(Zone.LESEZONE, Zone.FRANKIERZONE)
        }

        test("setzt beide Arten in die Frankierzone oder in die Lesezone; die Meldung zur Marke bleibt") {
            Zone.entries.forEach { zone ->
                val directory = tempdir().toPath()

                val result = runCli(workspace(directory), "erzeuge", mixed(directory).toString(), "--zone=${zone.cliName}")

                result.exitCode shouldBe 0
                result.druckseitenLines()[1] shouldBe "Druckseite 2: Marke ohne Anschrift"
                directory.resolve("gemischt.kuvert.pdf").zones(mixedSizes) shouldBe listOf(zone, zone)
            }
        }

        test("mit --nr gilt sie für die gewählte Marke") {
            val directory = tempdir().toPath()
            val bogen = mixed(directory).toString()
            val target = directory.resolve("gemischt.kuvert.pdf")

            runCli(workspace(directory), "erzeuge", bogen, "--nr", "1", "--zone", "frankierzone").exitCode shouldBe 0
            target.zones(mixedSizes.take(1)) shouldBe listOf(Zone.FRANKIERZONE)

            val result = runCli(workspace(directory), "erzeuge", bogen, "--nr", "2", "--zone", "lesezone")
            result.druckseitenLines() shouldBe listOf("Druckseite 1: Marke ohne Anschrift")
            target.zones(mixedSizes.drop(1)) shouldBe listOf(Zone.LESEZONE)
        }

        test("passt die Marke damit nicht aufs Kuvert, entsteht keine Druckseite") {
            val directory = tempdir().toPath()
            directory.resolve("kuvertdruck.yaml").writeText(
                """
                formate:
                  Klein:
                    breite: 80
                    hoehe: 60
                    markenlage:
                      rechts: 10
                      oben: 30
                profile:
                  p:
                    drucker: x
                    formate:
                      Klein:
                        einzug: oben
                """.trimIndent(),
            )
            val bogen = TestBogen.ohneAnschrift().saveTo(directory.resolve("ohne.pdf"))

            runCli(testEnvironment(directory), "erzeuge", bogen.toString()).exitCode shouldBe 0
            val result =
                runCli(
                    testEnvironment(directory),
                    "erzeuge",
                    bogen.toString(),
                    "-o",
                    directory.resolve("neu.pdf").toString(),
                    "--zone",
                    "lesezone",
                )

            result.exitCode shouldBe 1
            result.out shouldBe ""
            result.err shouldContain
                "Eine Marke von 40 × 35,12 mm passt in der Lesezone mit der Markenlage 10 mm von rechts, 30 mm von oben"
            directory.resolve("neu.pdf").exists() shouldBe false
        }

        test("eine andere Zone lehnt schon die Kommandozeile ab") {
            val directory = tempdir().toPath()

            val result = runCli(workspace(directory), "erzeuge", mixed(directory).toString(), "--zone", "mitte")

            result.exitCode shouldBe 1
            result.err shouldContain "--zone"
        }
    }
})
