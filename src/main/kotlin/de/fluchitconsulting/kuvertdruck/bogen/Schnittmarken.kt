package de.fluchitconsulting.kuvertdruck.bogen

import org.apache.pdfbox.pdmodel.PDPage
import kotlin.math.abs
import kotlin.math.hypot

/** Mittelpunkt einer Schnittmarke und die halbe Strichstärke ihres breiteren Arms, in PDF-Punkten. */
internal data class Schnittmarke(val x: Double, val y: Double, val halfLineWidth: Double)

/** Wie weit zwei Koordinaten auseinander liegen dürfen und trotzdem als gleich gelten. */
internal const val TOLERANCE = 1.0

internal fun same(a: Double, b: Double) = abs(a - b) < TOLERANCE

private const val MIN_LINE = 4.0
private const val MAX_LINE = 40.0

/** Eine gestrichene Strecke in Seitenkoordinaten, [width] ist die Strichstärke. */
internal data class Line(val x1: Double, val y1: Double, val x2: Double, val y2: Double, val width: Double = 0.0) {
    val length get() = hypot(x2 - x1, y2 - y1)
    val isHorizontal get() = abs(y2 - y1) < TOLERANCE / 5
    val isVertical get() = abs(x2 - x1) < TOLERANCE / 5
    val midX get() = (x1 + x2) / 2
    val midY get() = (y1 + y2) / 2
}

/** Die Schnittmarken einer Seite, jede einmal, auch wo zwei Marken dasselbe Kreuz zeichnen (ADR-0003). */
internal fun schnittmarken(page: PDPage): List<Schnittmarke> {
    val collector = StrokedLines(page)
    collector.processPage(page)
    return schnittmarken(collector.lines)
}

internal fun schnittmarken(lines: List<Line>): List<Schnittmarke> {
    val short = lines.filter { it.length in MIN_LINE..MAX_LINE }
    val vertical = short.filter { it.isVertical }
    val candidates =
        short.filter { it.isHorizontal }.flatMap { h ->
            vertical
                .filter { v -> same(v.midX, h.midX) && same(v.midY, h.midY) }
                .map { v -> Schnittmarke(v.midX, h.midY, maxOf(h.width, v.width) / 2) }
        }
    return candidates.fold(emptyList()) { found, s -> if (found.any { same(it.x, s.x) && same(it.y, s.y) }) found else found + s }
}
