# CodeScene prüft jeden Pull Request, das Urteil fällt im Review

Jeder Pull Request bekommt eine Delta-Analyse von CodeScene, die als Check am
Pull Request steht. Dafür ist die GitHub-App von CodeScene für dieses
Repository freigegeben, und auf codescene.io gibt es ein Projekt mit
eingeschalteter Pull-Request-Integration. Die Quality Gates kommen dort aus
„Configuration as code“, also aus `.codescene/custom-quality-gates.json` im
Zweig des Pull Requests: das Profil `clean_code_collective` für jede Datei,
Testcode eingeschlossen.

- **Der Check ist keine Pflicht für den Merge.** Ein roter Check ist eine
  Frage und keine Aufgabe, wie ein gesunkener Wert beim CodeHealth-MCP:
  Verlangt ein ADR die Form, bleibt sie, und der Pull Request nennt den Befund
  und das ADR; sonst behebt ihn die Änderung.
- **Erst das Review, dann das Unterdrücken.** Ist ein Befund im Review als
  bleibend angenommen, wird er in CodeScene unterdrückt. Die Begründung nennt
  den Pull Request, in dem er angenommen wurde, und den Eintrag unter
  „Bleibende Befunde“ in `.claude/skills/code-health/rezepte.md`. Vor dem
  Review unterdrückt niemand etwas, auch nicht, um den Check grün zu machen.
- **Der Check ersetzt den MCP nicht.** Der MCP meldet sich beim Agenten,
  solange er ändert. Der Check meldet sich im Review, ganz gleich, wer
  geändert hat, auch in einer Cloud-Sitzung ohne MCP oder bei einem Commit
  von Hand.

## Verworfen

- **Ein Profil, das in der Oberfläche von codescene.io gewählt wird.** Mit
  dem globalen „The Bare Minimum“ war das Projekt angelegt. Es schlägt nur
  bei kritischen Regeln und Hotspots an. Eine Änderung in der Oberfläche
  geschähe außerdem still; in der Datei geht sie wie die Regeln von ktlint
  durch das Review.
- **Der Check als Pflicht im Schutz von `main`.** Der Befund müsste dann je
  Pull Request in CodeScene unterdrückt werden, wo ein ADR die Form verlangt,
  und das Urteil stünde dort statt im Review.
- **Die CodeScene-CLI in GitHub Actions.** Sie braucht ein Zugangs-Token als
  Secret und ist ein zweiter Weg zur selben Analyse. Die App braucht im
  Repository nur die Datei der Quality Gates.

Ohne CodeScene ändert sich am Bauen und Testen nichts. Fehlt der Check an
einem Pull Request, ist die App nicht freigegeben oder codescene.io nicht
erreichbar; die CI bleibt davon unberührt.
