# Die Naht zu Drucker und Betrachter ist der Prozessaufruf

Kuvertdruck spricht mit CUPS (`lp`, `lpstat`) und mit dem Betrachter des Systems
nur über Prozessaufrufe. Tests ersetzen genau diese Aufrufe: `CommandRunner` hat
zwei Adapter, `SystemCommandRunner` im Programm und `RecordingRunner` in den
Tests. Darüber liegt keine weitere Naht. `Cups` und `Viewer` setzen auf
`CommandRunner` auf, und `Environment` reicht nur den `runner` herein. Was ein
Kommando gedruckt hat, liest ein Test aus dem Aufruf von `lp` heraus.

## Verworfen

- **Ein eigener Port „Drucker“ in `Environment`**, dessen Fake die Druckaufträge
  festhält. Er liegt nahe, weil die Kommando-Tests sonst die Argumente von `lp`
  zerlegen. Aber `Viewer` und `Cups.requirePrinter` bräuchten den `runner`
  weiterhin, und die zweite Naht läge nur als Schicht über der ersten, ohne
  Verhalten zu verbergen. Außerdem wären die festen Optionen aus ADR-0002 dann
  in keinem Kommando-Test mehr zu sehen. Was die Tests bequemer macht, leistet
  ein Test-Helfer, der beim Aufruf von `lp` das übergebene PDF liest.
- **Der Betrachter als zweiter Adapter von „Druckseiten ausgeben“ neben CUPS.**
  Bei `erzeuge` ist die Datei das Ergebnis; `--zeigen` öffnet sie nur
  zusätzlich, und gedruckt wird erst im Druckdialog des Betrachters. Eine
  gemeinsame Schnittstelle würde zwei verschiedene Dinge gleich behandeln.
