const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const KEY = path.join(__dirname, "play-service-account.json");
const PNG_DIR = path.join(__dirname, "screenshots", "png");

async function main() {
  const files = fs
    .readdirSync(PNG_DIR)
    .filter((f) => f.endsWith(".png"))
    .sort()
    .map((f) => path.join(PNG_DIR, f));
  if (files.length < 2) throw new Error("Need at least 2 screenshots in " + PNG_DIR);

  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });

  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

  // Clear existing phone screenshots for de-DE
  try {
    await play.edits.images.deleteall({
      packageName: PACKAGE,
      editId,
      language: "de-DE",
      imageType: "phoneScreenshots",
    });
    console.log("cleared old phoneScreenshots");
  } catch (e) {
    console.log("clear note", e.message);
  }

  for (const file of files) {
    const res = await play.edits.images.upload({
      packageName: PACKAGE,
      editId,
      language: "de-DE",
      imageType: "phoneScreenshots",
      media: {
        mimeType: "image/png",
        body: fs.createReadStream(file),
      },
    });
    console.log("uploaded", path.basename(file), res.data.image && res.data.image.id);
  }

  // Also en-US for completeness
  try {
    await play.edits.images.deleteall({
      packageName: PACKAGE,
      editId,
      language: "en-US",
      imageType: "phoneScreenshots",
    });
  } catch (_) {}
  for (const file of files.slice(0, 4)) {
    try {
      await play.edits.images.upload({
        packageName: PACKAGE,
        editId,
        language: "en-US",
        imageType: "phoneScreenshots",
        media: { mimeType: "image/png", body: fs.createReadStream(file) },
      });
      console.log("en-US", path.basename(file));
    } catch (e) {
      console.log("en-US skip", e.message);
    }
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));
  console.log("SUCCESS: uploaded", files.length, "phone screenshots (de-DE)");
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
