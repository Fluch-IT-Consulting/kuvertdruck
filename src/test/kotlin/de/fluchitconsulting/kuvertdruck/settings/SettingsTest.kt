package de.fluchitconsulting.kuvertdruck.settings

import de.fluchitconsulting.kuvertdruck.kuvert.Einzug
import de.fluchitconsulting.kuvertdruck.kuvert.Versatz
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText

private val home = Path.of("/home/erika")

private fun settings(vararg profiles: Pair<String, Druckerprofil>, default: String? = null, defaultFormat: String? = null) =
    Settings(defaultProfile = default, defaultFormat = defaultFormat, profiles = mapOf(*profiles))

private fun profile(vararg formats: Pair<String, EingemessenesFormat>) = Druckerprofil(printer = "Laser", formats = mapOf(*formats))

private val rechts = EingemessenesFormat(Einzug.RIGHT)

class SettingsTest : FunSpec({

    context("Ort der Datei") {
        test("ohne XDG_CONFIG_HOME unter ~/.config") {
            SettingsFile.locate(emptyMap(), home).path shouldBe Path.of("/home/erika/.config/kuvertdruck/kuvertdruck.yaml")
        }

        test("XDG_CONFIG_HOME gilt") {
            SettingsFile.locate(mapOf("XDG_CONFIG_HOME" to "/etc/xdg"), home).path shouldBe
                Path.of("/etc/xdg/kuvertdruck/kuvertdruck.yaml")
        }

        test("ein relatives XDG_CONFIG_HOME gilt nach der Spezifikation nicht") {
            SettingsFile.locate(mapOf("XDG_CONFIG_HOME" to "relativ"), home).path shouldBe
                Path.of("/home/erika/.config/kuvertdruck/kuvertdruck.yaml")
        }
    }

    context("Lesen und Schreiben") {
        test("eine fehlende Datei sind leere Einstellungen") {
            SettingsFile(tempdir().toPath().resolve("fehlt.yaml")).load() shouldBe Settings()
        }

        test("von Hand geschrieben, mit den Vorgaben für Fach und Papiersorte") {
            val file = tempdir().toPath().resolve("kuvertdruck.yaml")
            file.writeText(
                """
                standardprofil: buero
                profile:
                  buero:
                    drucker: HP_LaserJet
                    formate:
                      DL:
                        einzug: rechts
                        versatz-x: 1.5
                        versatz-y: -0.5
                """.trimIndent(),
            )

            val loaded = SettingsFile(file).load()

            loaded.defaultProfile shouldBe "buero"
            val profile = loaded.profiles.getValue("buero")
            profile.tray shouldBe DEFAULT_TRAY
            profile.mediaType shouldBe DEFAULT_MEDIA_TYPE
            profile.formats.getValue("DL").einzug shouldBe Einzug.RIGHT
            profile.formats.getValue("DL").versatz shouldBe Versatz(1.5, -0.5)
        }

        test("geschrieben und wieder gelesen bleibt alles erhalten, ohne leere Schlüssel") {
            val file = SettingsFile(tempdir().toPath().resolve("unter/ordner/kuvertdruck.yaml"))
            val original = settings("buero" to profile("C6" to EingemessenesFormat(Einzug.LEFT, 0.5, 1.0)))

            file.save(original)

            file.load() shouldBe original
            file.path.readText() shouldNotContain "standardprofil"
            file.path.readText() shouldContain "einzug: \"links\""
        }

        test("eine leere Datei sind leere Einstellungen") {
            val file = tempdir().toPath().resolve("kuvertdruck.yaml")
            file.writeText("\n")

            SettingsFile(file).load() shouldBe Settings()
        }

        test("ein Versatz, der keine Zahl ist, ist ein Fehler") {
            val file = tempdir().toPath().resolve("kuvertdruck.yaml")
            file.writeText("profile:\n  a:\n    drucker: x\n    formate:\n      DL:\n        einzug: rechts\n        versatz-x: .nan\n")

            shouldThrow<SettingsException> { SettingsFile(file).load() }.message shouldContain "Versatz"
        }

        test("ein Fach mit Leerzeichen ist ein Fehler, denn lp zerlegte es") {
            val file = tempdir().toPath().resolve("kuvertdruck.yaml")
            file.writeText("profile:\n  a:\n    drucker: x\n    fach: Manual Feed\n")

            shouldThrow<SettingsException> { SettingsFile(file).load() }.message shouldContain "fach: „Manual Feed“"
        }

        test("ein unbekannter Schlüssel ist ein Fehler") {
            val file = tempdir().toPath().resolve("kuvertdruck.yaml")
            file.writeText("standardprofil: a\nfarbe: blau\n")

            shouldThrow<SettingsException> { SettingsFile(file).load() }.message shouldContain "farbe"
        }

        test("ein unbekannter Einzug ist ein Fehler, der die gültigen nennt") {
            val file = tempdir().toPath().resolve("kuvertdruck.yaml")
            file.writeText("profile:\n  a:\n    drucker: x\n    formate:\n      DL:\n        einzug: seitlich\n")

            shouldThrow<SettingsException> { SettingsFile(file).load() }.message shouldContain "links, rechts, oben, unten"
        }
    }

    context("Wahl von Profil und Kuvertformat") {
        test("ohne Profil ein Fehler") {
            shouldThrow<SettingsException> { Settings().select(null, null) }.message shouldContain "kein Druckerprofil"
        }

        test("das Standardprofil und sein einziges eingemessenes Format") {
            val selection = settings("a" to profile("C6" to rechts), "b" to profile("DL" to rechts), default = "b").select(null, null)

            selection.profileName shouldBe "b"
            selection.placement.format.name shouldBe "DL"
            selection.placement.einzug shouldBe Einzug.RIGHT
        }

        test("ohne Standardprofil das einzige") {
            settings("a" to profile("DL" to rechts)).select(null, null).profileName shouldBe "a"
        }

        test("mehrere Profile ohne Standard verlangen --profil") {
            shouldThrow<SettingsException> {
                settings("a" to profile("DL" to rechts), "b" to profile("DL" to rechts)).select(null, null)
            }.message shouldContain "--profil"
        }

        test("ein unbekanntes Profil nennt die vorhandenen") {
            shouldThrow<SettingsException> {
                settings("a" to profile("DL" to rechts)).select("z", null)
            }.message shouldContain "vorhanden: a"
        }

        test("das Standardformat geht vor dem einzigen eingemessenen") {
            val selection =
                settings("a" to profile("DL" to rechts, "C6" to rechts), defaultFormat = "C6").select(null, null)

            selection.placement.format.name shouldBe "C6"
        }

        test("--kuvert unterscheidet nicht nach Groß- und Kleinschreibung") {
            settings("a" to profile("C6/5" to rechts))
                .select(null, "c6/5")
                .placement.format.name shouldBe "C6/5"
        }

        test("ein nicht eingemessenes Format ist ein Fehler") {
            shouldThrow<SettingsException> {
                settings("a" to profile("DL" to rechts)).select(null, "C5")
            }.message shouldContain "C5 ist im Druckerprofil „a“ nicht eingemessen"
        }

        test("mehrere eingemessene Formate ohne Standard verlangen --kuvert") {
            shouldThrow<SettingsException> {
                settings("a" to profile("DL" to rechts, "C6" to rechts)).select(null, null)
            }.message shouldContain "--kuvert"
        }

        test("ein Profil ohne eingemessenes Format ist ein Fehler") {
            shouldThrow<SettingsException> { settings("a" to profile()).select(null, null) }.message shouldContain
                "noch kein Kuvertformat"
        }

        test("ein unbekanntes Format nennt die bekannten") {
            shouldThrow<SettingsException> {
                settings("a" to profile("DL" to rechts)).select(null, "A4")
            }.message shouldContain "DL, C6, C6/5, C5, B6"
        }
    }
})
