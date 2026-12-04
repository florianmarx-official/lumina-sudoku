/**
 * Upload app-release.aab as closed (alpha) + internal test — version 1.2.1
 */
const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const AAB = path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab");
const VERSION_NAME = "1.2.1";

const notesDe = `Neu in Lumina Sudoku 1.2.1

• Play Games: 4 Bestenlisten (Leicht/Mittel/Schwer/Daily)
• Play Games: 10 Erfolge (erstes Puzzle, Schwierigkeit, Speed, ohne Tipps, …)
• Erfolge und Bestzeiten werden nach einem Sieg an Play Games gesendet
• Login: Google und Play Games
• Online-Highscores weiterhin über Firebase`;

const notesEn = `What's new in Lumina Sudoku 1.2.1

• Play Games: 4 leaderboards (Easy/Medium/Hard/Daily)
• Play Games: 10 achievements (first win, difficulty, speed, no hints, …)
• Achievements and best times submitted to Play Games on win
• Sign-in: Google and Play Games
• Online highscores still via Firebase`;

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

  await play.edits.tracks.update({
    packageName: PACKAGE,
    editId,
    track: "alpha",
    requestBody: {
      track: "alpha",
      releases: [
        {
          name: `Lumina Sudoku ${VERSION_NAME} closed`,
          versionCodes: [vc],
          status: "completed",
          releaseNotes,
        },
      ],
    },
  });
  console.log("alpha completed OK");

  try {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: "internal",
      requestBody: {
        track: "internal",
        releases: [
          {
            name: `Lumina Sudoku ${VERSION_NAME}`,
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
    try {
      await play.edits.tracks.update({
        packageName: PACKAGE,
        editId,
        track: "internal",
        requestBody: {
          track: "internal",
          releases: [
            {
              name: `Lumina Sudoku ${VERSION_NAME}`,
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
  console.log("SUCCESS version", vc, VERSION_NAME, "uploaded");
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
