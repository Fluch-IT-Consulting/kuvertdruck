package de.fluchitconsulting.kuvertdruck.bogen

import de.fluchitconsulting.kuvertdruck.druckseite.Markenart
import de.fluchitconsulting.kuvertdruck.druckseite.druckseiten
import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.KuvertPlacement
import de.fluchitconsulting.kuvertdruck.kuvert.Kuvertformat
import io.kotest.core.spec.style.FunSpec
import io.kotest.core.test.Enabled
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import org.apache.pdfbox.Loader
import kotlin.io.path.readBytes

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
                    expected.marken.shouldNotBeEmpty()
                    expected.marken.forEach { marke -> marke.page shouldBeInRange 1..expected.pages }
                    Loader.loadPDF(probedruck.pdf.toFile()).use { pdf ->
                        pdf.numberOfPages shouldBe expected.pages
                        val marken = findMarken(pdf)
                        marken.map { it.pageIndex + 1 } shouldBe expected.marken.map { it.page }
                        marken.zip(expected.marken).forEach { pair ->
                            val found = pair.first
                            val wanted = pair.second
                            found.widthMm shouldBe (wanted.widthMm plusOrMinus 0.5)
                            found.heightMm shouldBe (wanted.heightMm plusOrMinus 0.5)
                        }
                        val dl = Kuvertformat.BUILT_IN.first { it.name == "DL" }
                        val pages = druckseiten(probedruck.pdf.readBytes(), KuvertPlacement(dl, Einzug.RIGHT)).pages
                        pages.map { it.empfaenger } shouldBe expected.marken.map { it.empfaenger }
                        pages.map { it.markenart } shouldBe
                            expected.marken.map { if (it.empfaenger.isEmpty()) Markenart.OHNE_ANSCHRIFT else Markenart.MIT_ANSCHRIFT }
                    }
                }
            }
        }
    }
})
