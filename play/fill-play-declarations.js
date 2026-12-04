/**
 * Fill Play Console declarations via API where supported.
 */
const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const KEY = path.join(__dirname, "play-service-account.json");
const PRIVACY = "https://lumina-sudoku-80585.web.app/";
const CONTACT_EMAIL = "florianmarx75@gmail.com";
const TEMPLATE = path.join(__dirname, "data_safety_template.csv");
const OUT_CSV = path.join(__dirname, "data_safety_filled.csv");

function parseCSV(text) {
  const rows = [];
  let row = [];
  let field = "";
  let inQ = false;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    const n = text[i + 1];
    if (inQ) {
      if (c === '"' && n === '"') {
        field += '"';
        i++;
      } else if (c === '"') inQ = false;
      else field += c;
    } else {
      if (c === '"') inQ = true;
      else if (c === ",") {
        row.push(field);
        field = "";
      } else if (c === "\n") {
        row.push(field);
        rows.push(row);
        row = [];
        field = "";
      } else if (c !== "\r") field += c;
    }
  }
  if (field.length || row.length) {
    row.push(field);
    rows.push(row);
  }
  return rows;
}

function toCSV(rows) {
  return rows
    .map((r) =>
      r
        .map((cell) => {
          const s = cell == null ? "" : String(cell);
          if (/[",\n\r]/.test(s)) return `"${s.replace(/"/g, '""')}"`;
          return s;
        })
        .join(",")
    )
    .join("\n");
}

function fillDataSafetyCsv() {
  const rows = parseCSV(fs.readFileSync(TEMPLATE, "utf8"));
  const index = new Map();
  for (let i = 1; i < rows.length; i++) {
    const q = rows[i][0] || "";
    const r = rows[i][1] || "";
    index.set(`${q}\t${r}`, i);
    rows[i][2] = ""; // clear defaults
  }

  function set(q, r, val) {
    const k = `${q}\t${r || ""}`;
    if (!index.has(k)) {
      console.warn("missing", q, r);
      return false;
    }
    rows[index.get(k)][2] = val;
    return true;
  }

  // Overview
  set("PSL_DATA_COLLECTION_COLLECTS_PERSONAL_DATA", "", "TRUE");
  set("PSL_DATA_COLLECTION_ENCRYPTED_IN_TRANSIT", "", "TRUE");
  set("PSL_DATA_COLLECTION_USER_REQUEST_DELETE", "", "TRUE");

  // Data types selected for Lumina Sudoku
  set("PSL_DATA_TYPES_PERSONAL", "PSL_NAME", "TRUE");
  set("PSL_DATA_TYPES_APP_ACTIVITY", "PSL_USER_INTERACTION", "TRUE");
  set("PSL_DATA_TYPES_APP_ACTIVITY", "PSL_OTHER_APP_ACTIVITY", "TRUE"); // gameplay/highscores
  set("PSL_DATA_TYPES_IDENTIFIERS", "PSL_DEVICE_ID", "TRUE");

  function fillType(type, { optional, purposes }) {
    // collected only (not shared) — Firebase is service provider
    set(`PSL_DATA_USAGE_RESPONSES:${type}:PSL_DATA_USAGE_COLLECTION_AND_SHARING`, "PSL_DATA_USAGE_ONLY_COLLECTED", "TRUE");
    set(`PSL_DATA_USAGE_RESPONSES:${type}:PSL_DATA_USAGE_COLLECTION_AND_SHARING`, "PSL_DATA_USAGE_ONLY_SHARED", "");
    set(`PSL_DATA_USAGE_RESPONSES:${type}:PSL_DATA_USAGE_COLLECTION_AND_SHARING`, "PSL_DATA_USAGE_COLLECTED_AND_SHARED", "");
    set(`PSL_DATA_USAGE_RESPONSES:${type}:PSL_DATA_USAGE_EPHEMERAL`, "", "FALSE");
    set(
      `PSL_DATA_USAGE_RESPONSES:${type}:DATA_USAGE_USER_CONTROL`,
      "PSL_DATA_USAGE_USER_CONTROL_OPTIONAL",
      optional ? "TRUE" : ""
    );
    set(
      `PSL_DATA_USAGE_RESPONSES:${type}:DATA_USAGE_USER_CONTROL`,
      "PSL_DATA_USAGE_USER_CONTROL_REQUIRED",
      optional ? "" : "TRUE"
    );

    const purposeIds = [
      "PSL_APP_FUNCTIONALITY",
      "PSL_ANALYTICS",
      "PSL_DEVELOPER_COMMUNICATIONS",
      "PSL_FRAUD_PREVENTION_SECURITY",
      "PSL_ADVERTISING",
      "PSL_PERSONALIZATION",
      "PSL_ACCOUNT_MANAGEMENT",
    ];
    for (const p of purposeIds) {
      set(
        `PSL_DATA_USAGE_RESPONSES:${type}:DATA_USAGE_COLLECTION_PURPOSE`,
        p,
        purposes.includes(p) ? "TRUE" : ""
      );
      set(`PSL_DATA_USAGE_RESPONSES:${type}:DATA_USAGE_SHARING_PURPOSE`, p, "");
    }
  }

  fillType("PSL_NAME", { optional: true, purposes: ["PSL_APP_FUNCTIONALITY"] });
  fillType("PSL_USER_INTERACTION", { optional: false, purposes: ["PSL_APP_FUNCTIONALITY"] });
  fillType("PSL_OTHER_APP_ACTIVITY", { optional: false, purposes: ["PSL_APP_FUNCTIONALITY"] });
  fillType("PSL_DEVICE_ID", { optional: false, purposes: ["PSL_APP_FUNCTIONALITY"] });

  // Leave all other types' usage blank (not selected)

  const csv = toCSV(rows);
  fs.writeFileSync(OUT_CSV, csv, "utf8");
  console.log("Wrote", OUT_CSV, "bytes", csv.length);
  return csv;
}

async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });

  // Data Safety
  const csv = fillDataSafetyCsv();
  try {
    const res = await play.applications.dataSafety({
      packageName: PACKAGE,
      requestBody: { safetyLabels: csv },
    });
    console.log("DATA_SAFETY OK", JSON.stringify(res.data));
  } catch (e) {
    console.error("DATA_SAFETY FAIL", e.message);
    if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
  }

  // Store details + listing
  const edit = await play.edits.insert({ packageName: PACKAGE, requestBody: {} });
  const editId = edit.data.id;
  console.log("editId", editId);

  try {
    await play.edits.details.update({
      packageName: PACKAGE,
      editId,
      requestBody: {
        defaultLanguage: "de-DE",
        contactEmail: CONTACT_EMAIL,
        contactWebsite: PRIVACY,
      },
    });
    console.log("DETAILS OK contact + website");
  } catch (e) {
    console.error("DETAILS FAIL", e.message, e.response && JSON.stringify(e.response.data));
  }

  const fullDescription =
    "Lumina Sudoku ist ein modernes Sudoku mit klarem Material-Design und drei Schwierigkeitsstufen – jeweils mit passendem Raster:\n\n" +
    "• Leicht – 4×4 (ideal zum Einstieg)\n" +
    "• Mittel – 6×6\n" +
    "• Schwer – 9×9 (klassisches Sudoku)\n\n" +
    "Funktionen:\n" +
    "• Unendlich viele Puzzles pro Stufe\n" +
    "• Tägliche Challenge mit Streak\n" +
    "• Notizen, Tipps, Undo, Konfliktmarkierung\n" +
    "• Timer & Bestzeiten\n" +
    "• Online-Highscores zwischen Geräten (Anzeigename wählbar)\n" +
    "• Statistiken und Teilen des Erfolgs\n\n" +
    "Spiele offline – Highscores optional online über Firebase.\n\n" +
    "Datenschutzerklärung: " +
    PRIVACY +
    "\nKontakt: " +
    CONTACT_EMAIL;

  try {
    await play.edits.listings.update({
      packageName: PACKAGE,
      editId,
      language: "de-DE",
      requestBody: {
        language: "de-DE",
        title: "Lumina Sudoku",
        shortDescription: "Modernes Sudoku: 4×4, 6×6, 9×9 – Bestzeiten & Highscores",
        fullDescription,
      },
    });
    console.log("LISTING DE OK");
  } catch (e) {
    console.error("LISTING FAIL", e.message, e.response && JSON.stringify(e.response.data));
  }

  // Icon + feature graphic
  for (const [type, file] of [
    ["icon", "play_icon_512.png"],
    ["featureGraphic", "feature_graphic_1024x500.png"],
  ]) {
    const p = path.join(__dirname, file);
    if (!fs.existsSync(p)) continue;
    try {
      try {
        await play.edits.images.deleteall({
          packageName: PACKAGE,
          editId,
          language: "de-DE",
          imageType: type,
        });
      } catch (_) {}
      await play.edits.images.upload({
        packageName: PACKAGE,
        editId,
        language: "de-DE",
        imageType: type,
        media: { mimeType: "image/png", body: fs.createReadStream(p) },
      });
      console.log("IMAGE OK", type);
    } catch (e) {
      console.error("IMAGE FAIL", type, e.message, e.response && JSON.stringify(e.response.data));
    }
  }

  try {
    const committed = await play.edits.commit({ packageName: PACKAGE, editId });
    console.log("COMMITTED", JSON.stringify(committed.data));
  } catch (e) {
    console.error("COMMIT FAIL", e.message, e.response && JSON.stringify(e.response.data));
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
