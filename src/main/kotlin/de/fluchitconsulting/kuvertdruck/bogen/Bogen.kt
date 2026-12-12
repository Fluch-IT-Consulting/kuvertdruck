package de.fluchitconsulting.kuvertdruck.bogen

import de.fluchitconsulting.kuvertdruck.units.mmToPt
import org.apache.pdfbox.pdmodel.PDDocument

/**
 * Keine Marke der Post ist so schmal. Zwei Kreuze, die näher beieinander liegen, säumen eine Lücke zwischen zwei
 * Marken: Sie sind unmittelbare Nachbarn, die Regel aus ADR-0003 hält sie also nicht ab, und als Kante genommen
 * entstünde eine erfundene Marke in der Lücke. Größer als die kürzeste Kante einer Marke (35 mm bei der Marke
 * ohne Anschrift) darf der Wert nicht werden.
 */
private val MIN_EDGE = 20.0.mmToPt()

/**
 * Abstand des Beschnitts zu den Armen der Schnittmarken. Die Arme liegen auf den Kanten der Marke, also genügt ihre
 * halbe Strichstärke und dieser Abstand. Nicht um die Länge der Arme beschneiden: Die Marke ohne Anschrift trägt
 * Logo und Preis bis 2,9 pt an ihre Kanten heran (#31).
 */
private const val CLEARANCE = 0.5

/** Die Marken des Bogens, Seite für Seite in der Druckreihenfolge der Post. */
fun findMarken(bogen: PDDocument): List<Marke> = bogen.pages.flatMapIndexed { index, page -> marken(schnittmarken(page), index) }

/**
 * Je vier Schnittmarken, die ein Rechteck aufspannen, sind eine Marke. Jede Kante reicht nur bis zum unmittelbar
 * benachbarten Kreuz (ADR-0003), sonst entstünde über die Lücke zwischen zwei Marken eine erfundene dritte.
 */
internal fun marken(schnittmarken: List<Schnittmarke>, pageIndex: Int): List<Marke> =
    inPrintOrder(schnittmarken.mapNotNull { topLeft -> markeFrom(topLeft, schnittmarken, pageIndex) })

private fun markeFrom(topLeft: Schnittmarke, all: List<Schnittmarke>, pageIndex: Int): Marke? {
    val topRight = rightNeighbour(topLeft, all) ?: return null
    val bottomLeft = neighbourBelow(topLeft, all) ?: return null
    val bottomRight = all.firstOrNull { same(it.x, topRight.x) && same(it.y, bottomLeft.y) } ?: return null
    val inset = listOf(topLeft, topRight, bottomLeft, bottomRight).maxOf { it.halfLineWidth } + CLEARANCE
    return Marke(pageIndex, topLeft.x, bottomLeft.y, topRight.x, topLeft.y, inset)
}

private fun rightNeighbour(of: Schnittmarke, all: List<Schnittmarke>): Schnittmarke? =
    all
        .filter { same(it.y, of.y) && it.x > of.x + TOLERANCE }
        .minByOrNull { it.x }
        ?.takeIf { it.x - of.x >= MIN_EDGE }

private fun neighbourBelow(of: Schnittmarke, all: List<Schnittmarke>): Schnittmarke? =
    all
        .filter { same(it.x, of.x) && it.y < of.y - TOLERANCE }
        .maxByOrNull { it.y }
        ?.takeIf { of.y - it.y >= MIN_EDGE }

/**
 * Zeile für Zeile von oben nach unten, in der Zeile von links nach rechts. Eine Zeile sind die Marken, deren
 * Oberkante innerhalb der Toleranz bei der ersten der Zeile liegt; gerundete Koordinaten kippten an einer
 * Rundungsgrenze.
 */
private fun inPrintOrder(marken: List<Marke>): List<Marke> {
    val rows = mutableListOf<MutableList<Marke>>()
    for (marke in marken.sortedByDescending { it.top }) {
        val row = rows.lastOrNull()?.takeIf { same(it.first().top, marke.top) }
        if (row != null) row += marke else rows += mutableListOf(marke)
    }
    return rows.flatMap { row -> row.sortedBy { it.left } }
}
