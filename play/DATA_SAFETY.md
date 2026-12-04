# Google Play – Datensicherheit (Data Safety) für Lumina Sudoku

Ausfüllen unter: **Play Console → App-Inhalt → Datensicherheit**

---

## Überblick (Einleitungsfragen)

| Frage | Antwort |
|-------|---------|
| Werden Daten erhoben und/oder weitergegeben? | **Ja** – Daten werden erhoben |
| Werden alle erhobenen Daten verschlüsselt bei der Übertragung? | **Ja** (HTTPS / TLS zu Firebase) |
| Können Nutzer die Löschung beantragen? | **Ja** (siehe Privacy Policy: E-Mail an Entwickler; lokal App-Daten löschen) |

---

## Erhobene Datentypen

### 1. App-Aktivität

| Feld | Einstellung |
|------|-------------|
| **App-Interaktionen** | Erhoben: **Ja** · Weitergegeben: **Nein** |
| Zweck | App-Funktionalität (Highscore/Bestzeiten pro Schwierigkeit) |
| Optional für Nutzer? | Nein (entsteht beim Lösen von Puzzles) |
| Ephemeral? | Nein |

*Erklärung:* Bestzeiten und Anzahl gelöster Puzzles (lokal + optional Online-Leaderboard).

### 2. App-Info und Leistung

| Feld | Einstellung |
|------|-------------|
| **Absturzprotokolle** | **Nein** (kein Crashlytics derzeit) |
| **Diagnose** | **Nein** |
| **Sonstige App-Leistung** | **Nein** |

### 3. Geräte-IDs oder andere IDs

| Feld | Einstellung |
|------|-------------|
| **Geräte- oder sonstige IDs** | Erhoben: **Ja** · Weitergegeben: **Nein** |
| Zweck | App-Funktionalität (Firebase Anonymous Auth / stabile Spieler-ID für Leaderboard) |
| Optional? | Nein (technisch nötig für Online-Highscore) |
| Ephemeral? | Nein |

### 4. Persönliche Angaben

| Feld | Einstellung |
|------|-------------|
| **Name** | Erhoben: **Ja** (Anzeigename im Leaderboard) · Weitergegeben: **Nein** |
| Zweck | App-Funktionalität (Ranglisten-Anzeige) |
| Optional? | **Ja** (Default „Spieler_XXXX“, änderbar; Online-Leaderboard optional nutzbar) |
| Ephemeral? | Nein |

**Keine Erhebung von:** E-Mail, Telefon, Adresse, Standort, Fotos, Kontakten, Finanzdaten, Gesundheitsdaten, Nachrichten, Webverlauf, Dateien.

---

## Datenweitergabe / Drittanbieter

| Dienst | Rolle |
|--------|--------|
| **Google Firebase** (Auth, Firestore) | Auftragsverarbeiter / Infrastruktur für Leaderboard – **nicht** „Weitergabe zu Werbezwecken“ |
| In Data Safety | Typischerweise: Daten werden **an Dritte weitergegeben? Nein** im Sinne von Verkauf/Werbung; Firebase ist Backend der App. Bei strenger Auslegung: „Weitergabe“ an Google Firebase als Dienstleister – Play unterscheidet „Sammlung“ vs. „Sharing“. **Empfehlung:** Als **erhoben** (durch die App) markieren, **nicht** als an andere Entwickler/Apps „geteilt“; Firebase unter „Dienstleister“ in der Privacy Policy nennen. |

**Werden Daten verkauft?** → **Nein**

---

## Sicherheitspraktiken

- Verschlüsselung bei Übertragung: **Ja**
- Nutzer können Löschung verlangen: **Ja**
- Daten verschlüsselt im Ruhezustand: optional „Ja“ (Firestore serverseitig)

---

## Kurztext für das Formular (Copy-Paste)

> Lumina Sudoku speichert Spielfortschritt und Bestzeiten lokal auf dem Gerät. Für optionale Online-Highscores werden Anzeigename, Bestzeit und eine technische Spieler-/Geräte-ID über Google Firebase (Firestore) verarbeitet. Es werden keine Werbe-IDs verkauft. Datenübertragung erfolgt verschlüsselt (HTTPS). Löschung: App-Daten deinstallieren/löschen bzw. Anfrage an den Entwickler (siehe Datenschutzerklärung).
