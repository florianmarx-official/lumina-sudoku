const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const VC = "3";

const notesDe = `Neu in Lumina Sudoku 1.1.0

• Drei Schwierigkeitsstufen mit unterschiedlichen Rastern: Leicht 4x4, Mittel 6x6, Schwer 9x9
• Unendlich viele Puzzles pro Stufe
• Online-Highscores (Bestzeiten) zwischen Installationen
• Anzeigename wählbar
• Tägliche Challenge mit Streak
• Notizen, Tipps, Undo und Konfliktmarkierung
• Moderne Material-Design-Oberfläche
• Verbesserte Store-Darstellung und Stabilität`;

const notesEn = `What's new in Lumina Sudoku 1.1.0

• Three difficulty levels with different grids: Easy 4x4, Medium 6x6, Hard 9x9
• Endless puzzles per difficulty
• Online highscores (best times) across installations
• Custom display name
• Daily challenge with streak
• Notes, hints, undo, and conflict highlighting
• Modern Material Design UI
• Improved store listing and stability`;

async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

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
          name: "Lumina Sudoku 1.1.0 closed",
          versionCodes: [VC],
          status: "draft",
          releaseNotes,
        },
      ],
    },
  });
  console.log("alpha (closed testing) release notes set");

  try {
    await play.edits.tracks.update({
      packageName: PACKAGE,
      editId,
      track: "internal",
      requestBody: {
        track: "internal",
        releases: [
          {
            name: "Lumina Sudoku 1.1.0",
            versionCodes: [VC],
            status: "completed",
            releaseNotes,
          },
        ],
      },
    });
    console.log("internal release notes set");
  } catch (e) {
    console.log("internal failed:", e.message);
    if (e.response) console.log(JSON.stringify(e.response.data));
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));

  const e2 = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const tracks = await play.edits.tracks.list({ packageName: PACKAGE, editId: e2.data.id });
  for (const t of tracks.data.tracks || []) {
    if (!t.releases) continue;
    for (const r of t.releases) {
      console.log("\nTRACK", t.track, "|", r.name, "|", r.status);
      for (const n of r.releaseNotes || []) {
        console.log("---", n.language, "---");
        console.log(n.text);
      }
    }
  }
  await play.edits.delete({ packageName: PACKAGE, editId: e2.data.id }).catch(() => {});
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
