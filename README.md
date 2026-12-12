# Kuvertdruck

Druckt Internetmarken der Deutschen Post direkt auf Kuverts.

Wer bei der Deutschen Post Internetmarken kauft, bekommt sie als PDF: einen
A4-Bogen mit einer oder mehreren Marken. Von dort muss jede Marke nur noch aufs
Kuvert, und der Umweg über Etiketten ist dafür zu aufwendig. Bisher hieß das zum
Beispiel für mich: einen Screenshot der Marke machen, ihn in einem
OpenOffice-Dokument an die passende Stelle setzen und das Dokument auf das
Kuvert drucken – für jede Marke von Hand.

Kuvertdruck nimmt diese Handarbeit ab. Es erkennt die Marken im PDF der Post
selbst und setzt jede auf eine eigene A4-Seite, genau dorthin, wo ein mittig
eingezogenes Kuvert im Drucker liegt. Diese Seiten gehen direkt an den Drucker
oder in ein neues PDF, das sich wie jedes andere drucken lässt – ohne Etikett,
ohne Schere und ohne Screenshot.

## Installation

Über Homebrew, aus dem Tap
[Fluch-IT-Consulting/homebrew-tap](https://github.com/Fluch-IT-Consulting/homebrew-tap):

```bash
brew install fluch-it-consulting/tap/kuvertdruck
```

Eine neue Fassung kommt mit `brew upgrade`.

Zum Laufen braucht es ein JDK 21 oder neuer, über `JAVA_HOME` oder, ohne sie,
im PATH; die Formel bringt keins mit. Das `openjdk` von Homebrew ist nicht
verlinkt, nach `brew install openjdk` macht es erst dieser Schritt aus seinen
Hinweisen für macOS sichtbar:

```bash
sudo ln -sfn "$(brew --prefix)/opt/openjdk/libexec/openjdk.jdk" /Library/Java/JavaVirtualMachines/openjdk.jdk
```

Auf Intel-Macs und auf macOS 14 baut Homebrew `openjdk` aus dem Quelltext;
dort ist ein fertiges JDK, etwa von [Temurin](https://adoptium.net/), der
schnellere Weg.

Gedruckt wird über CUPS: unter macOS vorhanden, unter Linux das Paket `cups`.

## Einrichten

Einmal je Drucker ein Druckerprofil anlegen und je Kuvertformat einmessen. Den
Namen des Druckers nennt `lpstat -p`.

```bash
kuvertdruck profil neu buero --drucker HP_LaserJet
kuvertdruck profil format buero DL --einzug rechts
kuvertdruck testseite --kuvert DL
kuvertdruck einmessen --kuvert DL --links 9,5 --rechts 10,5 --oben 10 --unten 10
```

- `--fach` und `--papiersorte` sind die CUPS-Optionen InputSlot und MediaType
  des Druckers, ohne Angabe `Tray1` und `Envelope`; welche es gibt, nennt
  `lpoptions -p <drucker> -l`.
- `--einzug` sagt, welche Kante des Kuverts, auf seine Vorderseite gesehen,
  zuerst in den Drucker geht: `links`, `rechts`, `oben` oder `unten`.
- `testseite` druckt einen Rahmen genau 10 mm innerhalb der Kuvertkanten. Mit
  dem Lineal die vier Abstände vom Rahmen zu den Kanten messen und an
  `einmessen` geben; es rechnet daraus den Versatz und speichert ihn. Danach
  eine neue Testseite drucken, bis alle vier Abstände 10 mm sind.
- `testseite --umriss` druckt zusätzlich den Umriss des Kuverts, für einen
  ersten Probedruck auf Normalpapier.
- `profil liste`, `profil zeige`, `profil standard` und `profil loesche`
  verwalten die Profile; das erste ist das Standardprofil.

## Marken drucken

```bash
kuvertdruck drucke marke.pdf                  # jede Marke auf ein Kuvert
kuvertdruck drucke marke.pdf --nr 2           # nur die zweite
kuvertdruck drucke marke.pdf --zone=lesezone  # jede Marke in die Lesezone
kuvertdruck erzeuge marke.pdf                 # nur die Datei marke.kuvert.pdf
kuvertdruck erzeuge marke.pdf --zeigen        # und im Betrachter öffnen
```

Die Marken zählen in der Reihenfolge, in der die Post den Bogen füllt: Zeile
für Zeile von oben nach unten, in der Zeile von links nach rechts.

Wohin eine Marke kommt, sagt ihre Größe. Eine Marke mit Anschrift trägt Absender
und Empfänger und sitzt in der Lesezone, dort, wo die Post die Anschrift liest,
an der Markenlage des Kuvertformats. Eine Marke ohne Anschrift trägt nur die
Frankierung; sie ist so klein, dass sie in die Frankierzone oben rechts passt
(74 × 40 mm), und sitzt dort, auf jedem Kuvertformat 10 mm von rechts und 5 mm
von oben. Die Anschrift schreibt man dann selbst darunter. Ein Bogen darf beide
Arten mischen.

`--zone=frankierzone` oder `--zone=lesezone` setzt alle Marken des Aufrufs in
diese Zone, mit `--nr` nur die gewählte. Passt eine Marke dort nicht aufs
Kuvert, entsteht keine Druckseite.

Zu jeder Druckseite nennt Kuvertdruck den Empfänger, damit klar ist, welches
Kuvert gerade dran ist. Bei einer Marke ohne Anschrift steht dort „Marke ohne
Anschrift“. Lässt sich der Empfänger einer Marke mit Anschrift nicht lesen,
steht dort „(Empfänger nicht erkannt)“, und die Druckseite entsteht trotzdem.

`drucke` gibt den Auftrag mit festen Optionen an CUPS (`lp`), damit kein
Treiber die Seite skaliert oder verschiebt. Das geht unter macOS und Linux.

### Über den Druckdialog drucken

`erzeuge --zeigen` öffnet die Druckseiten unter macOS in der Vorschau, unter
Linux im Standardbetrachter – etwa um auf einem anderen Drucker oder mit
mehreren Kopien zu drucken. Damit die eingemessene Lage stimmt, im Druckdialog:

- **Papierformat: A4**
- **Skalieren: 100 %**, nicht „Einpassen“
- **Beidseitig: aus**
- **Papierzufuhr** und **Papiersorte** wie im Druckerprofil. Der Dialog zeigt
  sie mit den Namen des Treibers; `lpoptions -p <drucker> -l` stellt sie den
  Werten aus dem Profil gegenüber.

`erzeuge --zeigen` nennt das auf stderr noch einmal, dazu, wie das Kuvert
einzulegen ist.

Unter macOS lässt sich das als Druckvorgabe speichern: im Druckdialog die
Einstellungen wählen, dann unter **Voreinstellungen** „Aktuelle Einstellungen
als Voreinstellung sichern …“ und ihr den Namen **Kuvert** geben. Beim nächsten
Mal genügt es, die Voreinstellung „Kuvert“ zu wählen.

## Einstellungen

Profile, eingemessene und eigene Kuvertformate stehen in
`~/.config/kuvertdruck/kuvertdruck.yaml`, oder in
`$XDG_CONFIG_HOME/kuvertdruck/kuvertdruck.yaml`, wenn die Variable einen
absoluten Pfad nennt. Die Kommandos schreiben die Datei; von Hand geändert
werden kann sie auch, die Kommandos behalten dann die Werte, aber weder
Kommentare noch ausgeschriebene Vorgaben.

```yaml
standardprofil: buero
standardformat: DL
profile:
  buero:
    drucker: HP_LaserJet
    fach: Tray1
    papiersorte: Envelope
    formate:
      DL:
        einzug: rechts
        versatz-x: -0.5
```

Ohne `--profil` gilt das Standardprofil, ohne `--kuvert` das Standardformat
(`standardformat`, nur von Hand gesetzt), sonst das einzige eingemessene Format
des Profils.

### Eigene Kuvertformate

`kuvertdruck formate` nennt die eingebauten Kuvertformate DL, C6, C6/5, C5 und
B6 mit Maßen und der Markenlage in der Lesezone, dazu die Markenlage in der
Frankierzone, die für jedes Kuvertformat gleich ist. Eigene Kuvertformate stehen
mit Namen in den Einstellungen; unter dem Namen eines eingebauten lässt sich
dessen Markenlage in der Lesezone überschreiben. Die Markenlage misst in
Leserichtung vom rechten und vom oberen Rand des Kuverts.

```yaml
formate:
  Karte:
    breite: 180
    hoehe: 120
    markenlage:
      rechts: 20
      oben: 53
  DL:
    markenlage:
      rechts: 20
      oben: 40
```

Danach lässt sich `Karte` wie jedes andere Format mit `profil format`
eintragen und einmessen.

## Bauen

```bash
./gradlew build
./gradlew installDist   # Kommando nach build/install/kuvertdruck/bin/
```

Voraussetzung ist ein JDK 21 oder neuer.

## Lizenz

Apache License 2.0, siehe [LICENSE](LICENSE) und [NOTICE](NOTICE).
