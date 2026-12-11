package de.fluchitconsulting.kuvertdruck.bogen

import io.kotest.core.spec.style.FunSpec
import io.kotest.core.test.Enabled
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import org.apache.pdfbox.Loader

/** Läuft alle Probedrucke unter privat/musterboegen/ durch; ohne den Ordner übersprungen, nicht bestanden. */
class ProbedruckTest : FunSpec({
    tags(PROBEDRUCKE)

    when (val scan = ProbedruckScan.of(PROBEDRUCKE_DIRECTORY)) {
        is ProbedruckScan.Skipped -> {
            test("Probedrucke").config(enabledOrReasonIf = { Enabled.disabled(scan.reason) }) {}
        }

        is ProbedruckScan.Found -> {
            test("jeder Probedruck hat seine Erwartung und jede Erwartung ihren Probedruck") {
                scan.unpaired.shouldBeEmpty()
            }

            scan.probedrucke.forEach { probedruck ->
                test(probedruck.name) {
                    val expected = probedruck.expectation
                    Loader.loadPDF(probedruck.pdf.toFile()).use { pdf -> pdf.numberOfPages shouldBe expected.pages }
                    expected.marken.shouldNotBeEmpty()
                    expected.marken.forEach { marke ->
                        marke.page shouldBeInRange 1..expected.pages
                        marke.empfaenger.shouldNotBeEmpty()
                    }
                    // Anzahl, Maße, Reihenfolge und Empfänger der erkannten Marken prüfen erst #4, #5 und #6.
                }
            }
        }
    }
})
