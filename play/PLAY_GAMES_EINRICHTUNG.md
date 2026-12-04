# Play Games – alles ausfüllen & einrichten

**Projekt-ID / APP_ID:** `938352188782`  
**Package:** `com.luminasudoku.app`  
**Grafiken:** `play/play-games-assets/`  
**Texte & Definitionen:** `play/play-games-assets/definition.json`

---

## Bereits in der App erledigt

| Punkt | Status |
|--------|--------|
| Play Games SDK v2 (`play-services-games-v2`) | ✅ im Gradle |
| `APP_ID` im Manifest (`938352188782`) | ✅ |
| Sign-in mit Play Games → Firebase | ✅ |
| Erfolge freischalten + Bestzeiten posten | ✅ `PlayGamesRepository` |
| Firebase Highscores (zusätzlich) | ✅ |

**„Spiele-SDK hinzufügen → Android“** in der Console: nur noch den Haken setzen – Code ist fertig.

---

## Menü 1 – Konfiguration

| Feld | Wert |
|------|------|
| Anzeigename | Lumina Sudoku |
| Beschreibung (DE) | siehe `definition.json` → `configuration.descriptionDe` |
| Beschreibung (EN) | siehe `definition.json` → `configuration.descriptionEn` |
| Kategorie | Puzzle / Denksport |
| Symbol 512×512 | `play_games_icon_512.png` |
| Vorstellungsgrafik 1024×500 | `play_games_feature_1024x500.jpg` |
| **Sprachen / Übersetzungen** | **Pflicht:** English (United States) · optional Deutsch |

Ohne mindestens eine Sprache liefert die API:  
`The locale en_US … is not supported by the application.`

Speichern, bis alles grün/vollständig ist.

---

## Menü 2 – Erfolge (10 Stück)

In der Console **Erfolg erstellen** und exakt so benennen (DE), oder API-Skript nutzen (unten).

| Name (DE) | Typ | Punkte | Bedingung in der App |
|-----------|-----|--------|----------------------|
| Erster Schritt | Standard | 5 | Erstes gelöstes Puzzle |
| 4×4-Meister | Standard | 10 | Leicht gelöst |
| 6×6-Profi | Standard | 15 | Mittel gelöst |
| 9×9-Champion | Standard | 25 | Schwer gelöst |
| Täglicher Denker | Standard | 20 | Daily Challenge |
| Schnellstarter | Standard | 15 | Unter 2 Minuten |
| Ohne Tipp | Standard | 20 | 0 Tipps |
| Perfekt | Standard | 25 | 0 Fehler |
| Puzzle-Sammler | Inkrementell, 10 Schritte | 30 | 10 Puzzles |
| Sudoku-Veteran | Inkrementell, 50 Schritte | 50 | 50 Puzzles |

**Startzustand:** Sichtbar (Revealed)  
**Beschreibung DE/EN:** in `definition.json`  
**Icons:** optional 512×512; Standard-Icons der Console reichen zum Start

Nach dem Anlegen die **IDs** (z. B. `CgkI…`) in `app/src/main/res/values/play_games_ids.xml` eintragen – oder `node setup-play-games.js` laufen lassen (schreibt die Datei).

---

## Menü 3 – Events (optional, 2 Stück)

| Name (DE) | Zweck |
|-----------|--------|
| Gelöste Puzzles | Analytics: jedes gelöste Sudoku |
| Tägliche Challenges | Analytics: Daily abgehakt |

Events sind **nicht** zwingend für Login/Highscores. Wenn du sie anlegst: IDs ebenfalls in `play_games_ids.xml`.

---

## Menü 4 – Bestenlisten (4 Stück)

| Name (DE) | Sortierung | Format |
|-----------|------------|--------|
| Bestzeit Leicht (4x4) | Kleiner = besser | Zeitdauer |
| Bestzeit Mittel (6x6) | Kleiner = besser | Zeitdauer |
| Bestzeit Schwer (9x9) | Kleiner = besser | Zeitdauer |
| Tägliche Challenge | Kleiner = besser | Zeitdauer |

App postet **Millisekunden** als Score (Play Games formatiert als Zeit).

---

## Menü 5 – Veröffentlichung

1. Alle Entwürfe (Erfolge/Listen) speichern  
2. **Veröffentlichung** → **Spielprojekt veröffentlichen** (bzw. Änderungen veröffentlichen)  
3. Ohne Veröffentlichung funktionieren Login/Erfolge nur eingeschränkt oder gar nicht für echte Spieler  

---

## Menü 6 – Tester

Mindestens:

- `florianmarx75@gmail.com`  
- Alle E-Mails deiner **internen** und **geschlossenen** Play-Testtracks  

Ohne Tester-Eintrag schlägt Play-Games-Login auf deinem Gerät oft fehl.

---

## Menü 7 – Spielstatistiken

Nur Anzeige (DAU, Sessions, …) – **nichts ausfüllen**. Erscheint mit echten Spielern nach Veröffentlichung.

---

## Spiele-SDK hinzufügen

| Plattform | Aktion |
|-----------|--------|
| **1 Android** | Abhaken – SDK + APP_ID sind in v1.2.0 drin |
| 2 Unity | ignorieren |
| 3 Unreal | ignorieren |
| 4 JavaScript | ignorieren |

---

## API-Automatisierung (Empfohlen)

Service-Account kann Android-Uploads, aber **Games Configuration API** muss einmal freigeschaltet werden:

1. Als Inhaber öffnen:  
   https://console.developers.google.com/apis/api/gamesconfiguration.googleapis.com/overview?project=lumina-sudoku-80585  
   → **Aktivieren**
2. Play Console → **Setup → API-Zugriff** → **Games configuration API** = **Ein**
3. Service-Account `play-console-upload@lumina-sudoku-80585.iam.gserviceaccount.com` hat Rechte (wie für Uploads)
4. Im Ordner `play/`:

```bat
"C:\Program Files\nodejs\node.exe" setup-play-games.js
```

Das legt Bestenlisten + Erfolge an und schreibt `play_games_ids.xml`.

Danach in der Console: **Veröffentlichen** + **Tester**.

---

## Firebase (Play Games Login)

https://console.firebase.google.com/project/lumina-sudoku-80585/authentication/providers  

1. **Play Games** aktivieren  
2. **Web-Client-ID** + **Client Secret** aus Google Cloud OAuth (Web-Client derselben Firebase-App)  
3. SHA-1 Debug + Release (siehe `AUTH_PROVIDERS_ANLEITUNG.md`)  
4. `google-services.json` ggf. neu laden  

---

## Checkliste (du klickst / API)

- [ ] Konfiguration: Texte + Icon + Feature Graphic  
- [ ] API aktivieren + `node setup-play-games.js` **oder** Erfolge/Listen manuell  
- [ ] `play_games_ids.xml` hat echte IDs (nicht `REPLACE_ME`)  
- [ ] Veröffentlichung  
- [ ] Tester  
- [ ] Android-SDK-Haken  
- [ ] Firebase Play Games Provider  
- [ ] App mit v1.2.0+ installieren und „Play Games“-Login testen  
