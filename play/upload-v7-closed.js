const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.2.2";

const notesDe = `Neu in Lumina Sudoku 1.2.2

• Google Login mit OAuth/Web-Client konfiguriert
• Play Games SDK-Initialisierung
• Play Games Bestenlisten und Erfolge
• Online-Highscores uber Firebase`;

const notesEn = `What's new in Lumina Sudoku 1.2.2

• Google Sign-In with OAuth/Web client configured
• Play Games SDK initialization
• Play Games leaderboards and achievements
• Online highscores via Firebase`;

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing: " + AAB);
  console.log("AAB", AAB, fs.statSync(AAB).size, fs.statSync(AAB).mtime);

  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

  const up = await play.edits.bundles.upload({
    packageName: PACKAGE,
    editId,
    media: { mimeType: "application/octet-stream", body: fs.createReadStream(AAB) },
  });
  const vc = String(up.data.versionCode);
  console.log("Uploaded versionCode", vc);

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
            name: `Lumina Sudoku ${VERSION_NAME}${track === "alpha" ? " closed" : ""}`,
            versionCodes: [vc],
            status: "completed",
            releaseNotes,
          },
        ],
      },
    });
    console.log(track, "completed OK");
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));
  console.log("SUCCESS version", vc, VERSION_NAME);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
