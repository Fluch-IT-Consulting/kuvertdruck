# Marken werden über ihre Schnittmarken erkannt

Eine Marke ist das Rechteck, das vier Schnittmarken aufspannen. Eine
Schnittmarke ist ein Kreuz aus einer waagerechten und einer senkrechten
gestrichenen Linie, die sich in ihrer Mitte treffen.

Aus den Kreuzen werden Marken so gebildet:

- Kreuze werden mit einer Toleranz zu Zeilen und Spalten zusammengefasst, nicht
  über gerundete Koordinaten – sonst trennt eine Rundungsgrenze zwei Kreuze
  derselben Zeile.
- Eine Kante einer Marke reicht nur bis zum **unmittelbar benachbarten** Kreuz.
  Liegen zwei Marken mit einer schmalen Lücke nebeneinander, spannen das rechte
  Kreuz der linken und das linke Kreuz der rechten Marke sonst eine erfundene
  dritte Marke auf.

Die Marke wird als Vektorgrafik 1:1 übernommen und innerhalb der Schnittmarken
beschnitten, sodass von den Kreuzen nichts auf das Kuvert kommt.

## Verworfen

- **Feste Koordinaten je Bogenformat.** Die Schnittmarken trägt jede Marke
  selbst; feste Koordinaten müssten für jedes Format der Post nachgezogen
  werden.
