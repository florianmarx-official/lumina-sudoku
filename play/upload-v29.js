const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.6.0";

const notesDe =
  "Lumina Sudoku 1.6.0\n\n" +
  "• Android-17-Oberflaeche: groessere Flaechen, kraeftigere Schrift, Pillen-Buttons\n" +
  "• Play Games v2 mit Spielstatistiken nach jedem geloesten Raetsel\n" +
  "• Sidekick-Griff oben rechts, weg vom Spielfeld";
const notesEn =
  "Lumina Sudoku 1.6.0\n\n" +
  "• Android 17 look: larger surfaces, stronger type, pill buttons\n" +
  "• Play Games v2 game stats after every solved puzzle\n" +
  "• Sidekick handle at the top right, away from the board";

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing");
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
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
  for (const track of ["internal", "alpha", "production"]) {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track,
      requestBody: {
        track,
        releases: [{
          name: "Lumina Sudoku " + VERSION_NAME,
          versionCodes: [vc],
          status: "completed",
          releaseNotes,
        }],
      },
    });
    console.log("TRACK OK", track, vc);
  }
  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response && e.response.data) console.error(JSON.stringify(e.response.data));
  process.exit(1);
});
