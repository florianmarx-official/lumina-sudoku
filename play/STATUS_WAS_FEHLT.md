# Status: Was fehlt für Name + Icon im Play Store

Stand nach API-Refresh: **Store-Eintrag ist vollständig** (API-seitig).

## Bereits OK (verifiziert)

| Bereich | Status |
|---------|--------|
| App-Titel | **Lumina Sudoku** (de-DE + en-US) |
| Kurz-/Langbeschreibung | gesetzt |
| Kontakt E-Mail / Website | florianmarx75@gmail.com / Privacy-URL |
| Icon 512 | de-DE + en-US |
| Feature Graphic | de-DE + en-US |
| Phone Screenshots | 6 Stück je Sprache |
| Tablet 7″ / 10″ | 4 je Typ je Sprache |
| Datensicherheit (CSV) | erneut hochgeladen |
| Interner Test | VersionCode **2**, Status **completed** |

## Warum trotzdem `com.luminasudoku.app (unreviewed)`?

Das ist **kein fehlendes Icon im Listing**, sondern der Zustand:

1. **App noch nicht von Google reviewed** → Badge `(unreviewed)`
2. **App-Inhalt** in der Console oft noch unvollständig → Play zeigt Package-Namen statt Store-Titel
3. Interner Test priorisiert Verteilung, **nicht** den hübschen öffentlichen Eintrag

## Was du in der Console noch grün machen musst

**App-Inhalt** (Pflicht für saubere Store-Anzeige):

1. Datenschutzerklärung → `https://lumina-sudoku-80585.web.app/`
2. Anmeldedaten → alle Funktionen ohne Einschränkung
3. Anzeigen → Nein
4. Content-Rating → Fragebogen abschließen
5. Zielgruppe → ab 13+, nicht primär für Kinder
6. Datensicherheit → prüfen & **einreichen** (API-Daten sollten da sein)
7. Behörden-Apps → Nein
8. Finanzfunktionen → Nein
9. Gesundheit → Nein
10. Kategorie → Spiel / Puzzle + Kontakt
11. Store-Eintrag → sollte jetzt Titel/Icon/Screenshots zeigen

## Nach dem Ausfüllen

- 30–120 Minuten warten
- Opt-in-Link erneut öffnen / Play Store Cache leeren
- Optional: **Geschlossener Test** starten → löst oft die erste echte Review aus, danach erscheint der Name „Lumina Sudoku“ zuverlässiger

## PC / Chromebook / XR

Weiterhin **manuell** hochladen (API unterstützt die Typen nicht):  
`play/screenshots/pc-jpg/` und `play/screenshots/xr-jpg/`
