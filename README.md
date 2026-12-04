# Lumina Sudoku

Moderne Android-Sudoku-App mit **Material Design 3**, variablen Rastern und **Online-Highscores** über Installationen hinweg.

## Features

| | |
|---|---|
| **Leicht** | 4×4 Raster (Blöcke 2×2) |
| **Mittel** | 6×6 Raster (Blöcke 2×3) |
| **Schwer** | 9×9 Raster (Blöcke 3×3) |
| **Levels** | Unendlich viele Puzzles pro Schwierigkeit (frei wählbar) |
| **Highscores** | Bestzeit pro Schwierigkeit, global via Firebase |
| **Daily** | Tägliche Challenge (9×9) mit Streak |
| **Spiel** | Notizen, Undo, Tipps, Konflikte, Timer, Confetti, Share |

## Technik

- Jetpack Compose + Material 3
- Kotlin, DataStore, kotlinx.serialization
- Eigener Sudoku-Generator/Solver (eindeutige Lösungen)
- Firebase Anonymous Auth + Firestore (optional, für Online-Leaderboard)
- Imagine-Assets: Icon, Hero, Badges, Win-Illustration

## Starten

1. **Android Studio** öffnen → `File → Open` → Ordner `LuminaSudoku`
2. JDK **17+** (Android Studio JBR empfohlen)
3. Auf Gerät/Emulator (API 24+) deployen

```bat
cd LuminaSudoku
set JAVA_HOME=C:\Program Files\Android\Android Studio1\jbr
gradlew.bat assembleDebug
```

Debug-APK: `app\build\outputs\apk\debug\app-debug.apk`

## Firebase (Online-Highscores)

**Bereits eingerichtet** für dieses Projekt:

| | |
|---|---|
| **Project ID** | `lumina-sudoku-80585` |
| **Package** | `com.luminasudoku.app` |
| **Config** | `app/google-services.json` |
| **Firestore** | europe-west1, Rules in `firestore.rules` deployed |
| **Console** | https://console.firebase.google.com/project/lumina-sudoku-80585/overview |

Highscores laufen über Firestore (Bestzeit pro Schwierigkeit). Spieler-ID: Firebase Anonymous Auth, falls aktiv — sonst stabile Geräte-ID.

**Optional – Anonymous Auth in der Console aktivieren:**

1. https://console.firebase.google.com/project/lumina-sudoku-80585/authentication  
2. „Erste Schritte“ / Get started  
3. Anbieter **Anonym** aktivieren  

### Datenmodell

```
leaderboard/{EASY|MEDIUM|HARD}/scores/{playerId}
  displayName, bestTimeMs, updatedAt, difficulty
```

Spielername im Highscore-Screen (🏆) setzen. Rules neu deployen: `firebase deploy --only firestore:rules`

## Projektstruktur

```
app/src/main/java/com/luminasudoku/app/
├── MainActivity.kt
├── GameViewModel.kt
├── SudokuEngine.kt
├── data/
│   ├── GameRepository.kt          # lokal (DataStore)
│   └── LeaderboardRepository.kt   # Firebase
└── ui/
    ├── theme/
    ├── components/                # Board, NumberPad, Controls
    └── screens/                   # Home, Game, Win, Stats, Leaderboard
```

## Imagine-Grafiken

Unter `app/src/main/res/drawable/`:

- `ic_launcher_foreground.png` — App-Icon
- `hero_home.jpg` — Homescreen-Banner
- `badges_difficulty.jpg` — Difficulty-Motive
- `win_celebration.jpg` — Siegesscreen

---

Entwickelt mit Compose, Material 3 und Imagine.
