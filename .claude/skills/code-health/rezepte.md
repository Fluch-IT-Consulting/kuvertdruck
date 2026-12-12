# Rezeptbuch

Was ein Umbau nach Code Health in dieser Codebasis gelehrt hat. Ein Eintrag
nennt:

- **Befund** in der Benennung von CodeScene, wie ihn `code_health_review`
  meldet
- **Bedingungen**: woran man erkennt, dass er greift
- **Grenzen**: wo er nicht greift oder was er nicht schafft
- **Mechanismus**: wie der Umbau geht
- **Beleg**: Issue oder Pull Request, Datei, Wert vorher und nachher

Neue Einträge kommen mit dem Pull Request des Umbaus, der sie gefunden hat.

Noch leer. Bis eigene Einträge da sind, lohnt ein Blick ins Rezeptbuch des
Rechnungsgenerators, das aus derselben Arbeitsweise stammt:
<https://github.com/Fluch-IT-Consulting/rechnungsgenerator/blob/main/.claude/skills/code-health/rezepte.md>.
Ein Rezept von dort gilt hier erst, wenn es hier gegriffen hat und mit Beleg
eingetragen ist.

## Rezepte

### Adapter an eine fremde Schnittstelle in eine eigene Datei

- **Befund**: Excess Number of Function Arguments und Primitive Obsession in
  einer Datei, die neben eigener Logik eine Klasse enthält, die Methoden einer
  Bibliothek überschreibt.
- **Bedingungen**: Die Argumente stammen aus Signaturen, die die Bibliothek
  vorgibt (`override fun curveTo(x1: Float, …)`), und die eigene Logik der
  Datei hat sie nicht.
- **Grenzen**: Der Befund verschwindet nicht, er zieht mit dem Adapter um.
  Die neue Datei steht unter „Bleibende Befunde“.
- **Mechanismus**: Die Klasse unverändert verschieben, Sichtbarkeit von
  `private` auf `internal`.
- **Beleg**: #4, `bogen/Schnittmarken.kt` 9.38 → 10.0; der Adapter
  `bogen/StrokedLines.kt` steht danach bei 9.38.

### Koordinaten als Punkt, Schrift als Stil

- **Befund**: Excess Number of Function Arguments (`text(u, v, size, text,
  font)`, 5) und Primitive Obsession in einer Klasse, die zeichnet.
- **Bedingungen**: Eigene Zeichenfunktionen nehmen Koordinaten paarweise als
  `Double` und Schriftgröße und Schnitt einzeln.
- **Grenzen**: Wirkt nur, wo die Signaturen die eigenen sind; bei Methoden,
  die eine Bibliothek vorgibt, siehe „Bleibende Befunde“.
- **Mechanismus**: `Point2D` statt `u, v`, eine kleine Klasse `TextStyle(font,
  size)` mit benannten Konstanten; die Ecken eines Rechtecks als Liste von
  Punkten, gezeichnet als ein geschlossener Pfad.
- **Beleg**: #9, `druckseite/Testseite.kt` 9.38 → 10.0. #28, im Testcode
  `druckseite/TestseiteTest.kt` 9.68 → 10.0: Helfer nehmen `Pair<Double,
  Double>` statt `u, v`, ein Schritt.

### Prüfung in den Eintrag, fehlende Angaben einzeln abfangen

- **Befund**: Complex Method (`ownFormat`, cc = 11) mit Complex Conditional
  (`a == null || b == null || c == null`, dazu eine Kette von Bereichsprüfungen).
- **Bedingungen**: Eine Funktion baut aus einem Eintrag der Einstellungen ein
  Fachobjekt und prüft dabei Vollständigkeit und Wertebereiche zugleich.
- **Grenzen**: Die Bereichsprüfung im `init` des serialisierbaren Eintrags
  greift schon beim Lesen der Datei; Tests, die den Eintrag von Hand bauen,
  sehen dann `IllegalArgumentException` statt der Meldung des Katalogs.
- **Mechanismus**: Wertebereiche als `require` in den `init` des Eintrags, wie
  beim Versatz; jede fehlende Angabe mit `?: incomplete(name)`, einer Funktion,
  die `Nothing` liefert.
- **Beleg**: #11, `settings/Formats.kt` 8.81 → 10.0.

### Ein Zweig weniger statt eines Helfers, wenn die Argumente vorgegeben sind

- **Befund**: Complex Method knapp an der Schwelle (`withNewProfile`, cc = 9)
  in einer Datei, deren Funktionen überwiegend `String` nehmen.
- **Bedingungen**: Ein Issue gibt die rohen Werte als Argumente vor, und ein
  Zweig der Funktion kann nie greifen, etwa der Elvis auf die Meldung einer
  `IllegalArgumentException` aus `require`, die immer eine trägt.
- **Grenzen**: Nur, wo der Zweig wirklich tot ist; sonst ändert sich das
  Verhalten. Ein herausgezogener Helfer wäre hier eine Messfalle, siehe dort.
- **Mechanismus**: `e.message ?: "…"` wird `e.message.orEmpty()`.
- **Beleg**: #22, `settings/Profiles.kt` 9.68 → 10.0.

## Bleibende Befunde

### Überschreibungen von PDFBox' `PDFGraphicsStreamEngine`

- **Befund**: Excess Number of Function Arguments (`curveTo`, 6) und
  Primitive Obsession (68 %).
- **Bedingungen**: Eine Klasse leitet von `PDFGraphicsStreamEngine` ab; jede
  ihrer Pflichtmethoden nimmt `Float` oder `Int`.
- **Grenzen**: Die Signaturen gibt PDFBox vor; eine eigene Abstraktion davor
  wäre eine zweite Schicht mit denselben Argumenten.
- **Beleg**: #4, `bogen/StrokedLines.kt` 9.38.

## Messfallen

### Ein Helfer kippt das Verhältnis der primitiven Argumente

- **Befund**: Primitive Obsession und String Heavy Function Arguments tauchen
  auf, nachdem ein Schritt eine Complex Method behoben hat.
- **Bedingungen**: Die Datei liegt mit ihrem Anteil an `String`-Argumenten
  knapp unter der Schwelle, und der Schritt zieht einen Teil der Funktion in
  einen Helfer. Nimmt der Helfer selbst `String`, steigt der Anteil; nimmt er
  ein Lambda, sinkt die Zahl der Funktionen ohne `String` nicht genug.
- **Grenzen**: Gemessen an einer Datei mit sieben Funktionen; bei mehr
  Funktionen fällt ein Helfer weniger ins Gewicht.
- **Beleg**: #22, `settings/Profiles.kt` 9.68 (Complex Method) → 9.38 mit
  einem Helfer über drei `String` → 9.68 (String Heavy) mit einem Helfer über
  ein Lambda. Gegriffen hat „Ein Zweig weniger statt eines Helfers“.

### Primitive Obsession erscheint, obwohl der Anteil sinkt

- **Befund**: Primitive Obsession als „introduced“, obwohl `value-before` schon
  über der Schwelle von 30 % lag und der neue Anteil darunter ist.
- **Bedingungen**: Eine Datei mit wenigen Funktionen bekommt mehrere neue. Unter
  einer Mindestzahl von Funktionen meldet CodeScene den Anteil offenbar nicht;
  mit den neuen ist sie erreicht, und der alte Anteil zählt mit.
- **Grenzen**: Die Mindestzahl ist nicht gemessen, nur ihre Wirkung.
- **Beleg**: #28, `druckseite/TestseiteTest.kt` 10.0 → 9.68 bei 54,5 % → 52,2 %;
  behoben mit „Koordinaten als Punkt“.

## Fehlschläge
