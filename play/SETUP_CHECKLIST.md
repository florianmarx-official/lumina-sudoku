# Play Interner Test – Checkliste (mit allem was schon fertig ist)

## Bereits erledigt (automatisch)

| Item | Status |
|------|--------|
| Signiertes AAB `app-release.aab` | ✅ |
| Desktop-Kopie `LuminaSudoku-1.0.0-internal.aab` | ✅ |
| Datenschutzerklärung live | ✅ https://lumina-sudoku-80585.web.app/ |
| Data-Safety-Antworten | ✅ `play/DATA_SAFETY.md` |
| Store-Texte DE | ✅ `play/STORE_LISTING.md` |
| Service Account | ✅ `play-console-upload@lumina-sudoku-80585.iam.gserviceaccount.com` |
| Upload-Skript | ✅ `node play/upload-internal.js` |
| Play Developer API | ✅ im GCP-Projekt aktiviert |

## Du musst einmalig in der Play Console (Browser)

### A) Entwicklerkonto
https://play.google.com/console  
Falls neu: Registrierung (~25 USD).

### B) App anlegen
1. **App erstellen**
2. Name: **Lumina Sudoku**
3. Sprache: Deutsch
4. App oder Spiel → **Spiel**, Kategorie **Puzzle**
5. Kostenlos
6. Package-Name kommt mit dem ersten AAB: `com.luminasudoku.app`

### C) Service Account berechtigen (für Auto-Upload)
1. https://play.google.com/console/u/0/developers → **Einstellungen → Nutzer und Berechtigungen**
2. **Nutzer einladen**
3. E-Mail:  
   `play-console-upload@lumina-sudoku-80585.iam.gserviceaccount.com`
4. Rechte (mindestens):
   - App **Lumina Sudoku** (oder alle Apps)
   - **Versionen in Testtracks freigeben**
   - **App-Informationen anzeigen**
   - ideal: **Admin** (nur für diesen SA-Test-Account)
5. Einladung speichern (SA muss nicht „annehmen“)

### D) Pflichtangaben (Data Safety & Co.)
1. **App-Inhalt → Datenschutzerklärung**  
   URL: `https://lumina-sudoku-80585.web.app/`
2. **Datensicherheit** → Antworten aus `DATA_SAFETY.md`
3. **Content-Rating** Fragebogen (keine Gewalt/Sex etc.)
4. **Zielgruppe**, **Werbung: Nein**, **App-Zugriff: uneingeschränkt**

### E) Erste Version (wahlweise manuell oder Skript)

**Manuell:** Testen → Interner Test → AAB hochladen (Desktop-Datei).

**Automatisch** (nach Schritt C, 5–15 Min warten):

```bat
cd C:\Users\flori\LuminaSudoku
set Path=C:\Program Files\nodejs;%Path%
node play\upload-internal.js
```

### F) Tester
Interner Test → Tester-E-Mails → Opt-in-Link öffnen → App installieren.

---

## Wichtige URLs

- Privacy: https://lumina-sudoku-80585.web.app/
- Play Console: https://play.google.com/console
- Nutzer/Rechte: Settings → Users and permissions
- AAB: `app\build\outputs\bundle\release\app-release.aab`
