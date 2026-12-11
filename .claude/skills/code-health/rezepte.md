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

## Fehlschläge
