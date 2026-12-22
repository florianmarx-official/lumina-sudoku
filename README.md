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

## iPhone / TestFlight

Native SwiftUI-App unter `iosApp/` (Bundle-ID `com.luminasudoku.app`, Version 1.6.1 / Build 30).
Android-Projekt und -Verhalten bleiben unverändert.

```bash
cd iosApp
xcodebuild -scheme LuminaSudoku -destination 'platform=iOS Simulator,name=iPhone 18 Pro' build
```

Game Center: `iosApp/GAME_CENTER_SETUP.md`. CI: `.github/workflows/ios-build.yml`.

## Stand Dezember 2026 (Version 1.6.1 / versionCode 30)

Play live: 1.6.0 (versionCode 29), Tag `v1.6.0`.

| Werkzeug / Bibliothek | Version |
|---|---|
| Android Gradle Plugin | 9.5.3 (eingebautes Kotlin, neue DSL) |
| Gradle Wrapper | 9.9.3 |
| Kotlin / Compose-Compiler / Serialization-Plugin | 2.5.0 |
| compileSdk / targetSdk / minSdk | 37.1 / 36 / 24 |
| Compose BOM | 2026.12.00 (+ material-icons-core explizit) |
| Firebase BoM | 35.2.0 (Hauptmodule statt -ktx) |
| AndroidX core / lifecycle / activity / navigation / datastore | 1.19.1 / 2.11.1 / 1.13.0 / 2.10.2 / 1.3.0 |
| kotlinx-serialization-json | 1.13.0 |
| credentials / googleid | 1.6.0 / 1.2.1 |
| Play Games v2 | 22.1.0 |
| play-services-auth | 21.6.0 (22.x entfernt GoogleSignIn – Umstieg noch offen) |
| desugar_jdk_libs | 2.1.5 |

Build: Android Studio JBR, `gradle.properties` mit `-XX:TieredStopAtLevel=1 -XX:ReservedCodeCacheSize=512m`.

Versionsverwaltung: lokales Git-Repo. Keystore, `keystore.properties`, `google-services.json` und
`play/play-service-account.json` sind per `.gitignore` ausgeschlossen.