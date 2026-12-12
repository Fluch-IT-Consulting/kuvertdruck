package de.fluchitconsulting.kuvertdruck.bogen

import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe

/** So hoch ist eine Marke der Post, in PDF-Punkten. */
private const val HEIGHT = 47 * PT_PER_MM

private fun rows(vararg baselines: Pair<Double, String>) = baselines.map { TextRow(it.first, it.second) }

class EmpfaengerTest : FunSpec({

    test("der Empfänger steht unter der größten Lücke") {
        empfaengerOf(rows(10.0 to "Absender", 20.0 to "Code", 80.0 to "Name", 90.0 to "Straße"), HEIGHT) shouldBe listOf("Name", "Straße")
    }

    test("weniger als zwei Zeilen: kein Empfänger") {
        empfaengerOf(emptyList(), HEIGHT).shouldBeEmpty()
        empfaengerOf(rows(80.0 to "Name"), HEIGHT).shouldBeEmpty()
    }

    test("endet die größte Lücke über der Mitte, ist darunter keine Anschrift") {
        empfaengerOf(rows(10.0 to "Absender", 40.0 to "Code", 48.0 to "Datum"), HEIGHT).shouldBeEmpty()
    }

    test("eine Marke, deren Empfänger sich nicht lesen lässt, hat keinen, auch als Einschreiben mit großem R") {
        TestBogen.withoutEmpfaenger().load().use { document ->
            findMarken(document).map { empfaenger(document, it) } shouldBe listOf(emptyList(), emptyList())
        }
    }

    test("auf der zweiten Seite liest jede Marke nur ihre eigene Seite") {
        loadPages(TestBogen.inGrid(GridSlot(0, 0)), TestBogen.sideBySide()).use { document ->
            findMarken(document).map { empfaenger(document, it) } shouldBe
                listOf(testEmpfaenger(1)) + TestBogen.sideBySide().marken.map { it.empfaenger }
        }
    }

    test("Wörter einer Grundlinie werden eine Zeile, von links nach rechts") {
        toRows(listOf(Word(50.0, 30.0, "Musterstadt"), Word(10.0, 30.4, "12345"), Word(10.0, 20.0, "Straße"))) shouldBe
            rows(20.0 to "Straße", 30.0 to "12345 Musterstadt")
    }

    context("jede Marke liefert ihren eigenen Empfänger, und Text außerhalb der Marken bleibt draußen") {
        withData(
            nameFn = { it.first },
            "eine Marke" to TestBogen.inGrid(GridSlot(0, 0)),
            "Einschreiben mit großem R" to TestBogen.registered(),
            "nebeneinander, rechts mit Zusatz" to TestBogen.sideBySide(),
            "versetzt" to TestBogen.staggered(),
            "zwei mal zwei" to TestBogen.inGrid(GridSlot(0, 0), GridSlot(0, 1), GridSlot(1, 0), GridSlot(1, 1)),
            "Seitenbox außerhalb von 0,0" to TestBogen.onShiftedPage(),
        ) { case ->
            val bogen = case.second
            bogen.load().use { document ->
                findMarken(document).map { empfaenger(document, it) } shouldBe bogen.marken.map { it.empfaenger }
            }
        }
    }
})
