package de.fluchitconsulting.kuvertdruck.units

import java.util.Locale

const val PT_PER_MM = 72.0 / 25.4

fun Double.mmToPt(): Double = this * PT_PER_MM

fun Double.ptToMm(): Double = this / PT_PER_MM

/** Millimeter für Meldungen: ganze Zahlen ohne Nachkommastelle, sonst eine, mit Komma. */
fun Double.formatMm(): String = if (this % 1.0 == 0.0) toLong().toString() else "%.1f".format(Locale.GERMANY, this)
