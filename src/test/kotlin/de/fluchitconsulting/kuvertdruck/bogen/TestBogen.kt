package de.fluchitconsulting.kuvertdruck.bogen

import de.fluchitconsulting.kuvertdruck.units.PT_PER_MM
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Path

/**
 * Wie die Post einen Bogen aufbaut, in PDF-Punkten (Ursprung unten links). Vermessen am 11.12.2026 an drei
 * Probedrucken der Post im Format A4 mit Empfänger (eine Marke als Einschreiben, zwei nebeneinander, zwei
 * versetzt), die lokal unter privat/musterboegen/ liegen. Übernommen sind nur Maße und Lagen, keine Inhalte.
 */
object PostGeometry {
    /** Mittelpunkt der linken oberen Schnittmarke auf dem ersten Platz des Rasters. */
    const val GRID_LEFT = 33.165
    const val GRID_TOP = 759.530

    val MARKE_WIDTH = 90 * PT_PER_MM
    val MARKE_HEIGHT = 47 * PT_PER_MM

    /** Halbe Länge eines Arms der Schnittmarke; so weit ragt sie in die Marke hinein. */
    const val CROSS_HALF_ARM = 6.873f

    /** Halbe Kantenlänge des Clip-Rahmens, den jeder Arm für sich bekommt. */
    const val CROSS_CLIP = 7.087f
    const val CROSS_LINE_WIDTH = 0.531496f
    val CROSS_DASH = floatArrayOf(1.062992f, 1.062992f)
    const val CROSS_DASH_PHASE = 4f

    /** Grundlinien, gemessen von der linken oberen Ecke der Marke: x nach rechts, y nach unten. */
    object Lines {
        val sender = TextLine(9.355, 15.78, 7f)
        val product = TextLine(8.785, 25.10, 7f, bold = true)
        val code = TextLine(58.105, 34.20, 7f)
        val label = TextLine(45.355, 42.66, 8f, bold = true)
        val date = TextLine(58.105, 42.60, 7f)
        val postage = TextLine(87.585, 42.60, 7f)
        val registered = TextLine(9.215, 57.29, 43f, bold = true)

        /** Der erste von vier Plätzen des Empfängers; der oberste trägt den Zusatz oder ein Leerzeichen. */
        val empfaenger = TextLine(17.855, 76.32, 10f)
        const val EMPFAENGER_SLOTS = 4
        const val EMPFAENGER_SPACING = 10.0
    }

    /** Linke obere Ecke wie bei [Lines], dann Breite und Höhe. */
    data class Box(val left: Double, val top: Double, val width: Double, val height: Double)

    /** Das Logo, bei der Post eine gefüllte Vektorfläche. */
    val LOGO = Box(106.865, 33.926, 62.362, 10.393)

    /** Der Matrixcode, bei der Post ein Bild. Einen Strichcode trägt keiner der Probedrucke. */
    val MATRIX_CODE = Box(176.314, 32.598, 31.209, 31.209)
}

/**
 * Wie die Post eine Marke ohne Anschrift aufbaut, in PDF-Punkten wie [PostGeometry]. Vermessen am 12.12.2026 an einer
 * Musteransicht der Post (Ausdruck 4-spaltig, DIN A4), die lokal unter privat/musterboegen/ liegt; übernommen sind
 * nur Maße und Lagen. Die Schnittmarken zeichnet die Post wie bei der Marke mit Anschrift.
 */
object OhneAnschriftGeometry {
    const val GRID_LEFT = 61.511
    const val GRID_TOP = 824.727

    const val MARKE_WIDTH_MM = 40.0
    const val MARKE_HEIGHT_MM = 35.125

    object Lines {
        val label = TextLine(45.637, 22.817, 8f, bold = true)
        val date = TextLine(58.392, 22.758, 7f)

        /** Reicht mit dem Strich darüber bis 4,8 pt an die rechte Kante. */
        val postage = TextLine(94.950, 22.758, 7f)

        /** Unter der größten Lücke und unterhalb der Mitte: Nach ADR-0004 läsen sie sich wie ein Empfänger. */
        val codes = listOf(TextLine(46.487, 52.427, 7f, mono = true), TextLine(46.487, 59.513, 7f, mono = true))
    }

    /** Das Logo beginnt 2,9 pt unter der Oberkante und endet wie der Preis 4,8 pt vor der rechten. */
    val LOGO = PostGeometry.Box(46.203, 2.921, 62.362, 10.394)
    val POSTAGE_STRIKE = PostGeometry.Box(94.950, 20.414, 13.615, 0.184)
    val MATRIX_CODE = PostGeometry.Box(7.937, 27.105, 31.209, 31.209)
}

data class TextLine(val left: Double, val top: Double, val size: Float, val bold: Boolean = false, val mono: Boolean = false)

/** Der Empfänger der [number]-ten Marke eines Test-Bogens, ab 1 in Druckreihenfolge. */
fun testEmpfaenger(number: Int) = listOf("Empfänger $number GmbH", "Musterstraße $number", "12345 Musterstadt")

/**
 * Eine Marke des Test-Bogens als Rechteck durch die Mittelpunkte ihrer Schnittmarken. Die Ecken werden
 * nicht aus der Breite errechnet: Wo Marken aneinanderstoßen, müssen ihre Kreuze bitgleich übereinanderliegen.
 *
 * [empfaenger] steht wie auf der Marke, ein Zusatz also als erste von höchstens vier Zeilen. Eine Marke
 * [ohneAnschrift] trägt die Inhalte nach [OhneAnschriftGeometry], gleich welche Größe sie hat.
 */
data class TestMarke(
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double,
    val empfaenger: List<String>,
    val registered: Boolean = false,
    val ohneAnschrift: Boolean = false,
) {
    init {
        require(empfaenger.size <= PostGeometry.Lines.EMPFAENGER_SLOTS) { "höchstens vier Zeilen Empfänger" }
        require(!ohneAnschrift || (empfaenger.isEmpty() && !registered)) { "eine Marke ohne Anschrift trägt nur die Frankierung" }
    }

    val corners get() = listOf(left to top, right to top, left to bottom, right to bottom)
}

/** Ein Platz im Raster des Bogens, ab 0 von oben links gezählt. */
data class GridSlot(val row: Int, val column: Int) {
    val left get() = PostGeometry.GRID_LEFT + column * PostGeometry.MARKE_WIDTH
    val top get() = PostGeometry.GRID_TOP - row * PostGeometry.MARKE_HEIGHT

    fun marke(empfaenger: List<String>, registered: Boolean = false) =
        TestMarke(
            left = left,
            top = top,
            right = GridSlot(row, column + 1).left,
            bottom = GridSlot(row + 1, column).top,
            empfaenger = empfaenger,
            registered = registered,
        )
}

/**
 * Ein Bogen wie von der Post, mit erfundenen Anschriften: je Marke der Kopf, beim Einschreiben die
 * Produktzeile und das große „R“, Logo als Fläche, Matrixcode als Bild und der Empfänger. Jede Marke zeichnet
 * ihre vier Schnittmarken selbst; wo Marken aneinanderstoßen, liegen zwei Kreuze deckungsgleich übereinander.
 * Dazu Text außerhalb jeder Marke, den die Post nicht liefert.
 *
 * Die Reihenfolge von [marken] ist die Druckreihenfolge. Ohne [crosses] fehlen die Schnittmarken, ohne [content]
 * alles andere; so lässt sich beides für sich messen.
 */
class TestBogen(
    val marken: List<TestMarke>,
    val origin: Double = 0.0,
    val rotation: Int = 0,
    val crosses: Boolean = true,
    val content: Boolean = true,
) {
    /** Die Lagen der Schnittmarken, jede einmal. */
    val schnittmarken: Set<Pair<Double, Double>> get() = marken.flatMap { it.corners }.toSet()

    /** Eine A4-Seite; der Aufrufer schließt das Dokument. */
    fun toPdf(): PDDocument {
        val document = PDDocument()
        val page = PDPage(PDRectangle(origin.toFloat(), origin.toFloat(), PDRectangle.A4.width, PDRectangle.A4.height))
        // Eine verschobene Seite bekommt auch eine eigene Crop-Box: Der Textleser zählt von ihr aus, nicht von der Media-Box.
        if (origin !=
            0.0
        ) {
            page.cropBox = PDRectangle(origin.toFloat() + 30, origin.toFloat() + 30, page.mediaBox.width - 60, page.mediaBox.height - 60)
        }
        page.rotation = rotation
        document.addPage(page)
        val matrixCode = matrixCode(document)
        PDPageContentStream(document, page).use { stream ->
            marken.forEach { marke ->
                if (crosses) marke.corners.forEach { (x, y) -> stream.schnittmarke(x.toFloat(), y.toFloat()) }
                if (content) stream.content(marke, matrixCode)
            }
            if (content) stream.text(origin + 40.0, origin + 40.0, TextLine(0.0, 0.0, 10f), "Seitenfuß außerhalb jeder Marke")
        }
        return document
    }

    fun withoutCrosses() = TestBogen(marken, origin, rotation, crosses = false)

    fun onlyCrosses() = TestBogen(marken, origin, rotation, content = false)

    fun bytes(): ByteArray = toPdf().use { document -> ByteArrayOutputStream().also { document.save(it) }.toByteArray() }

    fun saveTo(path: Path): Path {
        toPdf().use { it.save(path.toFile()) }
        return path
    }

    companion object {
        /** Marken an den [slots] mit [testEmpfaenger], nummeriert in deren Reihenfolge. */
        fun inGrid(vararg slots: GridSlot) = TestBogen(slots.mapIndexed { i, slot -> slot.marke(testEmpfaenger(i + 1)) })

        /**
         * Eine Marke auf einer Seite, deren Seitenbox bei [origin] statt bei 0,0 beginnt; der Inhalt ist mitverschoben.
         * Die Post liefert das nicht, andere Programme schon.
         */
        fun onShiftedPage(origin: Double = 100.0): TestBogen {
            val marke = GridSlot(0, 0).marke(testEmpfaenger(1))
            val shifted =
                marke.copy(
                    left = marke.left + origin,
                    top = marke.top + origin,
                    right = marke.right + origin,
                    bottom =
                        marke.bottom + origin,
                )
            return TestBogen(listOf(shifted), origin)
        }

        /** Marken in voller Größe ohne Empfänger, eine davon als Einschreiben: Ihr Empfänger lässt sich nicht erkennen. */
        fun withoutEmpfaenger() =
            TestBogen(listOf(GridSlot(0, 0).marke(emptyList()), GridSlot(0, 1).marke(emptyList(), registered = true)))

        fun registered() = TestBogen(listOf(GridSlot(0, 0).marke(testEmpfaenger(1), registered = true)))

        /** Eine Marke ohne Anschrift, so groß wie auf der Musteransicht aus #31 oder [widthMm] × [heightMm]. */
        fun ohneAnschrift(
            widthMm: Double = OhneAnschriftGeometry.MARKE_WIDTH_MM,
            heightMm: Double = OhneAnschriftGeometry.MARKE_HEIGHT_MM,
        ) = TestBogen(listOf(markeOhneAnschrift(OhneAnschriftGeometry.GRID_LEFT, OhneAnschriftGeometry.GRID_TOP, widthMm, heightMm)))

        /** Oben eine Marke mit Anschrift, 10 mm darunter eine ohne; beide Arten auf einem Bogen. */
        fun mixed(): TestBogen {
            val mit = GridSlot(0, 0).marke(testEmpfaenger(1))
            val ohne =
                markeOhneAnschrift(
                    PostGeometry.GRID_LEFT,
                    mit.bottom - 10 * PT_PER_MM,
                    OhneAnschriftGeometry.MARKE_WIDTH_MM,
                    OhneAnschriftGeometry.MARKE_HEIGHT_MM,
                )
            return TestBogen(listOf(mit, ohne))
        }

        private fun markeOhneAnschrift(left: Double, top: Double, widthMm: Double, heightMm: Double) =
            TestMarke(
                left = left,
                top = top,
                right = left + widthMm * PT_PER_MM,
                bottom = top - heightMm * PT_PER_MM,
                empfaenger = emptyList(),
                ohneAnschrift = true,
            )

        /** Eine Marke auf einer Seite mit /Rotate 90; die Post liefert das nicht, ein Betrachter, der dreht und speichert, schon. */
        fun rotated() = TestBogen(registered().marken, rotation = 90)

        /** Wie der Probedruck: Die rechte Marke hat einen Zusatz über dem Empfänger, also vier Zeilen. */
        fun sideBySide() =
            TestBogen(
                listOf(
                    GridSlot(0, 0).marke(testEmpfaenger(1)),
                    GridSlot(0, 1).marke(listOf("z. Hd. Abteilung 2") + testEmpfaenger(2)),
                ),
            )

        /** Druckbeginn mittendrin: Die beiden Marken stoßen nur am mittleren Kreuz aneinander. */
        fun staggered() = inGrid(GridSlot(0, 1), GridSlot(1, 0))

        /**
         * Zwei Marken einer Zeile, deren Oberkanten um eine Rundungsgrenze liegen (403,4999 und 403,5001 pt);
         * die Post liefert das nie. Die rechte liegt höher und kommt trotzdem nach der linken.
         */
        fun topsAcrossRoundingBoundary(): TestBogen {
            fun marke(left: Double, top: Double, number: Int) =
                TestMarke(
                    left = left,
                    top = top,
                    right = left + PostGeometry.MARKE_WIDTH,
                    bottom = top - PostGeometry.MARKE_HEIGHT,
                    empfaenger = testEmpfaenger(number),
                )
            val gap = 10.0
            val right = PostGeometry.GRID_LEFT + PostGeometry.MARKE_WIDTH + gap
            return TestBogen(listOf(marke(PostGeometry.GRID_LEFT, 403.4999, 1), marke(right, 403.5001, 2)))
        }

        /**
         * Zwei Marken mit einer Lücke von 12 mm: breiter als zwei Arme, aber schmaler als jede Marke. Die Kreuze an der
         * Lücke sind unmittelbare Nachbarn; nur die Mindestbreite einer Marke hält die Lücke davon ab, eine zu werden.
         */
        fun wideGap() = narrowGap(gapMm = 12.0)

        /** Zwei Marken mit einer Lücke von [gapMm], schmaler als zwei Arme einer Schnittmarke; die Post liefert das nie. */
        fun narrowGap(gapMm: Double = 2.0): TestBogen {
            val first = GridSlot(0, 0).marke(testEmpfaenger(1))
            val left = first.right + gapMm * PT_PER_MM
            val second = first.copy(left = left, right = left + PostGeometry.MARKE_WIDTH, empfaenger = testEmpfaenger(2))
            return TestBogen(listOf(first, second))
        }
    }
}

/** Ein Muster in der Größe des Matrixcodes der Post; sein Inhalt ist bedeutungslos. */
private fun matrixCode(document: PDDocument): PDImageXObject {
    val size = 130
    val image = BufferedImage(size, size, BufferedImage.TYPE_BYTE_GRAY)
    for (x in 0 until size) {
        for (y in 0 until size) image.raster.setSample(x, y, 0, if ((x / 10 + y / 10) % 2 == 0) 0 else 255)
    }
    return LosslessFactory.createFromImage(document, image)
}

/**
 * Wie bei der Post: jeder Arm für sich, in einem Clip-Rahmen aus Linien, der mit `n` endet und nicht
 * gestrichen wird. Ein Erkenner, der Linien sammelt, muss ihn übergehen.
 */
private fun PDPageContentStream.schnittmarke(x: Float, y: Float) {
    val arm = PostGeometry.CROSS_HALF_ARM
    clippedArm(x, y) {
        moveTo(x, y + arm)
        lineTo(x, y - arm)
    }
    clippedArm(x, y) {
        moveTo(x - arm, y)
        lineTo(x + arm, y)
    }
}

private fun PDPageContentStream.clippedArm(x: Float, y: Float, arm: PDPageContentStream.() -> Unit) {
    val clip = PostGeometry.CROSS_CLIP
    saveGraphicsState()
    moveTo(x - clip, y + clip)
    lineTo(x + clip, y + clip)
    lineTo(x + clip, y - clip)
    lineTo(x - clip, y - clip)
    lineTo(x - clip, y + clip)
    closePath()
    clip()
    setLineWidth(PostGeometry.CROSS_LINE_WIDTH)
    setLineDashPattern(PostGeometry.CROSS_DASH, PostGeometry.CROSS_DASH_PHASE)
    arm()
    stroke()
    restoreGraphicsState()
}

private fun PDPageContentStream.content(marke: TestMarke, matrixCode: PDImageXObject) {
    if (marke.ohneAnschrift) return frankierung(marke, matrixCode)
    val lines = PostGeometry.Lines
    text(marke, lines.sender, "Erika Musterfrau, Beispielweg 1, 12345 Musterstadt")
    if (marke.registered) text(marke, lines.product, "EINSCHREIBEN")
    text(marke, lines.code, "A0 0000 0000 00 0000 0000")
    text(marke, lines.label, "IM")
    text(marke, lines.date, "01.01.27")
    text(marke, lines.postage, "0,00")
    if (marke.registered) text(marke, lines.registered, "R")
    fill(marke, PostGeometry.LOGO)
    image(marke, PostGeometry.MATRIX_CODE, matrixCode)
    empfaenger(marke)
}

/** Nur die Frankierung, wie auf der Musteransicht: Logo, Kürzel, Datum, Preis, Matrixcode, zwei Codezeilen. */
private fun PDPageContentStream.frankierung(marke: TestMarke, matrixCode: PDImageXObject) {
    val lines = OhneAnschriftGeometry.Lines
    fill(marke, OhneAnschriftGeometry.LOGO)
    text(marke, lines.label, "IM")
    text(marke, lines.date, "01.01.27")
    text(marke, lines.postage, "0,00")
    fill(marke, OhneAnschriftGeometry.POSTAGE_STRIKE)
    image(marke, OhneAnschriftGeometry.MATRIX_CODE, matrixCode)
    lines.codes.forEach { text(marke, it, "XX XXXX XXXX") }
}

/** Die Zeilen sitzen unten in den vier Plätzen; ein freier Platz darüber trägt ein Leerzeichen wie bei der Post. */
private fun PDPageContentStream.empfaenger(marke: TestMarke) {
    val first = PostGeometry.Lines.empfaenger
    val padding = List(PostGeometry.Lines.EMPFAENGER_SLOTS - marke.empfaenger.size) { " " }
    (padding + marke.empfaenger).forEachIndexed { i, line ->
        text(marke, first.copy(top = first.top + i * PostGeometry.Lines.EMPFAENGER_SPACING), line)
    }
}

private fun PDPageContentStream.fill(marke: TestMarke, box: PostGeometry.Box) {
    addRect((marke.left + box.left).toFloat(), (marke.top - box.top - box.height).toFloat(), box.width.toFloat(), box.height.toFloat())
    fill()
}

private fun PDPageContentStream.image(marke: TestMarke, box: PostGeometry.Box, image: PDImageXObject) =
    drawImage(
        image,
        (marke.left + box.left).toFloat(),
        (marke.top - box.top - box.height).toFloat(),
        box.width.toFloat(),
        box.height.toFloat(),
    )

private fun PDPageContentStream.text(marke: TestMarke, line: TextLine, text: String) =
    text(marke.left + line.left, marke.top - line.top, line, text)

private fun PDPageContentStream.text(x: Double, y: Double, line: TextLine, text: String) {
    val font =
        when {
            line.mono -> Standard14Fonts.FontName.COURIER
            line.bold -> Standard14Fonts.FontName.HELVETICA_BOLD
            else -> Standard14Fonts.FontName.HELVETICA
        }
    beginText()
    setFont(PDType1Font(font), line.size)
    newLineAtOffset(x.toFloat(), y.toFloat())
    showText(text)
    endText()
}
