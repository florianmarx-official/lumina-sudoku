const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const KEY = path.join(__dirname, "play-service-account.json");
const PRIVACY = "https://lumina-sudoku-80585.web.app/";
const TERMS = "https://lumina-sudoku-80585.web.app/terms.html";
const VERSION_NAME = "1.5.6";

const SHORT_DE = "Sudoku gratis: 4x4–25x25, Daily, Notizen, Highscores, Pause";
const SHORT_EN = "Free Sudoku: 4x4–25x25, dailies, notes, highscores, pause";

const FULL_DE =
  "Lumina Sudoku – modernes Free Sudoku mit klarem Material Design.\n\n" +
  "SCHWIERIGKEITEN & RASTER\n" +
  "• Leicht 4×4 · Mittel 6×6 · Schwer 9×9\n" +
  "• Sehr schwer 12×12 · Extrem 16×16 · Unlösbar 25×25\n\n" +
  "FEATURES\n" +
  "• Unendlich viele Sudoku-Puzzles pro Stufe\n" +
  "• Tägliche Challenges mit Streak (alle Schwierigkeiten)\n" +
  "• Notizen / Pencil Marks, Tipps, Undo, Konflikt-Hilfe\n" +
  "• Pause & Weiterspielen pro Schwierigkeit\n" +
  "• Timer, Bestzeiten und Statistiken\n" +
  "• Online-Highscores mit Google-Login und Cloud-Sync\n" +
  "• Offline spielbar – Online optional\n\n" +
  "Perfekt zum Gehirnjogging: klassisches Sudoku und Riesen-Raster in einer App.\n\n" +
  "Datenschutz: " + PRIVACY + "\n" +
  "Nutzungsbedingungen: " + TERMS + "\n" +
  "Kontakt: florianmarx75@gmail.com";

const FULL_EN =
  "Lumina Sudoku – modern free Sudoku with clean Material Design.\n\n" +
  "DIFFICULTIES & GRIDS\n" +
  "• Easy 4×4 · Medium 6×6 · Hard 9×9\n" +
  "• Expert 12×12 · Extreme 16×16 · Impossible 25×25\n\n" +
  "FEATURES\n" +
  "• Endless Sudoku puzzles per level\n" +
  "• Daily challenges with streak (all difficulties)\n" +
  "• Notes / pencil marks, hints, undo, conflict highlights\n" +
  "• Pause & continue per difficulty\n" +
  "• Timer, best times and stats\n" +
  "• Online highscores with Google sign-in and cloud sync\n" +
  "• Play offline – online optional\n\n" +
  "Brain training made beautiful: classic Sudoku and giant grids in one app.\n\n" +
  "Privacy: " + PRIVACY + "\n" +
  "Terms: " + TERMS + "\n" +
  "Contact: florianmarx75@gmail.com";

const notesDe =
  "Neu in Lumina Sudoku 1.5.6\n\n" +
  "• Willkommens-Tour für neue Spieler\n" +
  "• Datenschutz & Nutzungsbedingungen in der App\n" +
  "• App bewerten\n" +
  "• Bestätigung beim Beenden (Zurück auf der Startseite)\n" +
  "• Auto-Login / Session-Wiederherstellung verbessert";

const notesEn =
  "What's new in Lumina Sudoku 1.5.6\n\n" +
  "• Welcome tour for new players\n" +
  "• Privacy policy & terms in the app\n" +
  "• Rate the app\n" +
  "• Exit confirmation on home back press\n" +
  "• Improved auto-login / session restore";

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing");
  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;

  for (const [lang, title, shortDesc, full] of [
    ["de-DE", "Lumina Sudoku", SHORT_DE, FULL_DE],
    ["en-US", "Lumina Sudoku", SHORT_EN, FULL_EN],
  ]) {
    await play.edits.listings.update({
      packageName: PACKAGE,
      editId,
      language: lang,
      requestBody: {
        language: lang,
        title,
        shortDescription: shortDesc.slice(0, 80),
        fullDescription: full.slice(0, 4000),
      },
    });
    console.log("listing", lang, "ok");
  }

  // details / privacy
  try {
    await play.edits.details.update({
      packageName: PACKAGE,
      editId,
      requestBody: {
        defaultLanguage: "de-DE",
        contactEmail: "florianmarx75@gmail.com",
        contactWebsite: PRIVACY,
      },
    });
  } catch (e) {
    console.log("details warn", e.message);
  }

  const up = await play.edits.bundles.upload({
    packageName: PACKAGE,
    editId,
    media: { mimeType: "application/octet-stream", body: fs.createReadStream(AAB) },
  });
  const vc = String(up.data.versionCode);
  const releaseNotes = [
    { language: "de-DE", text: notesDe },
    { language: "en-US", text: notesEn },
  ];
  for (const track of ["alpha", "internal"]) {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track,
      requestBody: {
        track,
        releases: [
          {
            name: "Lumina Sudoku " + VERSION_NAME,
            versionCodes: [vc],
            status: "completed",
            releaseNotes,
          },
        ],
      },
    });
  }
  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
