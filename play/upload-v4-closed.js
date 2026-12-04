const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");

const notesDe = `Neu in Lumina Sudoku 1.1.1

• Fix: Kompatibilitaet mit Android 14 und aelter (removeFirst/removeLast)
• Keine Werbe-ID (App ohne Werbung)
• Drei Raster: Leicht 4x4, Mittel 6x6, Schwer 9x9
• Online-Highscores und taegliche Challenge
• Notizen, Tipps, Undo, Material Design`;

const notesEn = `What's new in Lumina Sudoku 1.1.1

• Fix: Android 14 and below compatibility (removeFirst/removeLast)
• No advertising ID (ad-free app)
• Three grids: Easy 4x4, Medium 6x6, Hard 9x9
• Online highscores and daily challenge
• Notes, hints, undo, Material Design`;

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing: " + AAB);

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

  await play.edits.tracks.update({
    packageName: PACKAGE,
    editId,
    track: "alpha",
    requestBody: {
      track: "alpha",
      releases: [
        {
          name: "Lumina Sudoku 1.1.1 closed",
          versionCodes: [vc],
          status: "draft",
          releaseNotes,
        },
      ],
    },
  });
  console.log("alpha draft OK");

  try {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: "internal",
      requestBody: {
        track: "internal",
        releases: [
          {
            name: "Lumina Sudoku 1.1.1",
            versionCodes: [vc],
            status: "completed",
            releaseNotes,
          },
        ],
      },
    });
    console.log("internal completed OK");
  } catch (e) {
    console.log("internal", e.message);
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));
  console.log("SUCCESS v" + vc + " uploaded – fill Advertising ID form in Play Console: NO");
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
