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
import de.fluchitconsulting.kuvertdruck.kuvert.MarkePlacement
import de.fluchitconsulting.kuvertdruck.kuvert.MarkeSize
import de.fluchitconsulting.kuvertdruck.kuvert.Markenlage
import de.fluchitconsulting.kuvertdruck.kuvert.Zone
import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.rendering.PDFRenderer
import java.awt.Rectangle
import java.awt.geom.AffineTransform
import java.awt.geom.Rectangle2D
import java.awt.image.BufferedImage

private const val DPI = 150f
private const val SCALE = DPI / 72.0

/** Ab hier gilt ein Pixel als bedruckt. */
private const val INK = 160

/** So viele Pixel am Rand des Beschnitts darf die Kantenglättung färben. */
private const val SEAM = 2

private val dl = Kuvertformat.BUILT_IN.first { it.name == "DL" }
private val c6 = Kuvertformat.BUILT_IN.first { it.name == "C6" }

private fun erkannt(number: Int) = Anschrift.Erkannt(testEmpfaenger(number))

private fun Marke.bounds() = Rectangle2D.Double(left, bottom, width, height)

/** Die linke, rechte, obere und untere Hälfte der Marke in Bogenkoordinaten. */
private fun Marke.halves() =
    listOf(
        Rectangle2D.Double(left, bottom, width / 2, height),
        Rectangle2D.Double(left + width / 2, bottom, width / 2, height),
        Rectangle2D.Double(left, bottom + height / 2, width, height / 2),
        Rectangle2D.Double(left, bottom, width, height / 2),
    )

/**
 * Bogenkoordinaten → Seitenkoordinaten der Druckseite, wie die Marke in der [zone] liegen muss: der Schritt vom Bogen
 * zur Marke hier gerechnet, der Platz auf dem Kuvert von [KuvertPlacement.place].
 */
private fun Marke.toPage(placement: KuvertPlacement, zone: Zone? = null): AffineTransform {
    val k = PT_PER_MM
    val bogenToMarke = AffineTransform(1 / k, 0.0, 0.0, -1 / k, -left / k, top / k)
    val placed = placement.place(MarkeSize(widthMm, heightMm), zone).shouldBeInstanceOf<MarkePlacement.Placed>()
    return placed.toPage().apply { concatenate(bogenToMarke) }
}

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

private fun Druckseiten.load(): PDDocument = Loader.loadPDF(pdf)

class DruckseitenTest : FunSpec({

    fun druckseitenOf(
        bogen: TestBogen,
        placement: KuvertPlacement = KuvertPlacement(dl, Einzug.RIGHT),
        number: Int? = null,
        zone: Zone? = null,
    ) = druckseiten(bogen.bytes(), placement, number, zone)

    val placements =
        listOf(
            KuvertPlacement(dl, Einzug.RIGHT),
            KuvertPlacement(dl, Einzug.LEFT),
            KuvertPlacement(c6, Einzug.TOP),
            KuvertPlacement(c6, Einzug.BOTTOM),
        )
    val bogenArten = mapOf("mit Anschrift" to TestBogen.registered(), "ohne Anschrift" to TestBogen.ohneAnschrift())

    context("die Druckseite trägt den Inhalt der Marke vollständig, auch was nah an ihren Kanten steht") {
        withData(
            nameFn = { (art, placement) -> "$art, ${placement.format.name}, ${placement.einzug.description}" },
            bogenArten.keys.flatMap { art -> placements.map { art to it } },
        ) { (art, placement) ->
            val bogen = bogenArten.getValue(art)
            val marke = bogen.load().use { findMarken(it).single() }
            // Ohne Schnittmarken gerendert zählt nur der Inhalt, und zwar bis an die Kanten der Marke.
            val onBogen = bogen.withoutCrosses().load().use { it.render().inkInside(pixels(marke.bounds())) }

            druckseitenOf(bogen, placement).load().use { druckseiten ->
                druckseiten.numberOfPages shouldBe 1
                val image = druckseiten.render()
                val area = pixels(marke.toPage(placement).createTransformedShape(marke.bounds()).bounds2D)

                onBogen shouldBeGreaterThan 1_000_000L
                // Die Kantenglättung verschiebt die Summe um bis zu 2,5 %; der Beschnitt um die Armlänge nahm 22 % (#31).
                image.inkInside(area).toDouble() shouldBe (onBogen.toDouble() plusOrMinus onBogen * 0.03)
                image.inkOutside(area) shouldBe 0
            }
        }
    }

    context("von den Schnittmarken kommt nichts auf die Druckseite") {
        withData(bogenArten) { bogen ->
            druckseitenOf(bogen.onlyCrosses()).load().use { druckseiten ->
                druckseiten.render().inkOutside(Rectangle()) shouldBe 0
            }
        }
    }

    context("die Marke steht auf der Druckseite in Leserichtung, nichts ist gespiegelt") {
        withData(
            nameFn = { it.description },
            Einzug.entries.toList(),
        ) { einzug ->
            val placement = KuvertPlacement(c6, einzug)
            val bogen = TestBogen.registered()
            val marke = bogen.load().use { findMarken(it).single() }
            val onBogen = bogen.withoutCrosses().load().use { it.render() }

            druckseitenOf(bogen, placement).load().use { druckseiten ->
                val image = druckseiten.render()
                // Jede Hälfte trägt anderes; gespiegelt oder gedreht läge eine dort, wo die gegenüberliegende hingehört.
                marke.halves().forEach { half ->
                    val expected = onBogen.inkInside(pixels(half)).toDouble()
                    val actual = image.inkInside(pixels(marke.toPage(placement).createTransformedShape(half).bounds2D))
                    actual.toDouble() shouldBe (expected plusOrMinus expected * 0.03)
                }
            }
        }
    }

    test("eine Seitenbox außerhalb von 0,0 ergibt dieselbe Druckseite") {
        val placement = KuvertPlacement(dl, Einzug.RIGHT)

        fun inkOf(bogen: TestBogen): Pair<Long, Int> =
            bogen.load().use { document ->
                val marke = findMarken(document).single()
                druckseitenOf(bogen, placement).load().use { pages ->
                    val image = pages.render()
                    val area = pixels(marke.toPage(placement, Zone.LESEZONE).createTransformedShape(marke.content).bounds2D)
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
        result.pages shouldBe listOf(Druckseite(1, erkannt(1)), Druckseite(2, erkannt(2)))
    }

    test("number wählt eine Marke in der Druckreihenfolge, gezählt wird die Seite der erzeugten Datei") {
        val result = druckseitenOf(TestBogen.inGrid(GridSlot(0, 0), GridSlot(0, 1), GridSlot(1, 0)), number = 3)

        result.load().use { it.numberOfPages shouldBe 1 }
        result.pages shouldBe listOf(Druckseite(1, erkannt(3)))
    }

    /** Die Marke liegt mit ihrem Inhalt in der [zone], und außerhalb ist nichts gedruckt. */
    fun Druckseiten.shouldShowIn(page: Int, marke: Marke, placement: KuvertPlacement, zone: Zone) =
        load().use { druckseiten ->
            val image = druckseiten.render(page)
            val area = pixels(marke.toPage(placement, zone).createTransformedShape(marke.content).bounds2D)
            image.inkInside(area) shouldBeGreaterThan 100_000L
            image.inkOutside(area) shouldBe 0
        }

    context("auf einem gemischten Bogen sitzt jede Marke nach ihrer Art, auf jedem Kuvertformat und mit jedem Einzug") {
        withData(
            nameFn = { "${it.format.name}, ${it.einzug.description}" },
            Kuvertformat.BUILT_IN
                .flatMap { format ->
                    Einzug.entries.map { KuvertPlacement(format, it) }
                }.filter { it.trayProblem() == null },
        ) { placement ->
            val (mit, ohne) = TestBogen.mixed().load().use { findMarken(it) }

            val result = druckseitenOf(TestBogen.mixed(), placement)

            result.pages shouldBe listOf(Druckseite(1, erkannt(1)), Druckseite(2, Anschrift.Ohne))
            result.shouldShowIn(0, mit, placement, Zone.LESEZONE)
            result.shouldShowIn(1, ohne, placement, Zone.FRANKIERZONE)
        }
    }

    context("ohne Anschrift ist eine Marke, die in die Frankierzone passt, bis genau 74 × 40 mm") {
        withData(
            nameFn = { (size, ohne) -> "${size.first} × ${size.second} mm: ${if (ohne) "ohne" else "mit"} Anschrift" },
            (40.0 to 35.0) to true,
            (74.0 to 40.0) to true,
            (74.1 to 40.0) to false,
            (74.0 to 40.1) to false,
        ) { (size, ohne) ->
            val anschrift = druckseitenOf(TestBogen.ohneAnschrift(size.first, size.second)).pages.single().anschrift
            (anschrift == Anschrift.Ohne) shouldBe ohne
        }
    }

    context("zone setzt jede Marke in diese Zone, die Anschrift bleibt") {
        withData(Zone.entries) { zone ->
            val placement = KuvertPlacement(dl, Einzug.RIGHT)
            val marken = TestBogen.mixed().load().use { findMarken(it) }

            val result = druckseitenOf(TestBogen.mixed(), placement, zone = zone)

            result.pages.map { it.anschrift } shouldBe listOf(erkannt(1), Anschrift.Ohne)
            marken.forEachIndexed { page, marke -> result.shouldShowIn(page, marke, placement, zone) }
        }
    }

    test("ohne erkennbaren Empfänger entsteht die Druckseite trotzdem") {
        druckseitenOf(TestBogen.withoutEmpfaenger()).pages shouldBe
            listOf(Druckseite(1, Anschrift.NichtErkannt), Druckseite(2, Anschrift.NichtErkannt))
    }

    context("ein Bogen, aus dem keine Druckseiten werden, ist ein Fehler mit Meldung für den Benutzer") {
        test("eine Datei, die kein PDF ist") {
            shouldThrow<DruckseitenException> {
                druckseiten("kein PDF".toByteArray(), KuvertPlacement(dl, Einzug.RIGHT))
            }.message shouldContain "Der Bogen ist kein lesbares PDF"
        }

        test("ein Bogen ohne Schnittmarken") {
            shouldThrow<DruckseitenException> { druckseitenOf(TestBogen(emptyList())) }.message shouldBe
                "Der Bogen trägt keine Schnittmarken und damit keine Marke."
        }

        test("eine Nummer hinter der letzten Marke nennt die Anzahl") {
            shouldThrow<DruckseitenException> { druckseitenOf(TestBogen.sideBySide(), number = 3) }.message shouldBe
                "Marke 3 gibt es nicht; der Bogen trägt 2."
        }

        test("eine gedrehte Seite") {
            shouldThrow<DruckseitenException> { druckseitenOf(TestBogen.rotated()) }.message shouldBe
                "Seite 1 des Bogens ist gedreht; das kann Kuvertdruck nicht."
        }

        test("eine Marke, die nicht aufs Kuvert passt") {
            val klein = KuvertPlacement(Kuvertformat("Klein", 100.0, 60.0, Markenlage(20.0, 5.0)), Einzug.TOP)

            shouldThrow<DruckseitenException> { druckseitenOf(TestBogen.registered(), klein) }.message shouldContain
                "passt in der Lesezone mit der Markenlage 20 mm von rechts, 5 mm von oben nicht auf das Klein"
        }
    }
})
