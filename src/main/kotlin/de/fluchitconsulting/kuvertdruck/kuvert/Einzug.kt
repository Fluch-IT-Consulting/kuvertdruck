package de.fluchitconsulting.kuvertdruck.kuvert

/** Welche Kante des Kuverts, in Leserichtung, zuerst in den Drucker geht; auf der Druckseite liegt sie oben. */
enum class Einzug(val cliName: String, val description: String) {
    LEFT("links", "linke Kante voraus"),
    RIGHT("rechts", "rechte Kante voraus"),
    TOP("oben", "obere Kante voraus"),
    BOTTOM("unten", "untere Kante voraus"),
    ;

    val shortEdgeLeads: Boolean get() = this == LEFT || this == RIGHT

    companion object {
        fun ofCliName(name: String): Einzug? = entries.firstOrNull { it.cliName == name }
    }
}

/** Die Korrektur in Leserichtung des Kuverts, in mm: positiv schiebt [xMm] nach rechts, [yMm] nach unten. */
data class Versatz(val xMm: Double = 0.0, val yMm: Double = 0.0)
