package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.FRAME_INSET_MM
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.Kuvertformat
import de.fluchitconsulting.kuvertdruck.kuvert.MARKE_HEIGHT_MM
import de.fluchitconsulting.kuvertdruck.kuvert.MARKE_WIDTH_MM
import de.fluchitconsulting.kuvertdruck.kuvert.MarkePlacement
import de.fluchitconsulting.kuvertdruck.kuvert.MarkeSize
import de.fluchitconsulting.kuvertdruck.kuvert.Versatz
import de.fluchitconsulting.kuvertdruck.kuvert.Zone
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.apache.pdfbox.Loader
import org.apache.pdfbox.rendering.PDFRenderer
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.TextPosition
import java.awt.geom.Point2D
import java.awt.image.BufferedImage

private const val DPI = 150f
private const val PX_PER_PT = DPI / 72.0

private val dl = Kuvertformat.BUILT_IN.first { it.name == "DL" }
private val c5 = Kuvertformat.BUILT_IN.first { it.name == "C5" }

private fun KuvertPlacement.render(outline: Boolean): BufferedImage =
    Loader.loadPDF(testseite(this, outline)).use { PDFRenderer(it).renderImageWithDPI(0, DPI) }

/** Der Pixel, auf dem der Punkt (u, v) des Kuverts landet. */
private fun KuvertPlacement.pixel(image: BufferedImage, u: Double, v: Double): Pair<Int, Int> {
    val p = toPage().transform(Point2D.Double(u, v), null)
    return (p.x * PX_PER_PT).toInt() to (image.height - p.y * PX_PER_PT).toInt()
}

private fun BufferedImage.inked(x: Int, y: Int) = x in 0 until width && y in 0 until height && (getRGB(x, y) and 0xff) < 200

/** Ob irgendein Pixel im Umkreis von [radius] bedruckt ist; die Linie ist dünner als ein Pixel. */
private fun BufferedImage.inkNear(xy: Pair<Int, Int>, radius: Int = 2) =
    (-radius..radius).any { dx -> (-radius..radius).any { dy -> inked(xy.first + dx, xy.second + dy) } }

/** Die bedruckten Pixel außerhalb des Kuverts. */
private fun KuvertPlacement.inkOffKuvert(image: BufferedImage): Int {
    val corners =
        listOf(pixel(image, 0.0, 0.0), pixel(image, format.widthMm, format.heightMm))
    val xs = corners.map { it.first }.sorted()
    val ys = corners.map { it.second }.sorted()
    return (0 until image.width).sumOf { x ->
        (0 until image.height).count { y -> (x !in xs[0] - 2..xs[1] + 2 || y !in ys[0] - 2..ys[1] + 2) && image.inked(x, y) }
    }
}

/** Bedruckte Stellen entlang der vier Kanten des Kuverts, die Ecken ausgenommen. */
private fun KuvertPlacement.inkAlongEdges(image: BufferedImage): Int {
    val w = format.widthMm
    val h = format.heightMm
    val steps = (5..95).map { it / 100.0 }
    val edges = steps.flatMap { t -> listOf(w * t to 0.0, w * t to h, 0.0 to h * t, w to h * t) }
    return edges.count { uv -> image.inkNear(pixel(image, uv.first, uv.second), 1) }
}

class TestseiteTest : FunSpec({

    context("der Rahmen liegt 10 mm innerhalb der Kuvertkanten, und außerhalb des Kuverts ist nichts") {
        withData(
            nameFn = { "${it.format.name}, ${it.einzug.description}, Versatz ${it.versatz}" },
            KuvertPlacement(dl, Einzug.RIGHT),
            KuvertPlacement(dl, Einzug.LEFT, Versatz(1.5, -2.0)),
            KuvertPlacement(c5, Einzug.RIGHT),
            KuvertPlacement(Kuvertformat.BUILT_IN.first { it.name == "C6" }, Einzug.TOP),
        ) { placement ->
            val image = placement.render(outline = false)
            val w = placement.format.widthMm
            val h = placement.format.heightMm
            val i = FRAME_INSET_MM

            // Mitten der vier Seiten des Rahmens, verschoben um den Versatz wie alles auf der Seite.
            listOf(w / 2 to i, w / 2 to h - i, i to h / 2, w - i to h / 2).forEach { uv ->
                image.inkNear(placement.pixel(image, uv.first, uv.second)) shouldBe true
            }
            // 3 mm außerhalb des Rahmens, zur Kante hin, ist nichts.
            listOf(w / 2 to i - 3, i - 3 to h / 2).forEach { uv ->
                image.inkNear(placement.pixel(image, uv.first, uv.second)) shouldBe false
            }
            placement.inkOffKuvert(image) shouldBe 0
            // Auch auf den Kanten nichts: Dort läge ein Umriss, den es ohne --umriss nicht gibt.
            placement.inkAlongEdges(image) shouldBe 0
            // Die Ecken des Platzes der Marke an ihrer Markenlage.
            val marke =
                placement
                    .place(
                        MarkeSize(MARKE_WIDTH_MM, MARKE_HEIGHT_MM),
                        Zone.LESEZONE,
                    ).shouldBeInstanceOf<MarkePlacement.Placed>()
                    .onKuvert
            listOf(marke.minX to marke.minY, marke.maxX to marke.maxY).forEach { uv ->
                image.inkNear(placement.pixel(image, uv.first, uv.second)) shouldBe true
            }
        }
    }

    context("jeder Text steht in Leserichtung, keiner gespiegelt") {
        withData(nameFn = { it.description }, Einzug.entries.toList()) { einzug ->
            val placement = KuvertPlacement(Kuvertformat.BUILT_IN.first { it.name == "C6" }, einzug)
            val determinants = mutableListOf<Float>()
            val stripper =
                object : PDFTextStripper() {
                    override fun processTextPosition(text: TextPosition) {
                        val m = text.textMatrix
                        determinants += m.scaleX * m.scaleY - m.shearX * m.shearY
                    }
                }
            Loader.loadPDF(testseite(placement, outline = false)).use { stripper.getText(it) }

            determinants.isNotEmpty() shouldBe true
            determinants.all { it > 0 } shouldBe true
        }
    }

    test("mit Umriss liegt Toner auf der Kante des Kuverts") {
        val placement = KuvertPlacement(dl, Einzug.RIGHT)
        val image = placement.render(outline = true)

        // Der Umriss ist gestrichelt: Entlang der Kanten liegt an vielen Stellen Toner.
        placement.inkAlongEdges(image) shouldBeGreaterThan 100
    }

    test("Platz der Marke und Anleitung stehen als Text in Leserichtung darauf") {
        // Ungedreht, damit der Textleser die Wörter am Stück liefert.
        val c6 = Kuvertformat.BUILT_IN.first { it.name == "C6" }
        val text = Loader.loadPDF(testseite(KuvertPlacement(c6, Einzug.TOP), outline = false)).use { PDFTextStripper().getText(it) }

        text shouldContain "MARKE"
        text shouldContain "90 × 47 mm"
        text shouldContain "kuvertdruck einmessen"
    }
})
