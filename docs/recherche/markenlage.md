# Recherche: Markenlage der Marke auf dem Kuvert

Stand der Recherche: 11.12.2026. Begriffe wie in `CONTEXT.md`: Die **Marke** ist
der ganze 90 × 47 mm große Block zwischen den vier Schnittmarken (Absenderzeile,
Frankierung mit Matrixcode, Empfänger). Die **Markenlage** ist der Abstand der
Marke vom rechten und vom oberen Rand des Kuverts, in Leserichtung.

Belegt wird nur mit Dokumenten der Deutschen Post. Fremde Quellen tauchen nur
als Wegweiser auf und sind als solche gekennzeichnet. Die Nummern in eckigen
Klammern verweisen auf die Quellenliste am Ende.

## 1. Kurzfassung

- Die Post teilt die Aufschriftseite in feste Zonen ein, und zwar für alle
  Kuvertformate gleich, gemessen von den Rändern des Kuverts [1, S. 28–34,
  42–50]:
  - **Frankierzone**: rechts oben, 74 mm breit und 40 mm hoch.
  - **Absenderzone**: links oben, 40 mm hoch, endet 74 mm vor dem rechten Rand.
  - **Lesezone** für die Aufschrift: mindestens 40 mm vom oberen Rand und
    mindestens 15 mm von den übrigen Rändern entfernt.
  - **Codierzone**: unten rechts, 150 mm lang und 15 mm hoch, ganz frei. Sie
    ist nur für das Basisformat Standard Pflicht.
- Eine Frankierung darf in der Frankierzone stehen **oder innerhalb der
  Aufschrift** [1, S. 28, 32]. Für die Internetmarke mit Anschrift sagt die
  FAQ der Post, dass Frankiervermerk und Empfängeradresse immer zusammen im
  Bereich des Adressfeldes stehen [3]. Die ganze Marke gehört also in die
  Lesezone und nicht in die Frankierzone.
- Ein Maß „Marke mit Anschrift auf Kuvert X“ veröffentlicht die Post in keinem
  lesbaren Dokument. Nur ihre Frankier-API liefert je Umschlagformat einen
  Druckbereich, und an die API-Daten kam ich nur über Kopien in
  Open-Source-Clients (Wegweiser, siehe 3.2). Danach ist der Bereich für alle
  fünf eingebauten Kuvertformate 90 × 55 mm groß und liegt **20 mm vom rechten
  und 20 mm vom unteren Rand**.
- Daraus folgt der Vorschlag: **rechts 20 mm, oben = Kuverthöhe − 67 mm**. Das
  ergibt DL 43, C6 47, C6/5 47, C5 95 und B6 58 mm. Diese Lage hält bei allen
  fünf Formaten Lesezone, Codierzone und freie Frankierzone mit Reserve ein.
  Die bisherigen 15 mm / 15 mm verletzen die Lesezone: Empfänger und
  Absenderzeile lägen im 40-mm-Streifen oben.
- Für Auslandssendungen gelten dieselben Zonen und Maße [5, S. 21–23].

## 2. Belegte Aussagen je Frage

### 2.1 Frankierzone und Lesezone nach Basisformat

Basisformate national nach [1, S. 12], Länge × Breite:

| Basisformat | Maße | Dicke | Gewicht |
|---|---|---|---|
| Standard | 140–235 × 90–125 mm | bis 5 mm | bis 20 g |
| Kompakt | 100–235 × 70–125 mm | bis 10 mm | bis 50 g |
| Groß | 100–353 × 70–250 mm | bis 20 mm | bis 500 g |
| Maxi | 100–353 × 70–250 mm | bis 50 mm | bis 1.000 g |

Standard und Kompakt müssen rechteckig sein, mit einer Länge von mindestens dem
1,4-Fachen der Breite [1, S. 11].

Zuordnung der eingebauten Kuvertformate (Formatmaße aus [4, S. 134]):

- DL (220 × 110), C6 (162 × 114), C6/5 (229 × 114) und B6 (176 × 125) passen
  in Standard oder Kompakt. Welches gilt, entscheiden Dicke und Gewicht.
  - Seitenverhältnisse: DL 2,0; C6 1,42; C6/5 2,01; B6 1,408.
- C5 (229 × 162) ist breiter als 125 mm und damit immer mindestens Groß.

**Standard und Kompakt** [1, Kap. 3, S. 28–34]:

- Die Aufschriftseite ist in Lesezone, Frankierzone, Absenderzone und
  Codierzone gegliedert. Diese Einteilung gilt **mit Ausnahme der Codierzone**
  auch für Kompakt (S. 28).
- **Frankierzone**: in der rechten oberen Ecke, ab dem rechten Rand 74 mm lang
  und ab dem oberen Rand 40 mm breit (S. 32).
  - Sie ist nur für Frankierung, postalische Vermerke und Servicehinweise der
    Post da.
  - Andere alphanumerische Angaben, Grafiken und Codes sind dort unzulässig.
- **Lesezone, Sendung ohne Fenster** (S. 29):
  - Die Aufschrift muss vollständig in der Lesezone liegen, also mindestens
    40 mm vom oberen Rand und mindestens 15 mm von den übrigen Rändern.
  - Rund um die Aufschrift gilt eine weiße oder hellfarbige Ruhezone von
    20 mm.
  - Andere alphanumerische Angaben sind nur links und oberhalb der Aufschrift
    erlaubt, mit mindestens 20 mm Abstand.
  - Abb. 20 zeigt die Bemaßung 74 mm / 40 mm / 15 mm / 150 mm.
- **Absenderzone**: links oben, 40 mm breit, endet 74 mm vor dem rechten Rand
  (S. 34).
- **Codierzone**: rechte untere Ecke, ab dem rechten Rand 150 mm lang und ab
  dem unteren Rand 15 mm breit (S. 34).
  - Ist die Sendung kürzer als 150 mm, reicht sie über die ganze Länge.
  - Sie muss frei von jeglichen Angaben sein, auch von Etiketten, und weiß
    oder pastellfarben.

**Groß und Maxi** [1, Kap. 5, S. 42–50]:

- Lese-, Frankier- und Absenderzone sind bindend. Eine Codierzone gibt es
  nicht (S. 42).
- Frankierzone und Absenderzone haben dieselben Maße wie bei Standard und
  Kompakt (S. 48, 50).
- Im Querformat soll die Aufschrift in der rechten Sendungshälfte liegen,
  mindestens 40 mm vom oberen Rand und mindestens 15 mm von den übrigen
  Rändern, mit 20 mm Ruhezone (S. 43).

**Gelten die Zonen je Kuvertformat?** Nein, sie hängen nicht vom Kuvertformat
ab. Sie sind feste Abstände zu den Rändern der Sendung. Nur bei Sendungen unter
150 mm Länge (hier C6) reicht die Codierzone über die ganze Länge.

Bestätigungen aus weiteren Quellen:

- „Leistungen und Preise“ verlangt für alle Briefsendungen den Leitfaden [4,
  S. 134]. Auf S. 27 nennt es die freie Codierzone von 150 × 15 mm als
  Bedingung der Automationsfähigkeit.
- Die Hilfeseite „Briefumschlag richtig beschriften“ nennt für die Anschrift
  mindestens 15 mm zum linken, rechten und unteren Rand und mindestens 40 mm
  zum oberen Rand [7].

### 2.2 Vorgaben für die Internetmarke mit Anschrift

- **Lage**: Laut FAQ der Internetmarke stehen bei Frankierungen mit
  Empfängeradresse Frankiervermerk und Empfängeradresse immer gemeinsam im
  Bereich des Adressfeldes [3]. Allgemein, ohne den Fall mit Anschrift
  auszunehmen, sagt dieselbe Seite, die Marke komme wie eine Briefmarke in die
  obere rechte Ecke [3]; die speziellere Aussage zum Adressfeld geht vor.
- **Frankierung innerhalb der Aufschrift ist zulässig**: Frankiervermerke
  gehören in die Frankierzone oder innerhalb der Aufschrift [1, S. 28, 32].
  - Bei Frankierarten, bei denen die Frankierzone frei bleiben darf (Beispiel
    der Post: DV-Freimachung), darf die Frankierzone frei bleiben oder
    gestaltet werden [1, S. 33].
  - Die Internetmarke mit Anschrift nennt der Leitfaden dabei nicht
    ausdrücklich. Die Zuordnung zu diesem Fall stützt sich auf die FAQ [3].
- **Aufbau des Blocks**: Die Marke entspricht dem, was der Leitfaden als
  Aufschrift beschreibt [1, S. 21]: Anschrift plus Zusatz- und Vermerkzone
  direkt darüber.
  - Die Zusatz- und Vermerkzone darf eine einzeilige Absenderangabe in deutlich
    kleinerer Schrift und zugelassene Frankiervermerke tragen.
  - Die ganze Aufschrift darf höchstens 100 mm lang sein. Die Marke ist 90 mm
    breit.
- **Matrixcode**: Er muss in der korrekten Größe gedruckt werden, weder
  vergrößert noch verkleinert, auf weißem oder pastellfarbenem Grund und mit
  gutem Kontrast [1, S. 23, 33].
  - Die FAQ verlangt beim Druck des PDFs die Seitenanpassung „Keine“ bzw.
    „Tatsächliche Größe“ [2].
  - Die AGB schließen manipulierte oder veränderte Internetmarken aus und
    verlangen einen Drucker mit mindestens 300 dpi [6, Ziff. 4 und 5].
- **Positionen je Umschlagformat in der Druckoption der Post**:
  - Die Anwendung bietet für Internetmarken mit Empfängeranschrift die
    Umschlagformate B4, B5, B6, C4, C5, C6, C65 und DIN lang an [8, S. 6].
  - Maße oder Lagen nennt dieses Dokument nicht, ebenso keine der gelesenen
    FAQ-Seiten [2, 3, 9, 10].
  - Die Lagen stecken nur in den Formatdaten der Frankier-API; siehe 3.2.

### 2.3 Mindestabstände

| Vorgabe | Wert | Quelle |
|---|---|---|
| Aufschrift zum oberen Rand | ≥ 40 mm | [1, S. 29, 43]; [7] |
| Aufschrift zu linkem, rechtem, unterem Rand | ≥ 15 mm | [1, S. 29, 43]; [7] |
| Codierzone, nur Standard | 150 × 15 mm unten rechts, ganz frei | [1, S. 34]; [4, S. 27] |
| Frankierzone | 74 × 40 mm oben rechts | [1, S. 32, 48] |
| Ruhezone um die Aufschrift | 20 mm, weiß oder hellfarbig | [1, S. 29, 43] |
| Andere Angaben zur Aufschrift | ≥ 20 mm, nur links und oberhalb | [1, S. 29] |
| Heller Hintergrund um die Aufschrift | 3 mm umlaufend | [1, S. 28, 43] |
| Ruhezone um einen Frankiervermerk in der Frankierzone | 5 mm | [1, S. 33] |
| Länge der Aufschrift | ≤ 100 mm | [1, S. 21]; [5, S. 22] |

Eine eigene „Leerzone“ neben der Codierzone kennen die Dokumente nicht. Gemeint
ist die Codierzone, auf die die Post den Zielcode (Leitcodierung) druckt [1,
S. 34].

### 2.4 Auslandssendungen

Die Broschüre „Internationaler Briefversand“ (gültig seit 01.09.2026) [5]
übernimmt die Zonen unverändert:

- Frankierzone rechts oben, 74 mm lang und 40 mm breit [5, S. 21–22].
  - Postwertzeichen und Frankierabdrucke gehören dorthin. Ausgenommen sind
    Frankierarten, die auch im Bereich der Aufschrift abgebildet werden können
    [5, S. 22].
- Lesezone mit mindestens 15 mm Abstand zum linken und rechten Rand und
  längster Zeile höchstens 100 mm [5, S. 22].
  - Die Grafik dort zeigt die Lesezone unterhalb der 40-mm-Frankierzone.
- Codierzone 150 × 15 mm unten rechts, nicht zu beschriften [5, S. 9, 21, 22].
- Groß und Maxi: dieselbe Einteilung, Ruhezone mindestens 20 mm [5, S. 23].
- Anschrift [1, S. 18]; [5, S. 20]:
  - Bestimmungsort in Großbuchstaben.
  - Das Bestimmungsland steht in Großbuchstaben als letzte Zeile, auf Deutsch,
    Französisch oder Englisch.
  - Keine Länderkennzeichen.
- Nur eine deutsche Absenderangabe [5, S. 20].
- Die Kennzeichnung „PRIORITY/Prioritaire/Luftpost“ wird empfohlen [5, S. 20]
  und gehört links oben auf die Aufschriftseite [4, S. 139].
- Die Internetmarke gibt es auch für Briefe und Postkarten ins Ausland [9].
  Eigene Lagevorgaben für die internationale Marke mit Anschrift fand ich
  nicht.

Für die Markenlage folgt daraus nichts anderes als national.

## 3. Abgeleitete Standardwerte

### 3.1 Zulässiger Bereich nach dem Leitfaden

Die Marke ist 90 × 47 mm groß. Die Kanten des Blocks werden konservativ als
Kanten der Aufschrift genommen. Mit Kuvertbreite B und Kuverthöhe H muss gelten:

- **oben** ≥ 40 mm (Lesezone) und **oben** ≤ H − 47 − 15 (Lesezone unten und
  Codierzone)
- **rechts** ≥ 15 mm und **rechts** ≤ B − 90 − 15

Damit liegen Frankierzone und Absenderzone automatisch frei, weil beide
höchstens 40 mm tief reichen.

Lage der Inhalte im Block, vermessen in `PostGeometry` an Probedrucken
(`src/test/.../bogen/TestBogen.kt`):

- Absenderzeile: Grundlinie bei 5,6 mm.
- Frankierung: etwa 9–23 mm. Der Matrixcode liegt 62,2–73,2 mm vom linken und
  11,5–22,5 mm vom oberen Rand des Blocks.
- Empfänger: Grundlinien 26,9–37,5 mm.
- Unten bleiben etwa 8 mm leer, oben etwa 3–4 mm über der Absenderzeile.

Diese Ränder im Block sind zusätzliche Reserve.

### 3.2 Was die Frankier-API der Post für ihre Umschlagformate angibt

Die Frankier-API der Post liefert jedes Druckformat mit `pageLayout.margin`,
also den Rändern des Druckbereichs:

- SOAP-Dienst *OneClickForApp V3*, Operation `retrievePageFormats`
  (`https://internetmarke.deutschepost.de/OneClickForAppV3/OneClickForAppServiceV3?wsdl`)
- REST: `/app/catalog?types=PAGE_FORMATS`

Die Primärquelle ist die API selbst, und sie verlangt Zugangsdaten. Gelesen
habe ich die Werte deshalb nur in **zwei Kopien der API-Antwort in
Open-Source-Clients (Wegweiser, kein Beleg)**:

- `raphaelm/python-inema`, Datei `inema/data/formats.json`, Stand 2016
- `jimmyjones865/postpal`, Datei `public/paper-formats.json`, Stand Januar 2026

Beide Kopien stimmen in allen Werten überein.

| Format (API-Name) | ID | mit Anschrift | Rand oben / unten / links / rechts | Druckbereich |
|---|---|---|---|---|
| Brief DIN lang 220 x 110 | 28 | ja | 35 / 20 / 110 / 20 | 90 × 55 |
| Brief C6 114 x 162 | 5 | ja | 39 / 20 / 52 / 20 | 90 × 55 |
| Brief C65 114 x 229 | 19 | ja | 39 / 20 / 119 / 20 | 90 × 55 |
| Brief C5 162 x 229 | 17 | ja | 87 / 20 / 119 / 20 | 90 × 55 |
| Brief B6 125 x 176 | 16 | ja | 50 / 20 / 66 / 20 | 90 × 55 |
| Brief DIN Lang 110 x 220 | 59 | nein | 5 / 70 / 150 / 10 | 60 × 35 |
| Brief C6 114 x 162 | 62 | nein | 5 / 74 / 92 / 10 | 60 × 35 |

Das Muster ist eindeutig:

- Die Marke **ohne** Anschrift sitzt 5 mm von oben und 10 mm von rechts,
  innerhalb der Frankierzone von 74 × 40 mm.
- Die Marke **mit** Anschrift hat bei jedem Format einen 90 × 55 mm großen
  Bereich, 20 mm vom rechten und 20 mm vom unteren Rand. Er liegt also unten
  rechts in der Lesezone.

Das passt zur FAQ [3]. Offen bleibt, wo die 47 mm hohe Marke in dem 55 mm
hohen Bereich steht (siehe 4.).

Nebenbei: Das API-Format „DIN A4 Normalpapier“ teilt A4 in 2 × 5 Plätze zu je
90 × 47 mm. Das ist genau die Größe der Marke. Die Lage des Rasters auf den
Probedrucken weicht von den API-Rändern ab (erste Schnittmarke bei etwa
11,7 mm / 29,1 mm statt 15 / 31 mm). Die API-Werte lassen sich also nicht ohne
Prüfung auf die Bögen übertragen.

### 3.3 Vorschlag

Regel: **rechts 20 mm, oben = H − 67 mm**. Das heißt: unterer Rand der Marke
20 mm über der Unterkante, wie der Druckbereich der API.

| Kuvertformat | B × H (mm) | Basisformat | zulässig oben / rechts (3.1) | **Markenlage rechts / oben** | Prüfung |
|---|---|---|---|---|---|
| DL | 220 × 110 | Standard/Kompakt | 40–48 / 15–115 | **20 / 43** | oben 43 ≥ 40 (3 mm Reserve); unten 20 ≥ 15; links 110; Frankierzone frei; Matrixcode bei 54,5–65,5 mm von oben |
| C6 | 162 × 114 | Standard/Kompakt | 40–52 / 15–57 | **20 / 47** | oben 47; unten 20; links 52; Codierzone (ganze Länge, 15 mm) frei |
| C6/5 | 229 × 114 | Standard/Kompakt | 40–52 / 15–124 | **20 / 47** | wie C6; links 119 |
| C5 | 229 × 162 | Groß | 40–100 / 15–124 | **20 / 95** | rechte Hälfte (linker Markenrand bei 119 mm ≥ 114,5); unten 20; keine Codierzone |
| B6 | 176 × 125 | Standard/Kompakt | 40–63 / 15–71 | **20 / 58** | oben 58; unten 20; links 66 |

Begründung:

1. **Rechts 20 mm**: 5 mm Reserve zur Mindestgrenze der Lesezone von 15 mm.
   Derselbe Wert steht in den Formatdaten der API.
2. **Unten 20 mm**: 5 mm Reserve zur Codierzone und zur 15-mm-Grenze.
   Derselbe Wert steht ebenfalls in den Formatdaten der API.
3. Beim engsten Format **DL** bleiben oben 3 mm Reserve zur 40-mm-Grenze.
   - Steht die Marke oben im API-Bereich (oben 35), läge die Absenderzeile
     etwa 39 mm unter der Oberkante, also im 40-mm-Streifen.
   - Steht sie unten, wie hier vorgeschlagen, hält die Lage den Leitfaden ein.
4. Die Frankierzone bleibt leer. Das ist für Frankierung innerhalb der
   Aufschrift zulässig [1, S. 33] und entspricht der FAQ [3].
5. **Gegenprobe zu den bisherigen 15 / 15 mm**: Die Oberkante der Marke läge
   bei 15 mm.
   - Absenderzeile, Frankierung und erste Empfängerzeile lägen dann im
     40-mm-Streifen, teils in der Frankierzone.
   - Das verletzt Lesezone und Frankierzone [1, S. 29, 32].

Für **eigene Kuvertformate** gilt dieselbe Regel. Sie verlangt mindestens
107 mm Höhe (40 + 47 + 20) und 125 mm Breite (15 + 90 + 20). Unterhalb davon
lässt sich die Marke nicht mehr nach dem Leitfaden platzieren. Bis 102 mm Höhe
reicht es noch, wenn man unten nur 15 mm lässt.

Verworfen:

- **Frankierung in die Frankierzone, Empfänger in die Lesezone legen** (oben
  etwa 16 mm). Die Absenderzeile läge dann in der Frankierzone, und zwischen
  Matrixcode und Empfänger blieben nur etwa 2 mm. Außerdem widerspricht es der
  FAQ [3].
- **Feste Lage „oben 40“** für alle Formate. Das hält den Leitfaden ein, weicht
  aber bei C5 und B6 weit vom Druckbereich der Post ab, ohne dass es dafür
  einen Grund gibt.

## 4. Offene Punkte

1. **Vertikale Lage im 90 × 55-Bereich der Post.** Ob die Post die Marke oben
   oder unten in ihren Druckbereich setzt (DL: oben 35 oder 43), steht in
   keiner gelesenen Quelle. Klären lässt es sich ohne Kauf:
   - im Shop eine Vorschau mit Papierformat „Brief DIN lang“ (und den anderen
     Formaten) erzeugen und ausmessen, oder
   - über die API eine Vorschau-PDF mit `pageFormatId` 28, 5, 19, 17 oder 16
     abrufen.

   Ob die Webanwendung eine solche Vorschau für Umschlagformate anbietet,
   habe ich nicht geprüft.
2. **Beleg für die API-Ränder.** Die Werte in 3.2 stammen aus Kopien Dritter.
   Ein Abruf von `retrievePageFormats` bzw. `/app/catalog?types=PAGE_FORMATS`
   mit eigenem Zugang würde sie belegen.
3. **Toleranz des Druckers.** Bei DL bleiben oben nur 3 mm Reserve. Ob der
   eingemessene Versatz eines Druckers so genau trifft, zeigt erst ein
   Probedruck auf echtem Kuvert.
4. **Internetmarke mit Anschrift ins Ausland.** Die Marke hat vier
   Empfängerzeilen, die Auslandsanschrift braucht zusätzlich die Länderzeile.
   - Ob die Marke dann anders aufgebaut oder höher ist, lässt sich nur an
     einem Probedruck mit erfundener Auslandsanschrift sehen.
   - An der Markenlage ändert das nichts, solange die Marke 90 × 47 mm bleibt.
5. **Fensterkuverts und bedruckte Kuverts** sind nicht betrachtet.
   - Für Fenster gelten eigene Regeln: Aufschrift im Fenster, 10 mm Ruhezone
     um das Fenster [1, S. 31, 45].
   - Ein bedrucktes Kuvert muss die 20-mm-Ruhezone um die Marke hell halten
     [1, S. 29].
6. **Ob die Sortierung die Marke unten rechts annimmt**, belegen nur FAQ und
   API-Daten, nicht der Leitfaden selbst. Eine Probesendung an eine eigene,
   erfundene Testanschrift ist nicht möglich. Eine echte Sendung an sich
   selbst wäre der praktische Beleg.

## 5. Quellen

Alle abgerufen am 11.12.2026.

1. Deutsche Post AG: *Leitfaden Automationsfähige Briefsendungen*, Stand Januar
   2026, Mat.-Nr. 675-201-122. Seiten wie im Dokument gedruckt.
   <https://www.deutschepost.de/dam/dpag/images/P_p/printmailing/downloads/dp-automationsfaehige-briefsendungen-2026.pdf>
2. Deutsche Post: *Häufige Fragen zur INTERNETMARKE – Drucken*, ohne Datum.
   <https://www.deutschepost.de/de/i/internetmarke-porto-drucken/haeufige-fragen/drucken.html>
3. Deutsche Post: *Häufige Fragen zur INTERNETMARKE – Frankieren und
   Ausgabeformate*, ohne Datum.
   <https://www.deutschepost.de/de/i/internetmarke-porto-drucken/haeufige-fragen/frankieren-ausgabeformate.html>
4. Deutsche Post AG: *Leistungen und Preise*, Stand 01.07.2026. Seiten wie im
   Dokument gedruckt (S. 27, 134, 139).
   <https://www.deutschepost.de/dam/jcr:15eb81be-f45b-4111-86de-9cb40328e877/dp-leistungen-und-preise-sw-072026.pdf>
5. Deutsche Post AG: *Internationaler Briefversand: Wichtige Informationen für
   Gestaltung und Einlieferung*, gültig seit 01.09.2026. Seiten wie im Dokument
   gedruckt.
   <https://www.deutschepost.de/dam/jcr:5bd7338f-da09-434e-94e7-46d454ea6103/dp-brief-international-handlingbroschuere-092026.pdf>
6. Deutsche Post AG: *Allgemeine Geschäftsbedingungen INTERNETMARKE*, Stand
   08.08.2025.
   <https://www.deutschepost.de/dam/jcr:adbd758e-e70b-4058-b690-e7cc54a6a9b3/202500804_DP_AGB_Internetmarke.pdf>
7. Deutsche Post: *Briefumschlag richtig beschriften*, ohne Datum.
   <https://www.deutschepost.de/de/b/briefumschlag-richtig-beschriften.html>
8. Deutsche Post: *Text zur FAQ „Worauf drucke ich meine Internetmarken“*
   (Druckmedien), Stand 01.10.2022.
   <https://www.deutschepost.de/dam/jcr:0b9e032e-b10c-4e3a-93ce-026baa09c55b/dp-internetmarke-druckmedien-102022.pdf>
9. Deutsche Post: *Häufige Fragen zur INTERNETMARKE – Produktinformation*, ohne
   Datum.
   <https://www.deutschepost.de/de/i/internetmarke-porto-drucken/haeufige-fragen/produktinformation.html>
10. Deutsche Post: *Häufige Fragen zur INTERNETMARKE – Technik/Hardware*, ohne
    Datum. Enthält nichts zur Lage.
    <https://www.deutschepost.de/de/i/internetmarke-porto-drucken/haeufige-fragen/technik-hardware.html>
11. Deutsche Post AG: *AGB BRIEF NATIONAL*, Stand 01/2025. Regelt keine Zonen,
    verweist in Abschn. 1 Abs. 2 auf „Leistungen und Preise“.
    <https://www.deutschepost.de/dam/jcr%3A8ef8b1a2-7ccc-4b59-8186-8e11dc1f2526/dp-agb-brief-national-de-2025.pdf>

Wegweiser, kein Beleg:

- Formatdaten der Frankier-API (SOAP `retrievePageFormats`, REST
  `/app/catalog?types=PAGE_FORMATS`) in Kopie:
  - <https://github.com/raphaelm/python-inema/blob/master/inema/data/formats.json>
  - <https://github.com/jimmyjones865/postpal/blob/main/public/paper-formats.json>
- Übersicht der Formate mit Anschrift-Kennzeichen:
  <https://channeldock.com/help/en/shipping/carriers/internetmarke-page-format-settings/>
