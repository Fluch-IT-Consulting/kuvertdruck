package de.fluchitconsulting.kuvertdruck.druckseite

import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.FRAME_INSET_MM
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.Kuvertformat
import de.fluchitconsulting.kuvertdruck.kuvert.MARKE_HEIGHT_MM
import de.fluchitconsulting.kuvertdruck.kuvert.MARKE_WIDTH_MM
import de.fluchitconsulting.kuvertdruck.kuvert.Versatz
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.apache.pdfbox.Loader
import org.apache.pdfbox.rendering.PDFRenderer
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.TextPosition
import java.awt.geom.Point2D
import java.awt.image.BufferedImage
import kotlin.math.abs

private const val DPI = 150f
private const val PX_PER_PT = DPI / 72.0

private val dl = Kuvertformat.BUILT_IN.first { it.name == "DL" }
private val c5 = Kuvertformat.BUILT_IN.first { it.name == "C5" }
private val c6 = Kuvertformat.BUILT_IN.first { it.name == "C6" }

private fun KuvertPlacement.render(outline: Boolean): BufferedImage =
    Loader.loadPDF(testseite(this, outline)).use { PDFRenderer(it).renderImageWithDPI(0, DPI) }

/** Der Pixel, auf dem der Punkt (u, v) des Kuverts landet. */
private fun KuvertPlacement.pixel(image: BufferedImage, uv: Pair<Double, Double>): Pair<Int, Int> {
    val p = toPage().transform(Point2D.Double(uv.first, uv.second), null)
    return (p.x * PX_PER_PT).toInt() to (image.height - p.y * PX_PER_PT).toInt()
}

private fun BufferedImage.inked(x: Int, y: Int) = x in 0 until width && y in 0 until height && (getRGB(x, y) and 0xff) < 200

/** Ob irgendein Pixel im Umkreis von [radius] bedruckt ist; die Linie ist dünner als ein Pixel. */
private fun BufferedImage.inkNear(xy: Pair<Int, Int>, radius: Int = 2) =
    (-radius..radius).any { dx -> (-radius..radius).any { dy -> inked(xy.first + dx, xy.second + dy) } }

/** Der Punkt des Kuverts, auf den der Pixel fällt. */
private fun KuvertPlacement.kuvertPoint(image: BufferedImage, xy: Pair<Int, Int>): Point2D =
    toPage().inverseTransform(Point2D.Double(xy.first / PX_PER_PT, (image.height - xy.second) / PX_PER_PT), null)

/**
 * Ein Rand des Kuverts, gesehen von der Mitte seiner Kante: [inward] zeigt zum Rahmen, [along] die Kante entlang.
 * Ein Maßstab steht dort, wo die Mitte der Kante ist.
 */
private data class Edge(val leadsWith: Einzug, val middle: Point2D, val inward: Point2D, val along: Point2D) {
    val name: String get() = leadsWith.cliName
}

private fun KuvertPlacement.edges(): List<Edge> {
    val w = format.widthMm
    val h = format.heightMm
    return listOf(
        Edge(Einzug.TOP, Point2D.Double(w / 2, 0.0), Point2D.Double(0.0, 1.0), Point2D.Double(1.0, 0.0)),
        Edge(Einzug.BOTTOM, Point2D.Double(w / 2, h), Point2D.Double(0.0, -1.0), Point2D.Double(1.0, 0.0)),
        Edge(Einzug.LEFT, Point2D.Double(0.0, h / 2), Point2D.Double(1.0, 0.0), Point2D.Double(0.0, 1.0)),
        Edge(Einzug.RIGHT, Point2D.Double(w, h / 2), Point2D.Double(-1.0, 0.0), Point2D.Double(0.0, 1.0)),
    )
}

/** Der Punkt [distanceMm] vom Rahmen zur Kante hin und [alongMm] neben der Mitte des Maßstabs. */
private fun Edge.at(distanceMm: Double, alongMm: Double = 0.0): Pair<Double, Double> {
    val depth = FRAME_INSET_MM - distanceMm
    return (middle.x + inward.x * depth + along.x * alongMm) to (middle.y + inward.y * depth + along.y * alongMm)
}

/** Wie weit der Punkt vom Rahmen zur Kante hin liegt und wie weit neben der Mitte des Maßstabs. */
private fun Edge.measure(point: Point2D): Pair<Double, Double> {
    val du = point.x - middle.x
    val dv = point.y - middle.y
    return FRAME_INSET_MM - (du * inward.x + dv * inward.y) to du * along.x + dv * along.y
}

/** Halbe Länge eines langen Strichs; neben dem Kuvert darf nur der Maßstab liegen, und nur so weit. */
private const val SCALE_HALF_WIDTH_MM = 1.5

/** Toleranz für Antialiasing und Rundung, in mm. */
private const val SLACK_MM = 0.3

/** Die bedruckten Pixel außerhalb des Kuverts, die nicht zu einem Maßstab gehören. */
private fun KuvertPlacement.inkOffKuvertBesideScales(image: BufferedImage): Int {
    val w = format.widthMm
    val h = format.heightMm
    val edges = edges()
    return (0 until image.width).sumOf { x ->
        (0 until image.height).count { y ->
            image.inked(x, y) &&
                kuvertPoint(image, x to y).let { p ->
                    val off = p.x !in -SLACK_MM..w + SLACK_MM || p.y !in -SLACK_MM..h + SLACK_MM
                    off &&
                        edges.none { edge ->
                            val (distance, along) = edge.measure(p)
                            distance <= SCALE_TO_MM + SLACK_MM && abs(along) <= SCALE_HALF_WIDTH_MM + SLACK_MM
                        }
                }
        }
    }
}

/** Bedruckte Stellen entlang der vier Kanten des Kuverts, die Ecken und die Maßstäbe in der Mitte ausgenommen. */
private fun KuvertPlacement.inkAlongEdges(image: BufferedImage): Int {
    val w = format.widthMm
    val h = format.heightMm
    val steps = (5..95).map { it / 100.0 }.filter { abs(it - 0.5) > 0.05 }
    val edges = steps.flatMap { t -> listOf(w * t to 0.0, w * t to h, 0.0 to h * t, w to h * t) }
    return edges.count { uv -> image.inkNear(pixel(image, uv), 1) }
}

/** Ob im Rechteck zwischen den Abständen [distances] und den Stellen [along] neben dem Maßstab etwas bedruckt ist. */
private fun KuvertPlacement.inkIn(
    image: BufferedImage,
    edge: Edge,
    distances: ClosedFloatingPointRange<Double>,
    along: ClosedFloatingPointRange<Double>,
): Boolean {
    fun steps(range: ClosedFloatingPointRange<Double>) =
        generateSequence(range.start) { it + 0.1 }.takeWhile { it <= range.endInclusive }.toList()
    return steps(distances).any { d ->
        steps(along).any { a ->
            val uv = edge.at(d, a)
            pixel(image, uv).let { (x, y) -> image.inked(x, y) }
        }
    }
}

class TestseiteTest : FunSpec({

    context("der Rahmen liegt 10 mm innerhalb der Kuvertkanten, und außerhalb des Kuverts ist nur der Maßstab") {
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
                image.inkNear(placement.pixel(image, uv)) shouldBe true
            }
            // 3 mm außerhalb des Rahmens, zur Kante hin, ist nichts.
            listOf(w / 2 to i - 3, i - 3 to h / 2).forEach { uv ->
                image.inkNear(placement.pixel(image, uv)) shouldBe false
            }
            placement.inkOffKuvertBesideScales(image) shouldBe 0
            // Auch auf den Kanten nichts: Dort läge ein Umriss, den es ohne --umriss nicht gibt.
            placement.inkAlongEdges(image) shouldBe 0
            // Die Ecken des Platzes der Marke an ihrer Markenlage.
            val marke = placement.markeOnKuvert(MARKE_WIDTH_MM, MARKE_HEIGHT_MM)
            listOf(marke.minX to marke.minY, marke.maxX to marke.maxY).forEach { uv ->
                image.inkNear(placement.pixel(image, uv)) shouldBe true
            }
        }
    }

    context("an jedem Rand außer dem vorausgehenden ein Maßstab von 7 bis 11 mm ab dem Rahmen, Zahlen bis 10") {
        withData(
            nameFn = { "${it.format.name}, ${it.einzug.description}, Versatz ${it.versatz}" },
            // Mit oberer oder unterer Kante voraus passt DL nicht ins Fach, also C6.
            KuvertPlacement(dl, Einzug.LEFT),
            KuvertPlacement(dl, Einzug.RIGHT),
            KuvertPlacement(c6, Einzug.TOP),
            KuvertPlacement(c6, Einzug.BOTTOM),
            KuvertPlacement(c5, Einzug.LEFT, Versatz(1.5, -2.0)),
        ) { placement ->
            val image = placement.render(outline = false)
            val (leading, others) = placement.edges().partition { it.leadsWith == placement.einzug }
            // Die vorausgehende Kante ist die Oberkante der Seite; dort druckt der Drucker nicht.
            (14..20).map { it / 2.0 }.forEach { d ->
                val uv = leading.single().at(d)
                withClue("vorausgehende Kante $d mm") { image.inkNear(placement.pixel(image, uv), 1) shouldBe false }
            }
            others.forEach { edge ->
                fun ink(
                    distance: Double,
                    along: Double = 0.0,
                ) = image.inkNear(placement.pixel(image, edge.at(distance, along)), 1)

                // Ein Strich alle 0,5 mm, nicht davor und nicht dahinter.
                (14..22).map { it / 2.0 }.forEach { d -> withClue("${edge.name} $d mm") { ink(d) shouldBe true } }
                withClue("${edge.name} vor 7 mm") { ink(SCALE_FROM_MM - 0.5) shouldBe false }
                withClue("${edge.name} nach 11 mm") { ink(SCALE_TO_MM + 0.5) shouldBe false }
                // Lang an jedem ganzen Millimeter, kurz dazwischen.
                withClue("${edge.name} langer Strich") { ink(8.0, 1.3) shouldBe true }
                withClue("${edge.name} kurzer Strich") { ink(8.5, 1.3) shouldBe false }
                // Die Zahlen abwechselnd neben dem Maßstab, zum Rahmen hin an ihren Strich gesetzt; über 10 keine.
                (7..10).forEach { mm ->
                    val side = if (mm % 2 == 0) 1.0 else -1.0
                    withClue("${edge.name} Zahl $mm") {
                        placement.inkIn(
                            image,
                            edge,
                            mm - 1.0..mm - 0.2,
                            if (side > 0) 2.0..3.5 else -3.5..-2.0,
                        ) shouldBe
                            true
                    }
                }
                withClue("${edge.name} keine Zahl 11") {
                    placement.inkIn(image, edge, 10.2..11.0, -3.5..-2.0) shouldBe false
                }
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
        text shouldContain "letzten ganz sichtbaren Strich"
    }
})
