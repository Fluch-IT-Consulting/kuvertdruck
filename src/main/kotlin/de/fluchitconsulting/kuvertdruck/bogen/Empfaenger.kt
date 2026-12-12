package de.fluchitconsulting.kuvertdruck.bogen

import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.pdfbox.text.TextPosition
import java.awt.geom.Rectangle2D
import java.io.IOException
import java.io.Writer
import kotlin.math.abs

/** Wörter, deren Grundlinien so nah beieinander liegen, stehen in derselben Zeile. */
private const val LINE_TOLERANCE = 1.5

/** Eine Textzeile der Marke; [baseline] zählt in PDF-Punkten von der Oberkante der Marke. */
internal data class TextRow(val baseline: Double, val text: String)

internal data class Word(val x: Double, val baseline: Double, val text: String)

/**
 * Der Empfänger der [marke], Zeile für Zeile: der Text unter der größten senkrechten Lücke zwischen zwei Zeilen
 * (ADR-0004). Leer, wenn er sich nicht erkennen lässt; die Druckseite entsteht trotzdem (#6).
 *
 * Liest nur den Text und gilt nur für eine Marke mit Anschrift: Auf einer ohne läse die Regel die Codezeilen als
 * Empfänger. Ob eine Marke eine Anschrift trägt, entscheidet ihre Größe, nicht dieses Lesen (ADR-0007).
 */
fun empfaenger(bogen: PDDocument, marke: Marke): List<String> =
    try {
        empfaengerOf(rows(bogen, marke), marke.height)
    } catch (_: IOException) {
        emptyList()
    }

/**
 * Endet die größte Lücke oberhalb der Mitte, trägt die Marke keinen Empfänger: Sie läge dann zwischen den Zeilen
 * der Frankierung, und darunter stünde deren Rest statt einer Anschrift.
 */
internal fun empfaengerOf(rows: List<TextRow>, markeHeight: Double): List<String> {
    if (rows.size < 2) return emptyList()
    val sorted = rows.sortedBy { it.baseline }
    val gapAfter =
        sorted
            .zipWithNext { a, b -> b.baseline - a.baseline }
            .withIndex()
            .maxBy { it.value }
            .index
    val below = sorted.drop(gapAfter + 1)
    return if (below.first().baseline < markeHeight / 2) emptyList() else below.map { it.text }
}

/** Die Zeilen innerhalb der Marke, von oben nach unten; Text außerhalb, auch der einer Nachbarmarke, bleibt draußen. */
internal fun rows(bogen: PDDocument, marke: Marke): List<TextRow> {
    // Der Textleser zählt von der linken oberen Ecke der Seitenbox aus, die Marke im PDF von 0,0 nach oben.
    val box = bogen.getPage(marke.pageIndex).cropBox
    val area = Rectangle2D.Double(marke.left - box.lowerLeftX, box.upperRightY - marke.top, marke.width, marke.height)
    val reader = WordsInside(area)
    reader.startPage = marke.pageIndex + 1
    reader.endPage = marke.pageIndex + 1
    reader.writeText(bogen, Writer.nullWriter())
    return toRows(reader.words).map { it.copy(baseline = it.baseline - area.y) }
}

internal fun toRows(words: List<Word>): List<TextRow> {
    val groups = mutableListOf<MutableList<Word>>()
    for (word in words.sortedBy { it.baseline }) {
        val group = groups.lastOrNull()?.takeIf { abs(it.first().baseline - word.baseline) < LINE_TOLERANCE }
        if (group != null) group += word else groups += mutableListOf(word)
    }
    return groups.map { group -> TextRow(group.first().baseline, group.sortedBy { it.x }.joinToString(" ") { it.text }) }
}

/** Sammelt die Wörter, deren Zeichen in [area] liegen; der Textleser zählt y von oben. */
private class WordsInside(private val area: Rectangle2D) : PDFTextStripper() {
    val words = mutableListOf<Word>()

    init {
        sortByPosition = true
    }

    override fun processTextPosition(text: TextPosition) {
        if (area.contains(text.xDirAdj.toDouble(), text.yDirAdj.toDouble())) super.processTextPosition(text)
    }

    override fun writeString(text: String, textPositions: List<TextPosition>) {
        val first = textPositions.firstOrNull() ?: return
        if (text.isBlank()) return
        words += Word(first.xDirAdj.toDouble(), first.yDirAdj.toDouble(), text.trim())
    }
}
