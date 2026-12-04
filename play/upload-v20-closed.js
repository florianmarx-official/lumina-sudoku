const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.4.3";

const notesDe = `Neu in Lumina Sudoku 1.4.3

• App-Icon: Foreground vollflaechig (kein weisser Rand)
• Background und Foreground deckungsgleich`;

const notesEn = `What's new in Lumina Sudoku 1.4.3

• App icon: full-bleed foreground (no white border)
• Background and foreground match edge-to-edge`;

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing");
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;

  // Store listing icon
  const icon = path.join(__dirname, "play_icon_512.png");
  for (const lang of ["de-DE", "en-US"]) {
    await play.edits.images.upload({
      packageName: PACKAGE,
      editId,
      language: lang,
      imageType: "icon",
      media: { mimeType: "image/png", body: fs.createReadStream(icon) },
    });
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
  process.exit(1);
});
