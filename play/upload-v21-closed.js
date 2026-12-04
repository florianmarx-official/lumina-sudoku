const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.5.0";

const notesDe = `Neu in Lumina Sudoku 1.5.0

• Drei neue Schwierigkeitsgrade mit groesseren Rastern: Sehr schwer (12x12), Extrem schwer (16x16), Unloesbar (25x25)
• Sechs taegliche Challenges
• Neue Imagine-Icons und individuelle Hintergruende pro Stufe
• Atmosphaere auch im Spiel und auf dem Gewinner-Bildschirm
• Startseite aufgeraeumt`;

const notesEn = `What's new in Lumina Sudoku 1.5.0

• Three new difficulties with larger grids: Expert (12x12), Extreme (16x16), Impossible (25x25)
• Six daily challenges
• New Imagine icons and unique backgrounds per difficulty
• Matching atmosphere in-game and on the win screen
• Cleaner home screen`;

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing: " + AAB);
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
