# Werbe-ID-Erklärung (Pflicht)

## In der Play Console (1 Minute)

1. App **Lumina Sudoku** öffnen  
2. **Richtlinien** → **App-Inhalt**  
   (oder den Link **„Erklärungsformular ausfüllen“** aus der Fehlermeldung)  
3. Abschnitt **Werbe-ID** / **Advertising ID** → **Starten** / **Verwalten**  
4. Frage: *Verwendet deine App eine Werbe-ID?*  
   → **Nein**  
5. Speichern / Einreichen  

**Warum Nein?**  
Lumina Sudoku hat **keine Werbung**, kein AdMob, keine Werbe-Tracking-SDKs.

## Im App-Code (bereits erledigt)

- `AD_ID`-Permission wird per Manifest **entfernt** (`tools:node="remove"`)  
- Analytics-Ad-ID-Collection deaktiviert  
- Kotlin-Crash `removeFirst`/`removeLast` behoben  

## Danach

Neues Bundle **1.1.1 (versionCode 4)** hochladen bzw. Upload-Skript erneut ausführen:

```bat
cd C:\Users\flori\LuminaSudoku\play
node upload-v4-closed.js
```

Oder in der Console: Release 1.1.1 aus dem lokalen AAB  
`app\build\outputs\bundle\release\app-release.aab`
