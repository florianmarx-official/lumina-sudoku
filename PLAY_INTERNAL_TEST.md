# Play Store – Interner Test (Lumina Sudoku)

## Bundle (fertig gebaut)

| | |
|---|---|
| **AAB** | `app\build\outputs\bundle\release\app-release.aab` |
| **Desktop-Kopie** | `LuminaSudoku-1.0.0-internal.aab` |
| **Package** | `com.luminasudoku.app` |
| **versionCode** | `1` |
| **versionName** | `1.0.0` |
| **Signatur** | Release-Keystore `keystore/lumina-release.jks` |

Neu bauen:

```bat
set JAVA_HOME=C:\Program Files\Android\Android Studio1\jbr
gradlew.bat bundleRelease
```

## Voraussetzungen

1. [Google Play Console](https://play.google.com/console) – Entwicklerkonto (einmalig ca. 25 USD)
2. Mit demselben Google-Konto anmelden, das die App verwalten soll

## Schritte – Interner Test (manuell, ca. 10–15 Min)

### 1. App anlegen

1. Play Console → **App erstellen**
2. App-Name: **Lumina Sudoku**
3. Standard-Sprache: Deutsch
4. App (nicht Spiel) **oder** Spiel – z. B. **Spiel / Puzzle**
5. Kostenlos
6. Erklärungen akzeptieren

### 2. Dashboard – erste Einrichtung (nur was Pflicht ist)

Für **Internen Test** brauchst du meist:

- **App-Zugriff** (falls keine Login-Beschränkung: „Alle Funktionen ohne Einschränkung“)
- **Werbung**: nein
- **Content-Rating**: Fragebogen ausfüllen (IARC)
- **Zielgruppe**: z. B. 13+ oder 18+ je nach Inhalt (kein UGC → einfacher)
- **Datensicherheit**: App sammelt u. a. Bestzeiten/Anzeigenamen (Firebase) → ehrlich angeben  
  - Daten: App-Aktivität / Geräte-IDs / Nutzer-IDs (optional Name)  
  - Zweck: App-Funktionalität / Analytics (Leaderboard)

(Interne Tests sind strenger geworden – fehlende Angaben blockieren oft den Release.)

### 3. Interner Test-Track

1. **Testen** → **Interner Test** → **Test erstellen** / **Neue Version**
2. Länder: z. B. Deutschland (oder alle)
3. **App-Bundles hochladen** → `app-release.aab` wählen  
   (Desktop: `LuminaSudoku-1.0.0-internal.aab`)
4. Versionshinweise (DE): z. B.  
   `Erste interne Testversion: 4×4 / 6×6 / 9×9, Highscores, Material 3`
5. **Speichern** → **Review der Version** → **Rollout starten** (Interner Test)

### 4. Tester hinzufügen

1. Interner Test → **Tester**
2. E-Mail-Liste anlegen (z. B. deine Gmail + Tester)
3. **Opt-in-Link** kopieren und öffnen → „Tester werden“
4. App über den Play-Store-Link installieren (kann 5–60 Min dauern)

## App-Signatur (wichtig)

Beim **ersten** Upload fragt Google nach der Play App Signing:

- **Empfohlen:** Google verwaltet den App-Signing-Key (Upload-Key = euer `lumina-release.jks`)
- Keystore und Passwörter **sichern** – ohne sie keine Updates mit demselben Upload-Key

## Automatischer Upload (optional, später)

Benötigt Service-Account mit Play Console API-Zugriff + JSON-Key, z. B. mit:

- [gradle-play-publisher](https://github.com/Triple-T/gradle-play-publisher)
- oder Fastlane `supply`

Ohne Service-Account ist der manuelle Upload der vorgesehene Weg.

## Checkliste

- [ ] Play-Entwicklerkonto aktiv
- [ ] App `com.luminasudoku.app` angelegt
- [ ] AAB hochgeladen (Interner Test)
- [ ] Pflichtangaben (Rating, Data Safety, …) soweit für den Track nötig
- [ ] Tester-E-Mails + Opt-in
- [ ] Installation über Play Store getestet
