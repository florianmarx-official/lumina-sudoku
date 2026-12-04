const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.2.4";

const notesDe = `Neu in Lumina Sudoku 1.2.4

• Google-Login: Account-Picker (Sign in with Google) + Legacy-Fallback
• Bessere Fehlermeldungen bei Play Games
• Play Games APP_ID als String fix`;

const notesEn = `What's new in Lumina Sudoku 1.2.4

• Google Sign-In: account picker + legacy fallback
• Clearer Play Games error messages
• Play Games APP_ID string fix`;

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing: " + AAB);
  console.log("AAB", fs.statSync(AAB).size, fs.statSync(AAB).mtime);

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
  console.log("Uploaded", vc);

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
    console.log(track, "OK");
  }

  await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
