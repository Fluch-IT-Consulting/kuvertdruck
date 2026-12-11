package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.bogen.GridSlot
import de.fluchitconsulting.kuvertdruck.bogen.Marke
import de.fluchitconsulting.kuvertdruck.bogen.TestBogen
import de.fluchitconsulting.kuvertdruck.bogen.findMarken
import de.fluchitconsulting.kuvertdruck.bogen.load
import de.fluchitconsulting.kuvertdruck.bogen.testEmpfaenger
import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.Kuvertformat
import de.fluchitconsulting.kuvertdruck.kuvert.Markenlage
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.rendering.PDFRenderer
import java.awt.Rectangle
import java.awt.geom.AffineTransform
import java.awt.geom.Point2D
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage
import java.nio.file.Path
import kotlin.io.path.writeText

private const val DPI = 150f
private const val SCALE = DPI / 72.0

/** Ab hier gilt ein Pixel als bedruckt. */
private const val INK = 160

/** So viele Pixel am Rand des Beschnitts darf die Kantenglättung färben. */
private const val SEAM = 2

private val dl = Kuvertformat.BUILT_IN.first { it.name == "DL" }
private val c6 = Kuvertformat.BUILT_IN.first { it.name == "C6" }

private fun Marke.inner() = Rectangle2D.Double(left + inset, bottom + inset, width - 2 * inset, height - 2 * inset)

private fun PDDocument.render(page: Int = 0): BufferedImage = PDFRenderer(this).renderImageWithDPI(page, DPI)

/** [area] in PDF-Punkten mit dem Ursprung unten links, als Pixel des Bildes einer A4-Seite. */
private fun pixels(area: Rectangle2D): Rectangle {
    val pageHeight = PDRectangle.A4.height * SCALE
    return Rectangle(
        (area.minX * SCALE).toInt(),
        (pageHeight - area.maxY * SCALE).toInt(),
        (area.width * SCALE).toInt(),
        (area.height * SCALE).toInt(),
    )
}

/** 0 für Weiß, 255 für Schwarz. */
private fun BufferedImage.darkness(x: Int, y: Int): Int {
    val rgb = getRGB(x, y)
    return 255 - ((rgb shr 16 and 0xff) + (rgb shr 8 and 0xff) + (rgb and 0xff)) / 3
}

private fun BufferedImage.inked(x: Int, y: Int): Boolean = darkness(x, y) > 255 - INK

/** Die Summe der Schwärzung: Anders als gezählte Pixel hängt sie kaum davon ab, wie die Kanten geglättet sind. */
private fun BufferedImage.inkInside(area: Rectangle): Long =
    (area.x until area.x + area.width).sumOf { x -> (area.y until area.y + area.height).sumOf { y -> darkness(x, y).toLong() } }

private fun BufferedImage.inkOutside(area: Rectangle): Int {
    val grown = Rectangle(area.x - SEAM, area.y - SEAM, area.width + 2 * SEAM, area.height + 2 * SEAM)
    return (0 until width).sumOf { x -> (0 until height).count { y -> !grown.contains(x, y) && inked(x, y) } }
}

private fun AffineTransform.at(x: Double, y: Double): Point2D = transform(Point2D.Double(x, y), null)

private fun Point2D.shouldBeAt(expected: Point2D) {
    x shouldBe (expected.x plusOrMinus 1e-6)
    y shouldBe (expected.y plusOrMinus 1e-6)
}

private fun Druckseiten.load(): PDDocument = Loader.loadPDF(pdf)

class DruckseitenTest : FunSpec({

    fun saved(bogen: TestBogen): Path = bogen.saveTo(tempdir().toPath().resolve("bogen.pdf"))

    fun druckseitenOf(bogen: TestBogen, placement: KuvertPlacement = KuvertPlacement(dl, Einzug.RIGHT), number: Int? = null) =
        druckseiten(saved(bogen), placement, number)

    context("die Druckseite trägt den Inhalt der Marke vollständig und nichts von den Schnittmarken") {
        withData(
            nameFn = { "${it.format.name}, ${it.einzug.description}" },
            KuvertPlacement(dl, Einzug.RIGHT),
            KuvertPlacement(dl, Einzug.LEFT),
            KuvertPlacement(c6, Einzug.TOP),
            KuvertPlacement(c6, Einzug.BOTTOM),
        ) { placement ->
            TestBogen.registered().load().use { bogen ->
                val marke = findMarken(bogen).single()
                val onBogen = bogen.render().inkInside(pixels(marke.inner()))

                druckseitenOf(TestBogen.registered(), placement).load().use { druckseiten ->
                    druckseiten.numberOfPages shouldBe 1
                    val image = druckseiten.render()
                    val area = pixels(bogenToPage(marke, placement).createTransformedShape(marke.inner()).bounds2D)

                    onBogen shouldBeGreaterThan 1_000_000L
                    image.inkInside(area).toDouble() shouldBe (onBogen.toDouble() plusOrMinus onBogen * 0.02)
                    image.inkOutside(area) shouldBe 0
                }
            }
        }
    }

    context("die Ecken der Marke landen dort, wo sie in Leserichtung auf dem Kuvert sitzen") {
        withData(
            nameFn = { it.description },
            Einzug.entries.toList(),
        ) { einzug ->
            val placement = KuvertPlacement(c6, einzug)
            val marke =
                TestBogen
                    .registered()
                    .load()
                    .use { findMarken(it) }
                    .single()
            val onKuvert = placement.markeOnKuvert(marke.widthMm, marke.heightMm)
            val t = bogenToPage(marke, placement)

            // Links oben auf dem Bogen ist links oben auf dem Kuvert, rechts unten ist rechts unten: nichts gespiegelt.
            t.at(marke.left, marke.top).shouldBeAt(placement.toPage().at(onKuvert.minX, onKuvert.minY))
            t.at(marke.right, marke.bottom).shouldBeAt(placement.toPage().at(onKuvert.maxX, onKuvert.maxY))
            t.determinant shouldBe (1.0 plusOrMinus 1e-9)
        }
    }

    test("eine Seitenbox außerhalb von 0,0 ergibt dieselbe Druckseite") {
        val placement = KuvertPlacement(dl, Einzug.RIGHT)

        fun inkOf(bogen: TestBogen): Pair<Long, Int> =
            bogen.load().use { document ->
                val marke = findMarken(document).single()
                druckseitenOf(bogen, placement).load().use { pages ->
                    val image = pages.render()
                    val area = pixels(bogenToPage(marke, placement).createTransformedShape(marke.inner()).bounds2D)
                    image.inkInside(area) to image.inkOutside(area)
                }
            }

        val (reference, _) = inkOf(TestBogen.inGrid(GridSlot(0, 0)))
        val (shifted, outside) = inkOf(TestBogen.onShiftedPage())

        shifted.toDouble() shouldBe (reference.toDouble() plusOrMinus reference * 0.01)
        outside shouldBe 0
    }

    test("jede Marke eines Bogens wird eine eigene Druckseite, mit ihrem Empfänger") {
        val result = druckseitenOf(TestBogen.inGrid(GridSlot(0, 0), GridSlot(0, 1)))

        result.load().use { it.numberOfPages shouldBe 2 }
        result.pages shouldBe listOf(Druckseite(1, testEmpfaenger(1)), Druckseite(2, testEmpfaenger(2)))
    }

    test("number wählt eine Marke in der Druckreihenfolge, gezählt wird die Seite der erzeugten Datei") {
        val result = druckseitenOf(TestBogen.inGrid(GridSlot(0, 0), GridSlot(0, 1), GridSlot(1, 0)), number = 3)

        result.load().use { it.numberOfPages shouldBe 1 }
        result.pages shouldBe listOf(Druckseite(1, testEmpfaenger(3)))
    }

    test("ohne erkennbaren Empfänger entsteht die Druckseite trotzdem, mit leerem Empfänger") {
        druckseitenOf(TestBogen.withoutEmpfaenger()).pages shouldBe listOf(Druckseite(1, emptyList()), Druckseite(2, emptyList()))
    }

    context("ein Bogen, aus dem keine Druckseiten werden, ist ein Fehler mit Meldung für den Benutzer") {
        test("eine Datei, die kein PDF ist") {
            val text = tempdir().toPath().resolve("text.pdf").also { it.writeText("kein PDF") }

            shouldThrow<DruckseitenException> { druckseiten(text, KuvertPlacement(dl, Einzug.RIGHT)) }.message shouldContain
                "$text ist kein lesbares PDF"
        }

        test("ein Bogen ohne Schnittmarken") {
            val bogen = saved(TestBogen(emptyList()))

            shouldThrow<DruckseitenException> { druckseiten(bogen, KuvertPlacement(dl, Einzug.RIGHT)) }.message shouldBe
                "$bogen trägt keine Schnittmarken und damit keine Marke."
        }

        test("eine Nummer hinter der letzten Marke nennt die Anzahl") {
            val bogen = saved(TestBogen.sideBySide())

            shouldThrow<DruckseitenException> { druckseiten(bogen, KuvertPlacement(dl, Einzug.RIGHT), 3) }.message shouldBe
                "Marke 3 gibt es nicht; $bogen trägt 2."
        }

        test("eine gedrehte Seite") {
            shouldThrow<DruckseitenException> { druckseitenOf(TestBogen.rotated()) }.message shouldBe
                "Seite 1 des Bogens ist gedreht; das kann Kuvertdruck nicht."
        }

        test("eine Marke, die nicht aufs Kuvert passt") {
            val klein = KuvertPlacement(Kuvertformat("Klein", 100.0, 60.0, Markenlage(20.0, 5.0)), Einzug.TOP)

            shouldThrow<DruckseitenException> { druckseitenOf(TestBogen.registered(), klein) }.message shouldContain
                "passt mit der Markenlage 20 mm von rechts, 5 mm von oben nicht auf das Klein"
        }
    }
})
