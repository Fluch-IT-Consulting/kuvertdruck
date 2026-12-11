# Gedruckt wird über CUPS mit festen Optionen

Kuvertdruck gibt die erzeugte PDF-Datei mit `lp` an CUPS und setzt dabei immer
`media=A4`, das Fach und die Papiersorte aus dem Druckerprofil,
`sides=one-sided` und `print-scaling=none`. Keine dieser Optionen bleibt dem
Druckertreiber überlassen: Jede Skalierung oder Zentrierung durch den Treiber
verschiebt die Marke gegenüber dem eingemessenen Versatz.

## Verworfen

- **Javas `PrinterJob`.** Er zeichnet die Seite über Java2D neu; dabei
  verrutscht sie um die Druckränder des Geräts, und die eingemessene Lage
  stimmt nicht mehr. Die Folge ist, dass Kuvertdruck nur dort direkt druckt,
  wo es CUPS gibt (macOS, Linux).
