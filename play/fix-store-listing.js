/**
 * Full store-listing refresh for Lumina Sudoku.
 * Fixes incomplete multi-language assets and cleans metadata for Play display.
 */
const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const KEY = path.join(__dirname, "play-service-account.json");
const PRIVACY = "https://lumina-sudoku-80585.web.app/";
const EMAIL = "florianmarx75@gmail.com";

const TITLE = "Lumina Sudoku";
const SHORT_DE = "Modernes Sudoku mit 4x4, 6x6, 9x9 und Online-Highscores";
const SHORT_EN = "Modern Sudoku with 4x4, 6x6, 9x9 grids and online highscores";
// max 80 chars
console.assert(SHORT_DE.length <= 80, "DE short too long", SHORT_DE.length);
console.assert(SHORT_EN.length <= 80, "EN short too long", SHORT_EN.length);

const FULL_DE =
  "Lumina Sudoku ist ein modernes Sudoku mit klarem Material Design und drei Schwierigkeitsstufen:\n\n" +
  "• Leicht: 4x4 Raster\n" +
  "• Mittel: 6x6 Raster\n" +
  "• Schwer: 9x9 Raster (klassisches Sudoku)\n\n" +
  "Funktionen:\n" +
  "• Unendlich viele Puzzles pro Stufe\n" +
  "• Taegliche Challenge mit Streak\n" +
  "• Notizen, Tipps, Undo, Konfliktmarkierung\n" +
  "• Timer und Bestzeiten\n" +
  "• Online-Highscores zwischen Geraeten\n" +
  "• Statistiken und Teilen des Erfolgs\n\n" +
  "Spiele offline – Highscores optional online.\n\n" +
  "Datenschutz: " +
  PRIVACY +
  "\nKontakt: " +
  EMAIL;

const FULL_EN =
  "Lumina Sudoku is a modern Sudoku game with Material Design and three difficulty levels:\n\n" +
  "• Easy: 4x4 grid\n" +
  "• Medium: 6x6 grid\n" +
  "• Hard: 9x9 classic Sudoku\n\n" +
  "Features:\n" +
  "• Endless puzzles per difficulty\n" +
  "• Daily challenge with streak\n" +
  "• Notes, hints, undo, conflict highlighting\n" +
  "• Timer and best times\n" +
  "• Online highscores across devices\n" +
  "• Stats and share\n\n" +
  "Play offline – optional online highscores.\n\n" +
  "Privacy: " +
  PRIVACY +
  "\nContact: " +
  EMAIL;

async function uploadImage(play, editId, language, imageType, filePath, mimeType) {
  if (!fs.existsSync(filePath)) throw new Error("missing " + filePath);
  try {
    await play.edits.images.deleteall({ packageName: PACKAGE, editId, language, imageType });
  } catch (_) {}
  const res = await play.edits.images.upload({
    packageName: PACKAGE,
    editId,
    language,
    imageType,
    media: { mimeType, body: fs.createReadStream(filePath) },
  });
  console.log("IMG", language, imageType, path.basename(filePath), res.data.image && res.data.image.id);
}

async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });

  // Data safety re-submit if filled csv exists
  const csvPath = path.join(__dirname, "data_safety_filled.csv");
  if (fs.existsSync(csvPath)) {
    try {
      await play.applications.dataSafety({
        packageName: PACKAGE,
        requestBody: { safetyLabels: fs.readFileSync(csvPath, "utf8") },
      });
      console.log("DATA_SAFETY OK");
    } catch (e) {
      console.log("DATA_SAFETY", e.message);
      if (e.response) console.log(JSON.stringify(e.response.data));
    }
  }

  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

  await play.edits.details.update({
    packageName: PACKAGE,
    editId,
    requestBody: {
      defaultLanguage: "de-DE",
      contactEmail: EMAIL,
      contactWebsite: PRIVACY,
    },
  });
  console.log("DETAILS OK");

  for (const [language, shortDescription, fullDescription] of [
    ["de-DE", SHORT_DE, FULL_DE],
    ["en-US", SHORT_EN, FULL_EN],
  ]) {
    await play.edits.listings.update({
      packageName: PACKAGE,
      editId,
      language,
      requestBody: {
        language,
        title: TITLE,
        shortDescription,
        fullDescription,
      },
    });
    console.log("LISTING OK", language, "title=", TITLE, "shortLen=", shortDescription.length);
  }

  const icon = path.join(__dirname, "play_icon_512.png");
  const featureJpg = path.join(__dirname, "feature_graphic_1024x500.jpg");
  const featurePng = path.join(__dirname, "feature_graphic_1024x500.png");
  const feature = fs.existsSync(featureJpg) ? featureJpg : featurePng;
  const featureMime = feature.endsWith(".jpg") ? "image/jpeg" : "image/png";

  for (const lang of ["de-DE", "en-US"]) {
    await uploadImage(play, editId, lang, "icon", icon, "image/png");
    await uploadImage(play, editId, lang, "featureGraphic", feature, featureMime);
  }

  // Phone screenshots – prefer JPEG 24-bit
  const phoneDirJpg = path.join(__dirname, "screenshots", "phone-jpg");
  const phoneDirPng = path.join(__dirname, "screenshots", "png");
  const phoneDir = fs.existsSync(phoneDirJpg) ? phoneDirJpg : phoneDirPng;
  const phoneFiles = fs
    .readdirSync(phoneDir)
    .filter((f) => /\.(jpg|png)$/i.test(f))
    .sort()
    .map((f) => path.join(phoneDir, f));

  for (const lang of ["de-DE", "en-US"]) {
    try {
      await play.edits.images.deleteall({
        packageName: PACKAGE,
        editId,
        language: lang,
        imageType: "phoneScreenshots",
      });
    } catch (_) {}
    for (const file of phoneFiles) {
      const mime = file.endsWith(".png") ? "image/png" : "image/jpeg";
      await play.edits.images.upload({
        packageName: PACKAGE,
        editId,
        language: lang,
        imageType: "phoneScreenshots",
        media: { mimeType: mime, body: fs.createReadStream(file) },
      });
      console.log("PHONE", lang, path.basename(file));
    }
  }

  // Tablet screenshots if present
  const tabletDir = path.join(__dirname, "screenshots", "tablet-png");
  if (fs.existsSync(tabletDir)) {
    const tabs = fs
      .readdirSync(tabletDir)
      .filter((f) => f.endsWith(".png"))
      .sort()
      .map((f) => path.join(tabletDir, f));
    for (const lang of ["de-DE", "en-US"]) {
      for (const imageType of ["sevenInchScreenshots", "tenInchScreenshots"]) {
        try {
          await play.edits.images.deleteall({ packageName: PACKAGE, editId, language: lang, imageType });
        } catch (_) {}
        for (const file of tabs) {
          await play.edits.images.upload({
            packageName: PACKAGE,
            editId,
            language: lang,
            imageType,
            media: { mimeType: "image/png", body: fs.createReadStream(file) },
          });
        }
        console.log("TABLET", lang, imageType, tabs.length);
      }
    }
  }

  // Keep internal track release as-is (version already completed)
  // Re-assert internal release notes with app name
  try {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: "internal",
      requestBody: {
        track: "internal",
        releases: [
          {
            name: "Lumina Sudoku 1.0.1",
            versionCodes: ["2"],
            status: "completed",
            releaseNotes: [
              {
                language: "de-DE",
                text: "Lumina Sudoku – Interne Testversion mit 4x4, 6x6, 9x9 und Highscores.",
              },
              {
                language: "en-US",
                text: "Lumina Sudoku – internal test with 4x4, 6x6, 9x9 and highscores.",
              },
            ],
          },
        ],
      },
    });
    console.log("INTERNAL TRACK notes updated");
  } catch (e) {
    console.log("TRACK", e.message);
    if (e.response) console.log(JSON.stringify(e.response.data));
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));

  // Verify
  const edit2 = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const id2 = edit2.data.id;
  const listings = await play.edits.listings.list({ packageName: PACKAGE, editId: id2 });
  const details = await play.edits.details.get({ packageName: PACKAGE, editId: id2 });
  console.log("\n=== VERIFY DETAILS ===", JSON.stringify(details.data));
  console.log("=== VERIFY LISTINGS ===");
  for (const l of listings.data.listings || []) {
    console.log(l.language, "| title:", l.title, "| short:", l.shortDescription);
  }
  for (const language of ["de-DE", "en-US"]) {
    for (const imageType of ["icon", "featureGraphic", "phoneScreenshots"]) {
      const list = await play.edits.images.list({ packageName: PACKAGE, editId: id2, language, imageType });
      console.log("IMG", language, imageType, (list.data.images || []).length);
    }
  }
  await play.edits.delete({ packageName: PACKAGE, editId: id2 }).catch(() => {});
  console.log("\nDONE store listing refresh");
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
