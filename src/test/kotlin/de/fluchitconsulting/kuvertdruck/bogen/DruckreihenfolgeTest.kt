package de.fluchitconsulting.kuvertdruck.bogen

import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import org.apache.pdfbox.Loader
import org.apache.pdfbox.multipdf.PDFMergerUtility
import org.apache.pdfbox.pdmodel.PDDocument
import java.io.ByteArrayOutputStream

/** Erkannte Marken stimmen mit denen des Test-Bogens überein, in derselben Reihenfolge. */
private fun TestBogen.shouldBeFoundAs(found: List<Marke>) {
    found shouldHaveSize marken.size
    marken.forEachIndexed { index, expected ->
        val marke = found[index]
        marke.left shouldBe (expected.left plusOrMinus 0.01)
        marke.top shouldBe (expected.top plusOrMinus 0.01)
        marke.right shouldBe (expected.right plusOrMinus 0.01)
        marke.bottom shouldBe (expected.bottom plusOrMinus 0.01)
    }
}

private data class Case(val name: String, val bogen: TestBogen)

class DruckreihenfolgeTest : FunSpec({

    context("jede Marke wird erkannt, in der Druckreihenfolge der Post") {
        withData(
            nameFn = { it.name },
            Case("eine Marke", TestBogen.registered()),
            Case("nebeneinander", TestBogen.sideBySide()),
            Case("einspaltig", TestBogen.inGrid(GridSlot(0, 0), GridSlot(1, 0), GridSlot(2, 0))),
            Case("zwei mal zwei", TestBogen.inGrid(GridSlot(0, 0), GridSlot(0, 1), GridSlot(1, 0), GridSlot(1, 1))),
            Case("ganzer Bogen", TestBogen.inGrid(*(0 until 5).flatMap { r -> (0 until 2).map { GridSlot(r, it) } }.toTypedArray())),
            Case("versetzt", TestBogen.staggered()),
            Case("Druckbeginn mittendrin", TestBogen.inGrid(GridSlot(1, 1), GridSlot(2, 0), GridSlot(2, 1), GridSlot(3, 0))),
            Case("Oberkanten um eine Rundungsgrenze", TestBogen.topsAcrossRoundingBoundary()),
            Case("mit schmaler Lücke", TestBogen.narrowGap()),
            Case("mit breiter Lücke", TestBogen.wideGap()),
        ) { case ->
            case.bogen.load().use { case.bogen.shouldBeFoundAs(findMarken(it)) }
        }
    }

    test("die Marken der ersten Seite kommen vor denen der zweiten") {
        // Auf der ersten Seite liegt die Marke tiefer als die der zweiten: Eine Sortierung über Seiten hinweg fiele auf.
        val bytes = ByteArrayOutputStream()
        PDDocument().use { merged ->
            TestBogen.inGrid(GridSlot(4, 0)).load().use { PDFMergerUtility().appendDocument(merged, it) }
            TestBogen.inGrid(GridSlot(0, 0), GridSlot(0, 1)).load().use { PDFMergerUtility().appendDocument(merged, it) }
            merged.save(bytes)
        }

        Loader.loadPDF(bytes.toByteArray()).use { pdf -> findMarken(pdf).map { it.pageIndex } shouldBe listOf(0, 1, 1) }
    }
})
