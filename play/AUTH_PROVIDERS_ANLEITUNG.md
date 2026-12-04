# Login reparieren: Google + Play Games

**Beide Fehlermeldungen** kommen daher, dass Firebase **noch keine OAuth-Clients** kennt:

- `google-services.json` hat `"oauth_client": []` (leer)
- Dadurch fehlt die **Web-Client-ID** → Google- und Play-Games-Login scheitern

Das muss **einmal in der Firebase-/Play-Console** erledigt werden (Service-Account hat dort keine Rechte). Dauer: ca. 10 Minuten.

---

## A) Firebase – SHA-1 + Google-Anbieter (Pflicht für beide Logins)

### 1. SHA-Fingerabdrücke eintragen

Öffnen:  
https://console.firebase.google.com/project/lumina-sudoku-80585/settings/general

1. Nach unten zur Android-App **com.luminasudoku.app**
2. **SHA-Zertifikatsfingerabdrücke hinzufügen** und **beide** eintragen:

| Zweck | SHA-1 |
|--------|--------|
| **Debug** (Android Studio) | `18:9E:89:76:39:28:FE:DB:4A:B2:EC:39:50:06:45:5D:94:DF:39:98` |
| **Release / Upload-Key** | `09:89:83:6F:11:23:C2:9F:D8:A4:16:46:A2:42:AB:AC:10:03:25:01` |
| **Play App-Signatur (Store) – PFLICHT** | `1F:90:13:01:AD:54:4B:EA:6F:78:AF:AB:71:A4:F0:E9:C3:E3:9F:F5` |

**Der dritte Fingerabdruck fehlt sehr wahrscheinlich** – ohne ihn schlägt Google-Login aus dem Play-Test-Track fehl  
(die Store-App ist mit dem Play-App-Signaturschlüssel signiert, nicht mit dem Upload-Key).

### 2. Google-Anbieter aktivieren

https://console.firebase.google.com/project/lumina-sudoku-80585/authentication/providers

1. **Google** → **Aktivieren**
2. Support-E-Mail wählen → **Speichern**

### 3. Anonym (empfohlen)

Gleicher Screen → **Anonym** → **Aktivieren**

### 4. google-services.json neu laden

1. Firebase → Projekteinstellungen → Android-App  
2. **google-services.json herunterladen**  
3. Datei ersetzen unter:

```
C:\Users\flori\LuminaSudoku\app\google-services.json
```

**Kontrolle:** In der Datei muss `"oauth_client"` **nicht mehr leer** sein, z. B.:

```json
"oauth_client": [
  { "client_id": "….apps.googleusercontent.com", "client_type": 1 },
  { "client_id": "….apps.googleusercontent.com", "client_type": 3 }
]
```

`client_type: 3` = Web-Client (braucht die App für Google + Play Games).

Danach mir schreiben: **„google-services ist neu“** → ich baue und lade 1.2.2 hoch.

---

## B) Play Games in Firebase (für Button „Play Games“)

**Google-Login kann funktionieren, Play Games trotzdem `invalid_grant` liefern** – dann fehlt genau dieser Schritt.

https://console.firebase.google.com/project/lumina-sudoku-80585/authentication/providers

1. **Play Games** → **Aktivieren** (nicht nur Google)
2. **Genau diesen Web-Client** eintragen:

| Feld | Wert |
|------|------|
| **Client-ID** | `938352188782-me7au26qtu1joi69q28c29g8ieb10khh.apps.googleusercontent.com` |
| **Clientschlüssel** | Google Cloud → [Anmeldedaten](https://console.cloud.google.com/apis/credentials?project=lumina-sudoku-80585) → Client **Web client** mit dieser ID öffnen → **Clientschlüssel** anzeigen/kopieren |

3. **Speichern**
4. App neu starten, erneut **Play Games** tippen

Fehler `invalid_grant` / `auth credential is incorrect` = falsche oder leere Client-ID/Secret in Firebase Play Games.

---

## C) Play Console – Play Games (sonst „nicht angemeldet“)

1. **Veröffentlichung** (Play Games Services)  
   → Entwurf **veröffentlichen** (Erfolge/Listen/Projekt)

2. **Tester**  
   → deine Google-Account-E-Mail hinzufügen (die auf dem Handy angemeldet ist)

3. App aus dem **internen/geschlossenen Test** installieren (gleiche Google-ID)

4. Optional: Play Games → **Spiele-SDK → Android** abhaken

**APP_ID in der App:** `938352188782` (bereits im Manifest)

---

## D) Checkliste

- [ ] SHA-1 Debug in Firebase  
- [ ] SHA-1 Upload-Key in Firebase  
- [ ] SHA-1 **App-Signatur (Play)** in Firebase  
- [ ] Google-Anbieter **an**  
- [ ] Anonym **an** (optional)  
- [ ] Play-Games-Anbieter **an** + Web-Client-ID/Secret  
- [ ] Neue `google-services.json` in `app/`  
- [ ] Play Games **veröffentlicht**  
- [ ] Dich als **Play-Games-Tester** eingetragen  
- [ ] App neu gebaut / aus Test-Track aktualisiert  

---

## Warum die Fehlermeldungen?

| Meldung | Ursache |
|---------|---------|
| *Google Login nicht konfiguriert: SHA-1…* | `oauth_client` leer → keine Web-Client-ID |
| *Play Games: nicht angemeldet (Projekt/Tester prüfen)* | Play Games nicht veröffentlicht **oder** Account kein Tester **oder** SDK/Projekt-ID; oft auch fehlende Web-Client-ID danach |

Code-seitig ist Login + `PlayGamesSdk.initialize` bereits eingebaut. Es fehlen nur Console-Schritte + frische `google-services.json`.
