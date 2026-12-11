# Kuvertdruck

Kotlin/Gradle-Kommandozeilenprogramm: liest das PDF einer Internetmarke der
Deutschen Post und erzeugt daraus A4-Seiten, auf denen jede Marke dort sitzt,
wo ein mittig eingezogenes Kuvert im Drucker liegt.

Diese Datei sagt, wie man hier arbeitet. Warum etwas so ist, steht im ADR,
im Issue oder am Code – nicht hier.

## Befehle

- `./gradlew build` – kompiliert, testet, lintet
- `./gradlew test`, `./gradlew ktlintCheck` / `ktlintFormat`
- `./gradlew installDist` – Kommando nach `build/install/kuvertdruck/bin/`

## Wo was steht

- `CONTEXT.md` – das Glossar. Code, Issues und Commits benutzen seine
  Begriffe; ein neuer oder geänderter Begriff kommt über `/domain-modeling`.
- `docs/adr/` – die Entscheidungen, der Dateiname sagt welche. Wer an der
  Druckseite, am Druck oder an der Erkennung von Marke und Empfänger etwas
  ändert, liest vorher das ADR dazu.
- `.claude/skills/code-health/` – der Ablauf eines Umbaus nach Code Health
  und `rezepte.md`, das Rezeptbuch dieser Codebasis.

## Bögen zum Testen

- **Test-Bögen** baut `TestBogen` in `src/test/.../bogen/` mit erfundenen
  Anschriften; seine Maße in `PostGeometry` sind an Probedrucken vermessen.
  Ein neuer Randfall kommt als Fabrikfunktion dorthin.
- **Probedrucke** sind echte Bögen der Post und liegen nur lokal unter
  `privat/musterboegen/`: je ein PDF und daneben eine YAML-Datei gleichen
  Namens mit den erwarteten Werten, Format wie
  `src/test/resources/probedruck-beispiel.yaml`. Einen neuen Probedruck mit
  erfundenen Anschriften erstellen, beide Dateien ablegen, dann
  `./gradlew test -Pkotest.tags=Probedrucke`. Ohne den Ordner meldet sich der
  Test als übersprungen, auch in der CI.

## Konventionen

- Bezeichner Englisch, Kommentare Deutsch. Ein Kommentar **warnt**: Er steht
  nur, wo man die Stelle ohne ihn falsch ändern würde. Verweise auf ADR oder
  Issue sind immer erlaubt.
- Fachbegriffe aus `CONTEXT.md` ohne eingebürgerte englische Entsprechung
  heißen auch im Code so.
- stdout trägt nur das Ergebnis; was mit einem Code ungleich 0 endet, steht
  auf stderr. `execute()` in `Main.kt` bekommt die Kanäle gereicht, damit
  sich der ganze Weg ohne Prozess testet.
- **Keine echten Anschriften und keine echten Internetmarken** – nicht im
  Code, nicht in Testdaten, Dokumentation und erst recht nicht in
  GitHub-Issues: Das Repository ist öffentlich, und eine Internetmarke trägt
  Absender, Empfänger und gültiges Porto. Test-PDFs baut der Test selbst, mit
  erfundenen Namen. `*.pdf` und `privat/` stehen in `.gitignore`.
- ktlint muss vor jedem Commit grün sein. Ein Hook in `.claude/settings.json`
  ruft nach jeder Änderung an einer `.kt`/`.kts`-Datei `ktlintFormat` auf.
- Ein Kommentar im Versionskatalog, der ein Issue nennt, ist eine
  **Bedingung**: Bevor ein Dependabot-PR diese Zeile anhebt, das Issue lesen.

## Umgebung

- macOS, JDK 26 lokal; der Build zielt per Toolchain auf JDK 21.
- `pdftoppm` aus poppler (Homebrew `poppler`) zum Ansehen erzeugter Seiten.
- Der CodeHealth-MCP von CodeScene (`codescene`) ist optional. Ist er
  verbunden, prüft `code_health_review` jede geänderte Quelldatei und vor dem
  Commit `pre_commit_code_health_safeguard` die vorgemerkten. Ziel sind
  **9.5 je Datei unter `src/main`**. Ein gesunkener Wert ist eine Frage und
  keine Aufgabe: Verlangt ein ADR die Form, bleibt sie und der Bericht nennt
  den Befund; sonst behebt ihn die Änderung. Vor jedem Umbau, der einen
  Befund behebt, lädt der Agent den Skill `code-health`.
- CodeScene analysiert jeden Pull Request über seine GitHub-App; die Quality
  Gates stehen in `.codescene/custom-quality-gates.json` (ADR-0006). Pflicht
  für den Merge ist der Check nicht.

## Agent skills

### Issue tracker

Issues und Specs liegen als GitHub-Issues in
`Fluch-IT-Consulting/kuvertdruck`, bedient über die `gh`-CLI.
Siehe `docs/agents/issue-tracker.md`.

### Triage labels

Die fünf Standardrollen, Label gleich Rollenname.
Siehe `docs/agents/triage-labels.md`.

### Domain docs

Single-Context: ein `CONTEXT.md` und `docs/adr/` in der Wurzel.
Siehe `docs/agents/domain.md`.
