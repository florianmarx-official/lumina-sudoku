const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");

const notesDe = `Neu in Lumina Sudoku 1.2.0

• Login: Google und Play Games (kein Apple)
• Play Games Projekt-ID im Manifest
• Online-Highscores ueber Firebase (Firestore)
• Drei Raster: Leicht 4x4, Mittel 6x6, Schwer 9x9
• Taegliche Challenge, Notizen, Tipps, Undo
• Material Design und Store-Assets`;

const notesEn = `What's new in Lumina Sudoku 1.2.0

• Sign-in: Google and Play Games (no Apple)
• Play Games project ID in manifest
• Online highscores via Firebase (Firestore)
• Three grids: Easy 4x4, Medium 6x6, Hard 9x9
• Daily challenge, notes, hints, undo
• Material Design and store assets`;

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

  // Closed testing (alpha)
  await play.edits.tracks.update({
    packageName: PACKAGE,
    editId,
    track: "alpha",
    requestBody: {
      track: "alpha",
      releases: [
        {
          name: "Lumina Sudoku 1.2.0 closed",
          versionCodes: [vc],
          status: "completed",
          releaseNotes,
        },
      ],
    },
  });
  console.log("alpha completed OK");

  // Internal
  try {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: "internal",
      requestBody: {
        track: "internal",
        releases: [
          {
            name: "Lumina Sudoku 1.2.0",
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
    if (e.response) console.log(JSON.stringify(e.response.data));
    // fallback draft if completed fails
    try {
      await play.edits.tracks.update({
        packageName: PACKAGE,
        editId,
        track: "internal",
        requestBody: {
          track: "internal",
          releases: [
            {
              name: "Lumina Sudoku 1.2.0",
              versionCodes: [vc],
              status: "draft",
              releaseNotes,
            },
          ],
        },
      });
      console.log("internal draft OK");
    } catch (e2) {
      console.log("internal draft fail", e2.message);
    }
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));

  const e2 = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const tracks = await play.edits.tracks.list({ packageName: PACKAGE, editId: e2.data.id });
  for (const t of tracks.data.tracks || []) {
    if (!t.releases?.length) continue;
    for (const r of t.releases) {
      console.log("TRACK", t.track, r.name, "vc=" + (r.versionCodes || []).join(","), r.status);
    }
  }
  await play.edits.delete({ packageName: PACKAGE, editId: e2.data.id }).catch(() => {});
  console.log("SUCCESS version", vc, "uploaded");
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  // retry alpha as draft if completed blocked
  process.exit(1);
});
