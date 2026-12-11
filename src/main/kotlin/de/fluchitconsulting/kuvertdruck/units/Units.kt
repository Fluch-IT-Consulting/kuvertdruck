package de.fluchitconsulting.kuvertdruck.units

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

const val PT_PER_MM = 72.0 / 25.4

fun Double.mmToPt(): Double = this * PT_PER_MM

fun Double.ptToMm(): Double = this / PT_PER_MM

/** Millimeter für Meldungen, mit Komma: ein Versatz aus halben Millimetern braucht zwei Stellen, 0,25. */
fun Double.formatMm(): String = DecimalFormat("0.##", DecimalFormatSymbols(Locale.GERMANY)).format((this * 100).roundToLong() / 100.0 + 0.0)
