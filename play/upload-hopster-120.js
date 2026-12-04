const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.hopster.arcade";
const AAB = path.join(
  process.env.USERPROFILE,
  "source",
  "hopster",
  "dist",
  "hopster-com.hopster.arcade-v1.2.0.aab",
);
const VERSION_NAME = "1.2.0";
const KEY_FILE = path.join(__dirname, "play-service-account.json");
const DRY = process.argv.includes("--status");

const notesDe = `Hopster 1.2.0 — geschlossener Test

• Garten-Glas-UI: Home, Shop, HUD und Pause über dem lebenden Moosgarten
• Pip rund, vollbreites Spielen, schwebende HUD-Pillen
• Freeze-Fix und Samen-Shop`;

const notesEn = `Hopster 1.2.0 — closed testing

• Garden glass UI over the live moss garden
• Round Pip, full-width Play, floating HUD pills
• Freeze fix and seed shop`;

async function main() {
  if (!fs.existsSync(AAB)) throw new Error("AAB missing: " + AAB);
  const auth = new google.auth.GoogleAuth({
    keyFile: KEY_FILE,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("edit", editId);

  const tracks = await play.edits.tracks.list({ packageName: PACKAGE, editId });
  console.log("TRACKS", JSON.stringify(tracks.data, null, 2));

  const already = (tracks.data.tracks || []).some((t) =>
    (t.releases || []).some((r) => (r.versionCodes || []).map(String).includes("3")),
  );
  if (already) {
    await play.edits.delete({ packageName: PACKAGE, editId });
    console.log("ALREADY versionCode 3 is on a track — nothing to upload");
    return;
  }

  if (DRY) {
    await play.edits.delete({ packageName: PACKAGE, editId });
    console.log("status-only, edit discarded");
    return;
  }

  console.log("Uploading", AAB, fs.statSync(AAB).size);
  const up = await play.edits.bundles.upload({
    packageName: PACKAGE,
    editId,
    media: { mimeType: "application/octet-stream", body: fs.createReadStream(AAB) },
  });
  console.log("uploaded", JSON.stringify(up.data, null, 2));
  const vc = String(up.data.versionCode);
  const releaseNotes = [
    { language: "de-DE", text: notesDe },
    { language: "en-US", text: notesEn },
  ];
  for (const track of ["internal", "alpha"]) {
    try {
      const res = await play.edits.tracks.update({
        packageName: PACKAGE,
        editId,
        track,
        requestBody: {
          track,
          releases: [
            {
              name: "Hopster " + VERSION_NAME,
              versionCodes: [vc],
              status: "completed",
              releaseNotes,
            },
          ],
        },
      });
      console.log("track", track, JSON.stringify(res.data, null, 2));
    } catch (e) {
      console.error("track FAIL", track, e.message);
      throw e;
    }
  }
  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("SUCCESS", vc, VERSION_NAME, committed.data);
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response && e.response.data) {
    console.error(JSON.stringify(e.response.data, null, 2));
  }
  process.exit(1);
});
