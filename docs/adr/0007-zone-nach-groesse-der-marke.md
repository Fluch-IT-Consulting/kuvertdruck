# Die Größe der Marke bestimmt ihre Zone

Passt eine Marke in die Frankierzone (74 × 40 mm), ist sie eine Marke ohne
Anschrift und sitzt in der Frankierzone, auf jedem Kuvertformat 10 mm von
rechts und 5 mm von oben. Jede andere ist eine Marke mit Anschrift und sitzt
in der Lesezone an der Markenlage ihres Kuvertformats. Verglichen wird die
Größe des Rechtecks durch die Schnittmarken mit der Größe der Frankierzone,
nicht die gesetzte Lage: Eine 40 × 35,1 mm große Marke reicht an 5 mm von oben
rechnerisch 0,1 mm über die Frankierzone, ihr beschnittener Inhalt nicht.

Die Lage in der Frankierzone folgt dem Druckbereich der Frankier-API für
Formate ohne Anschrift (`docs/recherche/markenlage.md`, 3.2). Sie ist fest,
weil die Post die Frankierzone von der rechten oberen Ecke aus misst, gleich
für jedes Kuvertformat. Die Option `--zone` überschreibt die Zone für einen
Aufruf (#31).

## Verworfen

- **Die Art am Empfänger erkennen (ADR-0004).** Auf einer Marke ohne
  Anschrift liegt die größte Lücke zwischen Datumszeile und Codezeilen, und
  die Regel liest die Codezeilen als Empfänger.
- **Eine Liste bekannter Größen** (90 × 47 und 40 × 35 mm). Sie braucht eine
  Antwort für jede andere Größe, und die Post liefert Marken in mehreren
  Bogenformaten. Ob eine Marke in die Frankierzone passt, lässt sich für jede
  Größe sagen.
