package de.fluchitconsulting.kuvertdruck.kuvert

import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.property.Arb
import io.kotest.property.arbitrary.bind
import io.kotest.property.arbitrary.choice
import io.kotest.property.arbitrary.double
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.filter
import io.kotest.property.checkAll
import java.awt.geom.AffineTransform
import java.awt.geom.Point2D

private const val EPSILON = 1e-6

/** Arb.double liefert als Randfall auch NaN und Unendlich. */
private fun finite(min: Double, max: Double) = Arb.double(min, max).filter { it.isFinite() }

/** Eingebaute Formate und erfundene, die erfundenen mit der Regel der Recherche für die Markenlage. */
private val formats: Arb<Kuvertformat> =
    Arb.choice(
        Arb.element(Kuvertformat.BUILT_IN),
        Arb.bind(finite(125.0, 260.0), finite(107.0, 200.0)) { width, height ->
            Kuvertformat("Eigen", width, height, Markenlage(20.0, height - 67.0))
        },
    )

private val millimetres = finite(-5.0, 5.0)

private val placements: Arb<KuvertPlacement> =
    Arb
        .bind(formats, Arb.enum<Einzug>()) { format, einzug -> KuvertPlacement(format, einzug) }
        .filter { it.trayProblem() == null }

private fun AffineTransform.at(u: Double, v: Double): Point2D = transform(Point2D.Double(u, v), null)

private val MIT_ANSCHRIFT = MarkeSize(90.0, 47.0)

private fun KuvertPlacement.placed(size: MarkeSize, zone: Zone? = null): MarkePlacement.Placed =
    place(size, zone).shouldBeInstanceOf<MarkePlacement.Placed>()

private fun KuvertPlacement.problems(size: MarkeSize, zone: Zone? = null): List<PlacementProblem> =
    place(size, zone).shouldBeInstanceOf<MarkePlacement.Rejected>().problems

/** Die Mitte der Kante, die zuerst in den Drucker geht, in Kuvertkoordinaten. */
private fun KuvertPlacement.leadingEdgeCentre(): Pair<Double, Double> {
    val w = format.widthMm
    val h = format.heightMm
    return when (einzug) {
        Einzug.LEFT -> 0.0 to h / 2
        Einzug.RIGHT -> w to h / 2
        Einzug.TOP -> w / 2 to 0.0
        Einzug.BOTTOM -> w / 2 to h
    }
}

class KuvertPlacementTest : FunSpec({

    test("die Marke liegt in beiden Zonen ganz auf dem Kuvert und das Kuvert ganz auf der Seite") {
        checkAll(placements) { placement ->
            Zone.entries.forEach { zone -> placement.place(MIT_ANSCHRIFT, zone).shouldBeInstanceOf<MarkePlacement.Placed>() }
        }
    }

    test("Maßstab 1:1 und ohne Spiegelung") {
        checkAll(placements) { placement ->
            val t = placement.toPage()
            // Ein Millimeter auf dem Kuvert ist ein Millimeter auf der Seite, in beiden Richtungen.
            t.at(0.0, 0.0).distance(t.at(1.0, 0.0)) shouldBe (PT_PER_MM plusOrMinus EPSILON)
            t.at(0.0, 0.0).distance(t.at(0.0, 1.0)) shouldBe (PT_PER_MM plusOrMinus EPSILON)
            // Das Kuvert zählt v nach unten, die Seite y nach oben: Ungespiegelt ist die Determinante negativ.
            t.determinant shouldBe (-PT_PER_MM * PT_PER_MM plusOrMinus EPSILON)
        }
    }

    test("die Mittellinie des Kuverts liegt auf 105 mm") {
        checkAll(placements) { placement ->
            val centre = placement.toPage().at(placement.format.widthMm / 2, placement.format.heightMm / 2)
            centre.x shouldBe (A4_WIDTH_MM / 2 * PT_PER_MM plusOrMinus EPSILON)
        }
    }

    test("die vorausgehende Kante liegt oben auf der Seite, die gegenüberliegende eine Kuvertlänge darunter") {
        checkAll(placements) { placement ->
            val leading = placement.leadingEdgeCentre()
            val u = leading.first
            val v = leading.second
            val t = placement.toPage()
            val pageTop = A4_HEIGHT_MM * PT_PER_MM
            val length = if (placement.einzug.shortEdgeLeads) placement.format.widthMm else placement.format.heightMm
            t.at(u, v).y shouldBe (pageTop plusOrMinus EPSILON)
            // Gespiegelt an der Kuvertmitte liegt die Mitte der Kante, die zuletzt in den Drucker geht.
            t.at(placement.format.widthMm - u, placement.format.heightMm - v).y shouldBe
                (pageTop - length * PT_PER_MM plusOrMinus EPSILON)
        }
    }

    test("der Versatz verschiebt in Leserichtung, gleich welcher Einzug") {
        checkAll(placements, millimetres, millimetres) { placement, x, y ->
            val shifted = placement.copy(versatz = Versatz(x, y)).toPage().at(30.0, 40.0)
            val expected = placement.toPage().at(30.0 + x, 40.0 + y)
            shifted.x shouldBe (expected.x plusOrMinus EPSILON)
            shifted.y shouldBe (expected.y plusOrMinus EPSILON)
        }
    }

    test("die Markenlage misst vom rechten und vom oberen Rand") {
        val dl = Kuvertformat.BUILT_IN.first { it.name == "DL" }

        val marke = KuvertPlacement(dl, Einzug.RIGHT).placed(MIT_ANSCHRIFT, Zone.LESEZONE).onKuvert

        (dl.widthMm - marke.maxX) shouldBe (20.0 plusOrMinus EPSILON)
        marke.minY shouldBe (43.0 plusOrMinus EPSILON)
    }

    test("in der Frankierzone sitzt die Marke auf jedem Kuvertformat 10 mm von rechts und 5 mm von oben") {
        checkAll(placements, finite(20.0, 90.0), finite(20.0, 47.0)) { placement, width, height ->
            val marke = placement.placed(MarkeSize(width, height), Zone.FRANKIERZONE).onKuvert

            (placement.format.widthMm - marke.maxX) shouldBe (10.0 plusOrMinus EPSILON)
            marke.minY shouldBe (5.0 plusOrMinus EPSILON)
        }
    }

    context("ohne Zone kommt eine Marke, die bis genau 74 × 40 mm groß ist, in die Frankierzone, jede andere in die Lesezone") {
        val dl = KuvertPlacement(Kuvertformat.BUILT_IN.first { it.name == "DL" }, Einzug.RIGHT)
        withData(
            nameFn = { (size, zone) -> "${size.widthMm} × ${size.heightMm} mm: ${zone.description}" },
            MarkeSize(74.0, 40.0) to Zone.FRANKIERZONE,
            MarkeSize(40.0, 35.0) to Zone.FRANKIERZONE,
            MarkeSize(74.1, 40.0) to Zone.LESEZONE,
            MarkeSize(74.0, 40.1) to Zone.LESEZONE,
            MIT_ANSCHRIFT to Zone.LESEZONE,
        ) { (size, zone) ->
            dl.placed(size).zone shouldBe zone
        }
    }

    test("eine Zone überschreibt die, die die Größe vorgibt") {
        checkAll(placements, Arb.enum<Zone>()) { placement, zone ->
            placement.placed(MarkeSize(40.0, 35.0), zone).zone shouldBe zone
            placement.placed(MIT_ANSCHRIFT, zone).zone shouldBe zone
        }
    }

    test("die Marke landet ungespiegelt und 1:1 an ihrem Platz auf dem Kuvert") {
        checkAll(placements, Arb.enum<Zone>()) { placement, zone ->
            val placed = placement.placed(MIT_ANSCHRIFT, zone)
            val t = placed.toPage()
            val kuvert = placement.toPage()

            // Links oben auf der Marke ist links oben an ihrem Platz, rechts unten ist rechts unten: nichts gespiegelt.
            t.at(0.0, 0.0).distance(kuvert.at(placed.onKuvert.minX, placed.onKuvert.minY)) shouldBe (0.0 plusOrMinus EPSILON)
            t.at(90.0, 47.0).distance(kuvert.at(placed.onKuvert.maxX, placed.onKuvert.maxY)) shouldBe (0.0 plusOrMinus EPSILON)
            t.determinant shouldBe (kuvert.determinant plusOrMinus EPSILON)
        }
    }

    test("ein DL mit der langen Kante voraus passt nicht ins Fach") {
        val dl = Kuvertformat.BUILT_IN.first { it.name == "DL" }

        val problem = KuvertPlacement(dl, Einzug.TOP).trayProblem()

        problem shouldBe PlacementProblem.TooWideForTray(dl, Einzug.TOP, 220.0)
        problem!!.message shouldContain "220 mm breit"
    }

    test("ein Kuvert, das in Einzugsrichtung länger ist als die A4-Seite, passt nicht") {
        val long = Kuvertformat("Lang", 320.0, 110.0, Markenlage(20.0, 43.0))

        val problem = KuvertPlacement(long, Einzug.LEFT).trayProblem()

        problem shouldBe PlacementProblem.LongerThanPage(long, Einzug.LEFT, 320.0)
        problem!!.message shouldContain "länger als die A4-Seite"
    }

    test("eine Marke, die nicht aufs Kuvert passt, ist ein Problem") {
        val small = Kuvertformat("Klein", 100.0, 60.0, Markenlage(20.0, 20.0))

        val problem = KuvertPlacement(small, Einzug.RIGHT).problems(MIT_ANSCHRIFT).single()

        problem shouldBe PlacementProblem.MarkeOffKuvert(small, Zone.LESEZONE, 90.0, 47.0)
        problem.message shouldContain "passt in der Lesezone mit der Markenlage 20 mm von rechts, 20 mm von oben nicht auf"
    }

    test("ein Versatz, der die Marke von der Seite schiebt, ist ein Problem") {
        val c6 = Kuvertformat.BUILT_IN.first { it.name == "C6" }

        val problems = KuvertPlacement(c6, Einzug.TOP, Versatz(xMm = 60.0)).problems(MIT_ANSCHRIFT)

        problems shouldBe listOf(PlacementProblem.MarkeOffPage)
        problems.single().message shouldContain "außerhalb der A4-Seite"
    }
})
