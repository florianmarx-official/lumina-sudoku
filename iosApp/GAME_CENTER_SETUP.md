# Game Center einrichten (Lumina Sudoku iOS)

Die iPhone-App speichert Erfolge **sofort lokal**. Game Center ist optional: ohne Anmeldung, ohne App-Store-Connect-Einträge oder ohne Netz bleibt das Spiel voll spielbar, ohne Fehlerdialoge.

Sobald der Apple-Developer-Account freigeschaltet ist:

1. App Store Connect → App mit Bundle-ID `com.luminasudoku.app` anlegen (Version `1.6.1`, Build `30`).
2. Unter **Game Center** die folgenden Erfolge und Bestenlisten **exakt mit diesen IDs** anlegen.
3. Capability **Game Center** für die App-ID aktivieren (Entitlement liegt bereits in `LuminaSudoku.entitlements`).
4. TestFlight-Build hochladen und mit einem Sandbox-Account prüfen.

Punkte der 10 Erfolge: **215** (Apple erlaubt höchstens 1000).

## Erfolge

Startzustand: sichtbar. Inkrementelle Erfolge nutzen Prozentfortschritt (`Schritte` unten).

| Achievement ID | Deutscher Titel | Beschreibung | Punkte | Typ |
|---|---|---|---|---|
| `com.luminasudoku.app.ach.first_win` | Erster Schritt | Löse dein erstes Sudoku. | 5 | Standard |
| `com.luminasudoku.app.ach.easy` | 4×4-Meister | Löse ein leichtes 4×4-Puzzle. | 10 | Standard |
| `com.luminasudoku.app.ach.medium` | 6×6-Profi | Löse ein mittleres 6×6-Puzzle. | 15 | Standard |
| `com.luminasudoku.app.ach.hard` | 9×9-Champion | Löse ein schweres 9×9-Puzzle (auch Sehr schwer / Extrem / Unlösbar). | 25 | Standard |
| `com.luminasudoku.app.ach.daily` | Täglicher Denker | Schließe die tägliche Challenge ab. | 20 | Standard |
| `com.luminasudoku.app.ach.fast` | Schnellstarter | Löse ein Puzzle in unter 2 Minuten. | 15 | Standard |
| `com.luminasudoku.app.ach.no_hint` | Ohne Tipp | Löse ein Puzzle ohne Tipps. | 20 | Standard |
| `com.luminasudoku.app.ach.perfect` | Perfekt | Löse ein Puzzle ohne Fehler. | 25 | Standard |
| `com.luminasudoku.app.ach.ten` | Puzzle-Sammler | Löse 10 Sudokus. | 30 | Inkrementell, 10 Schritte |
| `com.luminasudoku.app.ach.fifty` | Sudoku-Veteran | Löse 50 Sudokus. | 50 | Inkrementell, 50 Schritte |

Englische Titel analog zur Play-Games-Liste: First Steps, 4×4 Master, 6×6 Pro, 9×9 Champion, Daily Thinker, Speedster, No Hints, Flawless, Puzzle Collector, Sudoku Veteran.

## Bestenlisten

Wie bei Google Play Games: kleinere Zeit ist besser. Die App sendet **Hundertstelsekunden** (`elapsedMillis / 10`).

| Leaderboard ID | Deutscher Name | Format | Sortierung |
|---|---|---|---|
| `com.luminasudoku.app.lb.easy` | Bestzeit Leicht (4x4) | Verstrichene Zeit, Hundertstelsekunde | Niedrigster Wert zuerst |
| `com.luminasudoku.app.lb.medium` | Bestzeit Mittel (6x6) | Verstrichene Zeit, Hundertstelsekunde | Niedrigster Wert zuerst |
| `com.luminasudoku.app.lb.hard` | Bestzeit Schwer (9x9) | Verstrichene Zeit, Hundertstelsekunde | Niedrigster Wert zuerst |
| `com.luminasudoku.app.lb.daily` | Tägliche Challenge | Verstrichene Zeit, Hundertstelsekunde | Niedrigster Wert zuerst |

Sehr schwer, Extrem und Unlösbar teilen sich wie auf Android die Hard-Bestenliste. Daily-Läufe gehen auf `lb.daily`.

## In der App

- Startseite → **Mehr** → Erfolge / Game Center
- Highscores → **Mit Game Center anmelden** bzw. **Game Center öffnen**
- Nach einem Sieg: lokale Freischaltung, danach `GKAchievement.report` mit Banner, falls angemeldet
