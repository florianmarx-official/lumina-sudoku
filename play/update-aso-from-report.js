/**
 * Apply Testers Community ASO report fixes for Lumina Sudoku.
 * - Title includes primary keyword "sudoku game"
 * - Short description includes primary keyword + action tone
 * - Full description >= 3000 chars, scannable sections, keywords
 */
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const KEY = path.join(__dirname, "play-service-account.json");
const PRIVACY = "https://lumina-sudoku-80585.web.app/";
const TERMS = "https://lumina-sudoku-80585.web.app/terms.html";
const EMAIL = "florianmarx75@gmail.com";

// Max 30 chars — report recommendation
const TITLE_DE = "Lumina Sudoku: Sudoku Game"; // 26
const TITLE_EN = "Lumina Sudoku: Sudoku Game"; // 26

// Max 80 chars — include "sudoku game", action verb
// Max 80 — include primary keyword "sudoku game", action opener
const SHORT_DE = "Spiele free sudoku game: Daily, 4x4–25x25, Notizen, Highscores";
const SHORT_EN = "Play free sudoku game: dailies, 4x4–25x25, notes, highscores";

function assertLen(label, s, max) {
  if (s.length > max) throw new Error(`${label} too long: ${s.length}/${max}`);
  console.log(label, s.length + "/" + max, s);
}

// Build long scannable description (EN base then DE)
const FULL_EN = `Train your brain with Lumina Sudoku — a modern free sudoku game built for calm focus and real challenge.

Looking for a classic sudoku app, endless sudoku puzzles, or a giant-grid sudoku game for advanced players? Lumina Sudoku covers beginner boards and expert-sized grids in one beautiful Material Design experience.

WHY PLAY LUMINA SUDOKU
• Instant play: open the app and start a sudoku game in seconds
• Fair puzzles: every board is uniquely solvable
• Progress that sticks: pause mid-game and continue later
• Optional online highscores with Google sign-in
• Offline friendly: train anywhere without waiting for a connection

DIFFICULTY LEVELS & GRID SIZES
Choose the sudoku game difficulty that matches your skill:
• Easy — 4×4 grid for relaxed warm-ups
• Medium — 6×6 grid to build strategy
• Hard — classic 9×9 sudoku puzzles
• Expert — 12×12 large sudoku game boards
• Extreme — 16×16 giant sudoku puzzles
• Impossible — 25×25 ultimate sudoku challenge (still uniquely solvable)

Whether you want a quick classic sudoku session or a long brain-training marathon, every mode generates endless sudoku puzzles so you never run out of content.

DAILY CHALLENGES
Stay consistent with daily sudoku puzzles for every difficulty. Complete today’s boards, grow your streak, and come back tomorrow for a fresh set. Daily challenges are great for habit building and short, focused play.

GAMEPLAY TOOLS THAT HELP YOU IMPROVE
• Notes / pencil marks for candidate numbers
• Undo to reverse mistakes safely
• Hints when you need a gentle push
• Conflict highlighting for wrong placements
• Timer and personal best times per difficulty
• Clean, high-contrast board for long sessions

PAUSE & CONTINUE
Leave a sudoku game anytime — progress is saved per difficulty. On the home screen you can:
• Continue a paused board
• Restart a fresh puzzle
• End a saved game without starting a new one

ONLINE HIGHSCORES & CLOUD SYNC
Sign in with Google to compete on online highscores and sync stats across devices. Prefer privacy-first offline play? You can enjoy the full sudoku game without signing in; online features stay optional.

WHO THIS SUDOKU APP IS FOR
• Beginners learning classic sudoku rules
• Daily players who want a beautiful free sudoku game
• Fans of sudoku puzzles who want more than 9×9
• Travelers who need offline brain games
• Competitive players chasing best times and leaderboards

TIPS FOR A GREAT SESSION
1. Start Easy or Medium to warm up
2. Use notes mode to track candidates
3. Try a daily challenge to build your streak
4. Climb to Extreme or Impossible when you want a deeper sudoku game challenge

PRIVACY & TERMS
We keep data handling transparent. Read the privacy policy and terms inside the app or online:
Privacy: ${PRIVACY}
Terms: ${TERMS}
Contact: ${EMAIL}

KEYWORDS PLAYERS SEARCH
This free sudoku game is designed for people searching for: sudoku game, sudoku puzzles, sudoku app, classic sudoku, free sudoku, daily sudoku, brain training, number puzzles, logic games, and offline sudoku.

Download Lumina Sudoku and start your next sudoku game now — from simple 4×4 boards to the biggest 25×25 sudoku puzzles. Improve focus, relax after work, and enjoy polished Material Design every time you open the app.

Thank you for testing and playing Lumina Sudoku. Fresh updates keep the sudoku game active and improved based on community feedback.`;

const FULL_DE = `Trainiere dein Gehirn mit Lumina Sudoku — einem modernen, kostenlosen Sudoku game mit klarem Material Design und echten Herausforderungen.

Du suchst eine klassische Sudoku-App, endlose Sudoku puzzles oder ein Riesen-Raster-Sudoku game für Fortgeschrittene? Lumina Sudoku vereint Einstiegs-Boards und Experten-Gitter in einer App.

WARUM LUMINA SUDOKU
• Sofort starten: in Sekunden ins Sudoku game
• Faire Rätsel: jedes Board ist eindeutig lösbar
• Fortschritt behalten: pausieren und später weiterspielen
• Optionale Online-Highscores mit Google-Login
• Offline spielbar: überall trainieren, ohne Internet

SCHWIERIGKEITEN & RASTER
Wähle das Sudoku game Level, das zu dir passt:
• Leicht — 4×4 zum Aufwärmen
• Mittel — 6×6 für Strategie-Aufbau
• Schwer — klassische 9×9 Sudoku puzzles
• Sehr schwer — 12×12 große Sudoku-Boards
• Extrem schwer — 16×16 Riesen-Sudoku
• Unlösbar — 25×25 Ultimate-Challenge (trotzdem eindeutig lösbar)

Egal ob schnelle klassische Runde oder langes Brain-Training: Jede Stufe liefert endlose Sudoku puzzles.

TÄGLICHE CHALLENGES
Bleib dran mit Daily-Sudoku für alle Schwierigkeiten. Absolviere die heutigen Boards, baue deinen Streak auf und komme morgen für frische Rätsel zurück. Ideal für Gewohnheit und kurze, fokussierte Sessions.

SPIELHILFEN ZUM VERBESSERN
• Notizen / Pencil Marks für Kandidaten
• Undo zum sicheren Zurücknehmen
• Tipps, wenn du einen Impuls brauchst
• Konfliktmarkierung bei Fehlern
• Timer und Bestzeiten pro Schwierigkeit
• Klares, kontrastreiches Board für lange Sessions

PAUSE & WEITERSPIELEN
Verlasse ein Sudoku game jederzeit — der Stand wird pro Schwierigkeit gespeichert. Auf der Startseite kannst du:
• Pausierte Boards fortsetzen
• Neu starten
• Ein gespeichertes Spiel beenden, ohne neu zu beginnen

ONLINE-HIGHSCORES & CLOUD-SYNC
Melde dich mit Google an, um online Highscores zu spielen und Stats geräteübergreifend zu syncen. Lieber offline? Das volle Sudoku game funktioniert auch ohne Login — Online-Features bleiben optional.

FÜR WEN IST DIESE SUDOKU APP
• Einsteiger, die classic sudoku lernen
• Daily-Spieler mit Fokus auf ein schönes free Sudoku game
• Fans von Sudoku puzzles jenseits von 9×9
• Unterwegs offline Brain Games
• Wettbewerbsspieler mit Bestzeiten und Rangliste

TIPPS FÜR EINE STARKE SESSION
1. Warm-up mit Leicht oder Mittel
2. Notizen-Modus für Kandidaten nutzen
3. Daily Challenge für den Streak
4. Extrem oder Unlösbar für die tiefe Sudoku game Challenge

DATENSCHUTZ & NUTZUNGSBEDINGUNGEN
Transparent und nachvollziehbar:
Datenschutz: ${PRIVACY}
Nutzungsbedingungen: ${TERMS}
Kontakt: ${EMAIL}

SUCHBEGRIFFE
Dieses free Sudoku game richtet sich an Menschen, die suchen nach: sudoku game, sudoku puzzles, sudoku app, classic sudoku, free sudoku, daily sudoku, Gehirnjogging, Zahlenrätsel, Logikspiele und offline Sudoku.

Lade Lumina Sudoku und starte jetzt dein nächstes Sudoku game — von einfachen 4×4-Boards bis zu den größten 25×25 Sudoku puzzles. Bessere Konzentration, entspanntes Spielen und modernes Design bei jedem Start.

Danke fürs Testen und Spielen von Lumina Sudoku. Regelmäßige Updates halten das Sudoku game aktiv und verbessern es mit Community-Feedback.`;

async function main() {
  assertLen("TITLE_DE", TITLE_DE, 30);
  assertLen("TITLE_EN", TITLE_EN, 30);
  assertLen("SHORT_DE", SHORT_DE, 80);
  assertLen("SHORT_EN", SHORT_EN, 80);
  console.log("FULL_DE", FULL_DE.length);
  console.log("FULL_EN", FULL_EN.length);
  if (FULL_DE.length < 3000 || FULL_EN.length < 3000) {
    throw new Error("full description must be >= 3000 chars");
  }

  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;

  for (const [lang, title, shortDesc, full] of [
    ["de-DE", TITLE_DE, SHORT_DE, FULL_DE],
    ["en-US", TITLE_EN, SHORT_EN, FULL_EN],
  ]) {
    await play.edits.listings.update({
      packageName: PACKAGE,
      editId,
      language: lang,
      requestBody: {
        language: lang,
        title,
        shortDescription: shortDesc,
        fullDescription: full.slice(0, 4000),
      },
    });
    console.log("listing ok", lang, "fullLen", Math.min(full.length, 4000));
  }

  try {
    await play.edits.details.update({
      packageName: PACKAGE,
      editId,
      requestBody: {
        defaultLanguage: "de-DE",
        contactEmail: EMAIL,
        contactWebsite: PRIVACY,
      },
    });
  } catch (e) {
    console.log("details warn", e.message);
  }

  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS store listing ASO updated");
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
