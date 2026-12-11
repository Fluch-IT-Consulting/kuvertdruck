package de.fluchitconsulting.kuvertdruck.bogen

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.doubles.shouldBeLessThan
import io.kotest.matchers.shouldBe
import org.apache.pdfbox.Loader
import org.apache.pdfbox.multipdf.PDFMergerUtility
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.common.PDRectangle
import java.io.ByteArrayOutputStream

/** Gespeichert und wieder geladen, wie ein Bogen von der Platte. */
fun TestBogen.load(): PDDocument {
    val bytes = ByteArrayOutputStream()
    toPdf().use { it.save(bytes) }
    return Loader.loadPDF(bytes.toByteArray())
}

/** Mehrere Test-Bögen als Seiten eines PDF, gespeichert und wieder geladen. */
fun loadPages(vararg pages: TestBogen): PDDocument {
    val bytes = ByteArrayOutputStream()
    PDDocument().use { merged ->
        pages.forEach { page -> page.load().use { PDFMergerUtility().appendDocument(merged, it) } }
        merged.save(bytes)
    }
    return Loader.loadPDF(bytes.toByteArray())
}

class BogenTest : FunSpec({

    test("eine Marke spannen ihre vier Schnittmarken auf") {
        val bogen = TestBogen.registered()
        val expected = bogen.marken.single()

        val marke = bogen.load().use { findMarken(it) }.single()

        marke.pageIndex shouldBe 0
        marke.left shouldBe (expected.left plusOrMinus 0.01)
        marke.top shouldBe (expected.top plusOrMinus 0.01)
        marke.right shouldBe (expected.right plusOrMinus 0.01)
        marke.bottom shouldBe (expected.bottom plusOrMinus 0.01)
        marke.widthMm shouldBe (90.0 plusOrMinus 0.01)
        marke.heightMm shouldBe (47.0 plusOrMinus 0.01)
    }

    test("der Beschnitt lässt die Arme der Schnittmarken draußen") {
        val marke =
            TestBogen
                .registered()
                .load()
                .use { findMarken(it) }
                .single()

        marke.inset shouldBeGreaterThan PostGeometry.CROSS_HALF_ARM.toDouble() + PostGeometry.CROSS_LINE_WIDTH / 2
        // Das „E“ von EINSCHREIBEN steht am weitesten links, die Absenderzeile am weitesten oben.
        marke.inset shouldBeLessThan PostGeometry.Lines.product.left
        marke.inset shouldBeLessThan PostGeometry.Lines.sender.top - PostGeometry.Lines.sender.size
    }

    test("eine Seitenbox außerhalb von 0,0 verschiebt die Marke mit") {
        val bogen = TestBogen.onShiftedPage()

        val marke = bogen.load().use { findMarken(it) }.single()

        marke.left shouldBe (bogen.marken.single().left plusOrMinus 0.01)
        marke.top shouldBe (bogen.marken.single().top plusOrMinus 0.01)
    }

    test("ein PDF ohne Schnittmarken trägt keine Marke") {
        PDDocument().use { document ->
            document.addPage(PDPage(PDRectangle.A4))
            findMarken(document).shouldBeEmpty()
        }
    }

    test("der Clip-Rahmen um jeden Arm ist keine Linie einer Schnittmarke") {
        // Die Rahmen sind 14 pt lange Linien wie die Arme; würden sie mitgezählt, entstünden Kreuze an ihren Ecken.
        TestBogen.registered().load().use { document ->
            schnittmarken(document.getPage(0)) shouldHaveSize 4
        }
    }
})
