const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const KEY = path.join(__dirname, "play-service-account.json");
const PNG_DIR = path.join(__dirname, "screenshots", "tablet-png");

const TYPES = ["sevenInchScreenshots", "tenInchScreenshots"];

async function main() {
  const files = fs
    .readdirSync(PNG_DIR)
    .filter((f) => f.endsWith(".png"))
    .sort()
    .map((f) => path.join(PNG_DIR, f));
  if (files.length < 2) throw new Error("Need at least 2 tablet screenshots in " + PNG_DIR);

  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });

  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

  for (const lang of ["de-DE", "en-US"]) {
    for (const imageType of TYPES) {
      try {
        await play.edits.images.deleteall({
          packageName: PACKAGE,
          editId,
          language: lang,
          imageType,
        });
        console.log("cleared", imageType, lang);
      } catch (e) {
        console.log("clear", imageType, lang, e.message);
      }

      for (const file of files) {
        try {
          const res = await play.edits.images.upload({
            packageName: PACKAGE,
            editId,
            language: lang,
            imageType,
            media: {
              mimeType: "image/png",
              body: fs.createReadStream(file),
            },
          });
          console.log("uploaded", imageType, lang, path.basename(file), res.data.image && res.data.image.id);
        } catch (e) {
          console.error("FAIL", imageType, lang, path.basename(file), e.message);
          if (e.response) console.error(JSON.stringify(e.response.data));
        }
      }
    }
  }

  const committed = await play.edits.commit({ packageName: PACKAGE, editId });
  console.log("COMMITTED", JSON.stringify(committed.data));
  console.log("SUCCESS: tablet screenshots (7\" + 10\") uploaded");
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  process.exit(1);
});
