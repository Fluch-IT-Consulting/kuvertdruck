package de.fluchitconsulting.kuvertdruck.kuvert

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.double
import io.kotest.property.arbitrary.filter
import io.kotest.property.checkAll

private val dl = Kuvertformat.BUILT_IN.first { it.name == "DL" }

private fun shift() = Arb.double(-4.0, 4.0).filter { it.isFinite() }

class EinmessenTest : FunSpec({

    test("ein um dx, dy verschobener Druck wird um genau dx, dy zurückgeschoben") {
        checkAll(shift(), shift(), shift(), shift()) { oldX, oldY, dx, dy ->
            // Rechts und unten verschoben misst man links und oben mehr, rechts und unten weniger als 10 mm.
            val measured = FrameDistances(10 + dx, 10 - dx, 10 + dy, 10 - dy)

            val corrected = Versatz(oldX, oldY).corrected(measured)

            // Gespeichert wird auf 0,01 mm gerundet.
            corrected.xMm shouldBe (oldX - dx plusOrMinus 0.005 + 1e-9)
            corrected.yMm shouldBe (oldY - dy plusOrMinus 0.005 + 1e-9)
        }
    }

    test("die Formel aus dem Issue: versatz-x += (rechts − links) / 2, versatz-y += (unten − oben) / 2") {
        Versatz(1.0, -1.0).corrected(FrameDistances(9.0, 11.0, 12.0, 8.5)) shouldBe Versatz(2.0, -2.75)
    }

    test("misst das Kuvert anders als sein Format, warnt es mit dem vermuteten Maß") {
        val lower = sizeWarnings(dl, FrameDistances(10.0, 10.0, 9.0, 9.0))
        val wider = sizeWarnings(dl, FrameDistances(12.0, 10.0, 10.0, 10.0))

        lower shouldBe listOf(SizeWarning(Dimension.HEIGHT, 110.0, 108.0))
        lower.single().message shouldBe "Das Kuvert ist vermutlich 108 statt 110 mm hoch."
        wider shouldBe listOf(SizeWarning(Dimension.WIDTH, 220.0, 222.0))
        wider.single().message shouldBe "Das Kuvert ist vermutlich 222 statt 220 mm breit."
    }

    test("bis 1 mm Abweichung keine Warnung") {
        sizeWarnings(dl, FrameDistances(10.5, 10.5, 9.5, 9.5)).shouldBeEmpty()
    }
})
