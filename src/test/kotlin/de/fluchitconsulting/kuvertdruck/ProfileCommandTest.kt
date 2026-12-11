package de.fluchitconsulting.kuvertdruck

import de.fluchitconsulting.kuvertdruck.bogen.TestBogen
import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.Versatz
import de.fluchitconsulting.kuvertdruck.printer.ProcessResult
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

private val knownPrinters = setOf("HP_LaserJet", "M602")

/** Ein CUPS, das nur die [knownPrinters] kennt. */
private fun cups() =
    RecordingRunner { command ->
        if (command.take(2) == listOf("lpstat", "-p") && command[2] !in knownPrinters) {
            ProcessResult(1, "lpstat: Invalid destination name in list \"${command[2]}\".")
        } else {
            ProcessResult(0, "")
        }
    }

private class Workspace(val directory: Path) {
    val runner = cups()
    val environment = testEnvironment(directory, runner)
    val settings: Path = directory.resolve("kuvertdruck.yaml")

    fun run(vararg args: String) = runCli(environment, *args)

    fun load() = environment.settingsFile.load()
}

class ProfileCommandTest : FunSpec({

    test("ein Profil lässt sich ganz über Kommandos anlegen, ansehen, umstellen und löschen") {
        val w = Workspace(tempdir().toPath())

        w.run("profil", "neu", "buero", "--drucker", "HP_LaserJet").exitCode shouldBe 0
        w.run("profil", "format", "buero", "DL", "--einzug", "rechts").exitCode shouldBe 0
        w.run("profil", "neu", "zuhause", "--drucker", "M602", "--fach", "Tray1_Man", "--papiersorte", "Heavy").exitCode shouldBe 0

        w.run("profil", "liste").out shouldBe "buero (Standardprofil)\nzuhause\n"
        w.run("profil", "zeige", "zuhause").out shouldBe
            """
            Druckerprofil zuhause
              Drucker: M602
              Fach: Tray1_Man
              Papiersorte: Heavy
              Ausrichtung: mittig
              noch kein Kuvertformat eingemessen

            """.trimIndent()

        w.run("profil", "standard", "zuhause").out shouldBe "Standardprofil: zuhause\n"
        w.load().defaultProfile shouldBe "zuhause"

        val deleted = w.run("profil", "loesche", "zuhause")
        deleted.out shouldBe "Gelöscht: zuhause\nStandardprofil: buero\n"
        w.load().profiles.keys shouldBe setOf("buero")

        // Was die Kommandos angelegt haben, trägt einen Aufruf von erzeuge.
        val bogen = TestBogen.registered().saveTo(w.directory.resolve("marke.pdf"))
        w.run("erzeuge", bogen.toString()).exitCode shouldBe 0
    }

    test("das erste Profil wird Standardprofil, ein weiteres nicht") {
        val w = Workspace(tempdir().toPath())

        w.run("profil", "neu", "a", "--drucker", "HP_LaserJet")
        w.run("profil", "neu", "b", "--drucker", "HP_LaserJet")

        w.load().defaultProfile shouldBe "a"
    }

    test("profil neu prüft, ob es den Drucker in CUPS gibt, und schreibt sonst nichts") {
        val w = Workspace(tempdir().toPath())

        val result = w.run("profil", "neu", "buero", "--drucker", "Gibt_es_nicht")

        result.exitCode shouldBe 1
        result.err shouldContain "CUPS findet den Drucker „Gibt_es_nicht“ nicht"
        w.runner.commands.single() shouldBe listOf("lpstat", "-p", "Gibt_es_nicht")
        w.settings.exists() shouldBe false
    }

    test("ein Profil gibt es nur einmal") {
        val w = Workspace(tempdir().toPath())
        w.run("profil", "neu", "buero", "--drucker", "HP_LaserJet")

        val result = w.run("profil", "neu", "Buero", "--drucker", "M602")

        result.exitCode shouldBe 1
        result.err shouldContain "gibt es schon"
        w
            .load()
            .profiles
            .getValue("buero")
            .printer shouldBe "HP_LaserJet"
    }

    test("ein Fach mit Leerzeichen wird abgelehnt, bevor CUPS gefragt wird") {
        val w = Workspace(tempdir().toPath())

        val result = w.run("profil", "neu", "buero", "--drucker", "HP_LaserJet", "--fach", "Manual Feed")

        result.exitCode shouldBe 1
        result.err shouldContain "fach: „Manual Feed“"
        w.settings.exists() shouldBe false
    }

    test("ein DL mit der langen Kante voraus wird abgelehnt, weil es nicht ins Fach passt") {
        val w = Workspace(tempdir().toPath())
        w.run("profil", "neu", "buero", "--drucker", "HP_LaserJet")
        val before = w.settings.readText()

        val result = w.run("profil", "format", "buero", "DL", "--einzug", "oben")

        result.exitCode shouldBe 1
        result.err shouldContain "ins Fach passen höchstens 216 mm"
        w.settings.readText() shouldBe before
    }

    test("profil format setzt Einzug und Versatz 0, auch über einen eingemessenen Versatz hinweg") {
        val w = Workspace(tempdir().toPath())
        w.settings.writeText(
            "profile:\n  buero:\n    drucker: HP_LaserJet\n    formate:\n      C6:\n        einzug: links\n        versatz-x: 1.5\n",
        )

        w.run("profil", "format", "buero", "c6", "--einzug", "oben").exitCode shouldBe 0

        val c6 =
            w
                .load()
                .profiles
                .getValue("buero")
                .formats
                .getValue("C6")
        c6.einzug shouldBe Einzug.TOP
        c6.versatz shouldBe Versatz()
    }

    test("was von Hand in der Datei steht, bleibt erhalten") {
        val w = Workspace(tempdir().toPath())
        w.settings.writeText(
            """
            standardprofil: hand
            standardformat: C6
            profile:
              hand:
                drucker: M602
                fach: Tray2
                formate:
                  C6:
                    einzug: unten
                    versatz-x: 1.5
                    versatz-y: -0.5
            """.trimIndent(),
        )
        val before = w.load()

        w.run("profil", "neu", "neu", "--drucker", "HP_LaserJet").exitCode shouldBe 0

        val after = w.load()
        after.defaultProfile shouldBe "hand"
        after.defaultFormat shouldBe "C6"
        after.profiles.getValue("hand") shouldBe before.profiles.getValue("hand")
    }

    test("ein unbekanntes Profil nennt die vorhandenen") {
        val w = Workspace(tempdir().toPath())
        w.run("profil", "neu", "buero", "--drucker", "HP_LaserJet")

        val result = w.run("profil", "zeige", "keller")

        result.exitCode shouldBe 1
        result.err shouldContain "vorhanden: buero"
    }

    test("ohne Profil nennt der Fehler, wie man eins anlegt") {
        val w = Workspace(tempdir().toPath())
        val bogen = TestBogen.registered().saveTo(w.directory.resolve("marke.pdf"))

        w.run("erzeuge", bogen.toString()).err shouldContain "kuvertdruck profil neu"
    }

    test("das letzte Profil zu löschen lässt kein Standardprofil zurück") {
        val w = Workspace(tempdir().toPath())
        w.run("profil", "neu", "buero", "--drucker", "HP_LaserJet")

        w.run("profil", "loesche", "buero").out shouldContain "Standardprofil: keines"

        w.load().defaultProfile shouldBe null
        w.load().profiles shouldBe emptyMap()
    }

    test("profil ohne Unterkommando zeigt die Hilfe auf stderr und endet mit 1") {
        val result = Workspace(tempdir().toPath()).run("profil")

        result.exitCode shouldBe 1
        result.out shouldBe ""
        result.err shouldContain "Usage: kuvertdruck profil"
    }

    test("ein einziges Profil ohne Eintrag bleibt Standardprofil, wenn ein zweites dazukommt") {
        val w = Workspace(tempdir().toPath())
        w.settings.writeText("profile:\n  hand:\n    drucker: M602\n")
        w.run("profil", "liste").out shouldBe "hand (Standardprofil)\n"

        w.run("profil", "neu", "zweit", "--drucker", "HP_LaserJet").exitCode shouldBe 0

        w.load().defaultProfile shouldBe "hand"
    }

    test("ein Standardprofil, das es nicht gibt, ersetzt das erste neue") {
        val w = Workspace(tempdir().toPath())
        w.settings.writeText("standardprofil: weg\n")

        w.run("profil", "neu", "buero", "--drucker", "HP_LaserJet").exitCode shouldBe 0

        w.load().defaultProfile shouldBe "buero"
    }

    test("Profilnamen gelten ohne Rücksicht auf Groß- und Kleinschreibung, gespeichert wird der eingetragene") {
        val w = Workspace(tempdir().toPath())
        w.run("profil", "neu", "buero", "--drucker", "HP_LaserJet")
        w.run("profil", "neu", "zuhause", "--drucker", "M602")

        w.run("profil", "standard", "ZUHAUSE").exitCode shouldBe 0

        w.load().defaultProfile shouldBe "zuhause"
        w.run("profil", "liste").out shouldBe "buero\nzuhause (Standardprofil)\n"
    }

    test("profil format mit gleichem Einzug behält Versatz und Stelle eines von Hand geschriebenen Formats") {
        val w = Workspace(tempdir().toPath())
        w.settings.writeText(
            "profile:\n  buero:\n    drucker: M602\n    formate:\n      c6:\n        einzug: links\n" +
                "        versatz-x: 1.5\n      DL:\n        einzug: rechts\n",
        )

        w.run("profil", "format", "buero", "C6", "--einzug", "links").exitCode shouldBe 0

        val formats =
            w
                .load()
                .profiles
                .getValue("buero")
                .formats
        formats.keys.toList() shouldBe listOf("c6", "DL")
        formats.getValue("c6").versatz shouldBe Versatz(1.5, 0.0)
    }

    test("die Datei bleibt knapp: Vorgaben werden nicht ausgeschrieben") {
        val w = Workspace(tempdir().toPath())

        w.run("profil", "neu", "buero", "--drucker", "HP_LaserJet")

        w.settings.readText() shouldNotContain "fach"
        w.settings.readText() shouldNotContain "ausrichtung"
    }

    test("ein leerer Name und ein Drucker, der wie eine Option aussieht, werden abgelehnt") {
        val w = Workspace(tempdir().toPath())

        w.run("profil", "neu", " ", "--drucker", "HP_LaserJet").exitCode shouldBe 1
        w.run("profil", "neu", "buero", "--drucker=-d").err shouldContain "mit - beginnen"
        w.settings.exists() shouldBe false
    }

    test("fehlt lpstat, sagt die Meldung, dass CUPS gebraucht wird") {
        val directory = tempdir().toPath()
        val runner = RecordingRunner { throw java.io.IOException("Cannot run program \"lpstat\"") }

        val result = runCli(testEnvironment(directory, runner), "profil", "neu", "buero", "--drucker", "HP_LaserJet")

        result.exitCode shouldBe 1
        result.err shouldContain "lpstat lässt sich nicht starten"
        result.err shouldContain "CUPS"
    }
})
