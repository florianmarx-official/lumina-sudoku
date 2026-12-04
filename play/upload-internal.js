/**
 * Upload app-release.aab to Google Play internal testing track.
 *
 * Prerequisites:
 * 1. Play Console developer account exists
 * 2. App with package com.luminasudoku.app created in Play Console
 * 3. Service account invited in Play Console → Users and permissions
 *    Email: play-console-upload@lumina-sudoku-80585.iam.gserviceaccount.com
 *    Rights: at least "Release to testing tracks" + "View app information"
 * 4. Accept Play App Signing on first upload (console) if prompted
 *
 * Usage (from repo root or play/):
 *   node play/upload-internal.js
 *   node play/upload-internal.js --status
 */
const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE_NAME = "com.luminasudoku.app";
const TRACK = "internal";
const KEY_FILE = path.join(__dirname, "play-service-account.json");
const AAB_CANDIDATES = [
  path.join(__dirname, "..", "app", "build", "outputs", "bundle", "release", "app-release.aab"),
  path.join(process.env.USERPROFILE || "", "OneDrive", "Desktop", "LuminaSudoku-1.0.0-internal.aab"),
];

async function getAuth() {
  if (!fs.existsSync(KEY_FILE)) {
    throw new Error("Missing " + KEY_FILE);
  }
  const auth = new google.auth.GoogleAuth({
    keyFile: KEY_FILE,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  return auth.getClient();
}

async function main() {
  const statusOnly = process.argv.includes("--status");
  const authClient = await getAuth();
  const play = google.androidpublisher({ version: "v3", auth: authClient });

  // Probe access
  try {
    const edit = await play.edits.insert({ packageName: PACKAGE_NAME, requestBody: {} });
    const editId = edit.data.id;
    console.log("OK: API access works. editId=" + editId);

    if (statusOnly) {
      const tracks = await play.edits.tracks.list({ packageName: PACKAGE_NAME, editId });
      console.log(JSON.stringify(tracks.data, null, 2));
      await play.edits.delete({ packageName: PACKAGE_NAME, editId });
      return;
    }

    const aab = AAB_CANDIDATES.find((p) => fs.existsSync(p));
    if (!aab) {
      throw new Error("AAB not found. Run: gradlew.bat bundleRelease\nTried:\n" + AAB_CANDIDATES.join("\n"));
    }
    console.log("Uploading:", aab);

    const res = await play.edits.bundles.upload({
      packageName: PACKAGE_NAME,
      editId,
      media: {
        mimeType: "application/octet-stream",
        body: fs.createReadStream(aab),
      },
    });
    const versionCode = res.data.versionCode;
    console.log("Uploaded versionCode:", versionCode);

    await play.edits.tracks.update({
      packageName: PACKAGE_NAME,
      editId,
      track: TRACK,
      requestBody: {
        track: TRACK,
        releases: [
          {
            name: "1.0.0 internal",
            versionCodes: [String(versionCode)],
            status: "completed",
            releaseNotes: [
              {
                language: "de-DE",
                text: "Erste interne Testversion: 4×4 / 6×6 / 9×9, Highscores, Material Design.",
              },
            ],
          },
        ],
      },
    });
    console.log("Track 'internal' updated");

    const committed = await play.edits.commit({ packageName: PACKAGE_NAME, editId });
    console.log("Committed:", JSON.stringify(committed.data));
    console.log("\nSUCCESS: Internal test release uploaded.");
    console.log("Open: https://play.google.com/console/u/0/developers → Lumina Sudoku → Interner Test");
  } catch (e) {
    const msg = e.errors ? JSON.stringify(e.errors, null, 2) : e.message;
    const data = e.response && e.response.data ? JSON.stringify(e.response.data, null, 2) : "";
    console.error("\nUPLOAD FAILED\n", msg, "\n", data);
    console.error(`
Nächste Schritte bei typischen Fehlern:
- packageNotFound / 404: App in Play Console anlegen (Package com.luminasudoku.app)
- 403 permission: Service Account einladen:
  ${require(KEY_FILE).client_email}
  Play Console → Nutzer und Berechtigungen → Nutzer einladen → Admin oder
  „Versionen in Testtracks freigeben“ + App-Zugriff
- Nach Einladung 5–15 Min warten, dann erneut: node play/upload-internal.js
`);
    process.exit(1);
  }
}

main();
