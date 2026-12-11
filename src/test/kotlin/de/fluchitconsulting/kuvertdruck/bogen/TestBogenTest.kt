package de.fluchitconsulting.kuvertdruck.bogen

import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.apache.pdfbox.Loader
import org.apache.pdfbox.contentstream.operator.Operator
import org.apache.pdfbox.cos.COSNumber
import org.apache.pdfbox.pdfparser.PDFStreamParser
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.PDFTextStripperByArea
import org.apache.pdfbox.text.TextPosition
import java.awt.geom.Rectangle2D
import java.io.ByteArrayOutputStream
import kotlin.math.floor

/** Der Text innerhalb der Marke; der Textleser zählt y von oben. */
private fun PDDocument.textIn(marke: TestMarke): String {
    val pageHeight = getPage(0).mediaBox.height.toDouble()
    val stripper = PDFTextStripperByArea()
    stripper.addRegion("marke", Rectangle2D.Double(marke.left, pageHeight - marke.top, marke.right - marke.left, marke.top - marke.bottom))
    stripper.extractRegions(getPage(0))
    return stripper.getTextForRegion("marke")
}

/** Die Zeichen ab 20 pt: Auf einer Marke ist das nur das große „R“ des Einschreibens. */
private fun PDDocument.largeGlyphs(): String {
    val glyphs = StringBuilder()
    val stripper =
        object : PDFTextStripper() {
            override fun processTextPosition(text: TextPosition) {
                if (text.fontSizeInPt >= 20) glyphs.append(text.unicode)
            }
        }
    stripper.getText(this)
    return glyphs.toString()
}

/** Gespeichert und wieder geladen, wie ein Bogen von der Platte. */
private fun TestBogen.roundTrip(): PDDocument {
    val bytes = ByteArrayOutputStream()
    toPdf().use { it.save(bytes) }
    return Loader.loadPDF(bytes.toByteArray())
}

class TestBogenTest : FunSpec({

    context("benachbarte Marken teilen sich ihre Schnittmarken") {
        withData(
            nameFn = { (name, _, _) -> name },
            Triple("eine Marke", TestBogen.registered(), 4),
            Triple("nebeneinander", TestBogen.sideBySide(), 6),
            Triple("versetzt", TestBogen.staggered(), 7),
            Triple("zwei mal zwei", TestBogen.inGrid(GridSlot(0, 0), GridSlot(0, 1), GridSlot(1, 0), GridSlot(1, 1)), 9),
            Triple("mit schmaler Lücke", TestBogen.narrowGap(), 8),
        ) { (_, bogen, count) ->
            bogen.schnittmarken.size shouldBe count
        }
    }

    test("jede Marke zeichnet ihre vier Kreuze selbst, auch wo sie an eine andere stößt") {
        TestBogen.sideBySide().roundTrip().use { pdf ->
            val strokes = PDFStreamParser(pdf.getPage(0)).parse().filterIsInstance<Operator>().count { it.name == "S" }
            strokes shouldBe 2 * 2 * 4
        }
    }

    test("eine Marke im Raster misst 90 × 47 mm") {
        val marke = TestBogen.sideBySide().marken[1]
        (marke.right - marke.left) / PT_PER_MM shouldBe (90.0 plusOrMinus 1e-9)
        (marke.top - marke.bottom) / PT_PER_MM shouldBe (47.0 plusOrMinus 1e-9)
    }

    test("jede Marke trägt ihren eigenen Empfänger und nicht den der Nachbarin") {
        val bogen = TestBogen.sideBySide()
        bogen.roundTrip().use { pdf ->
            val (left, right) = bogen.marken.map { pdf.textIn(it) }
            testEmpfaenger(1).forEach { left shouldContain it }
            testEmpfaenger(2).forEach { right shouldContain it }
            left shouldNotContain testEmpfaenger(2).first()
        }
    }

    test("nur das Einschreiben trägt das große R") {
        TestBogen.registered().roundTrip().use { it.largeGlyphs() shouldBe "R" }
        TestBogen.sideBySide().roundTrip().use { it.largeGlyphs() shouldBe "" }
    }

    test("die Oberkanten an der Rundungsgrenze überstehen das Speichern") {
        val bogen = TestBogen.topsAcrossRoundingBoundary()
        bogen.marken
            .map { floor(it.top + 0.5) }
            .distinct()
            .size shouldBe 2

        bogen.roundTrip().use { pdf ->
            val numbers = PDFStreamParser(pdf.getPage(0)).parse().filterIsInstance<COSNumber>().map { it.floatValue() }
            bogen.marken.forEach { marke -> numbers.any { it == marke.top.toFloat() } shouldBe true }
        }
    }

    test("die schmale Lücke ist schmaler als zwei Arme einer Schnittmarke") {
        val (first, second) = TestBogen.narrowGap().marken
        (second.left - first.right) shouldBe (2.0 * PT_PER_MM plusOrMinus 1e-9)
        (second.left - first.right < 2 * PostGeometry.CROSS_HALF_ARM) shouldBe true
    }
})
