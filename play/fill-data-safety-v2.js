const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PACKAGE = "com.luminasudoku.app";
const KEY = path.join(__dirname, "play-service-account.json");
const PRIVACY = "https://lumina-sudoku-80585.web.app/";
const TEMPLATE = path.join(__dirname, "data_safety_template_v2.csv");
const OUT = path.join(__dirname, "data_safety_filled.csv");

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

function fill() {
  const rows = parseCSV(fs.readFileSync(TEMPLATE, "utf8"));
  // ensure 5 columns
  for (const r of rows) while (r.length < 5) r.push("");

  const index = new Map();
  for (let i = 1; i < rows.length; i++) {
    index.set(`${rows[i][0] || ""}\t${rows[i][1] || ""}`, i);
    rows[i][2] = ""; // clear
  }

  function set(q, r, val) {
    const k = `${q}\t${r || ""}`;
    if (!index.has(k)) {
      // append new row if missing
      rows.push([q, r || "", val, "", ""]);
      index.set(k, rows.length - 1);
      return;
    }
    rows[index.get(k)][2] = val;
  }

  // Collects data
  set("PSL_DATA_COLLECTION_COLLECTS_PERSONAL_DATA", "", "TRUE");
  set("PSL_DATA_COLLECTION_ENCRYPTED_IN_TRANSIT", "", "TRUE");

  // No user accounts (anonymous highscore id only)
  set("PSL_SUPPORTED_ACCOUNT_CREATION_METHODS", "PSL_ACM_NONE", "TRUE");
  set("PSL_SUPPORTED_ACCOUNT_CREATION_METHODS", "PSL_ACM_USER_ID_PASSWORD", "");
  set("PSL_SUPPORTED_ACCOUNT_CREATION_METHODS", "PSL_ACM_USER_ID_OTHER_AUTH", "");
  set("PSL_SUPPORTED_ACCOUNT_CREATION_METHODS", "PSL_ACM_USER_ID_PASSWORD_OTHER_AUTH", "");
  set("PSL_SUPPORTED_ACCOUNT_CREATION_METHODS", "PSL_ACM_OAUTH", "");
  set("PSL_SUPPORTED_ACCOUNT_CREATION_METHODS", "PSL_ACM_OTHER", "");
  set("PSL_ACM_SPECIFY", "", "");
  set("PSL_ACCOUNT_DELETION_URL", "", "");

  // Deletion
  set("PSL_SUPPORT_DATA_DELETION_BY_USER", "DATA_DELETION_YES", "TRUE");
  set("PSL_SUPPORT_DATA_DELETION_BY_USER", "DATA_DELETION_NO", "");
  set("PSL_SUPPORT_DATA_DELETION_BY_USER", "DATA_DELETION_NO_AUTO_DELETED", "");
  set("PSL_DATA_DELETION_URL", "", PRIVACY);
  // old field still in some templates
  set("PSL_DATA_COLLECTION_USER_REQUEST_DELETE", "", "TRUE");

  // Optional badges
  set("PSL_DATA_COLLECTION_COMPLIES_FAMILY_POLICY", "", "FALSE");
  set("PSL_INDEPENDENTLY_VALIDATED", "", "FALSE");
  set("PSL_UPI_BADGE_OPT_IN", "", "FALSE");

  // Data types
  set("PSL_DATA_TYPES_PERSONAL", "PSL_NAME", "TRUE");
  set("PSL_DATA_TYPES_APP_ACTIVITY", "PSL_USER_INTERACTION", "TRUE");
  set("PSL_DATA_TYPES_APP_ACTIVITY", "PSL_OTHER_APP_ACTIVITY", "TRUE");
  set("PSL_DATA_TYPES_IDENTIFIERS", "PSL_DEVICE_ID", "TRUE");

  function fillType(type, optional, purposes) {
    set(`PSL_DATA_USAGE_RESPONSES:${type}:PSL_DATA_USAGE_COLLECTION_AND_SHARING`, "PSL_DATA_USAGE_ONLY_COLLECTED", "TRUE");
    set(`PSL_DATA_USAGE_RESPONSES:${type}:PSL_DATA_USAGE_COLLECTION_AND_SHARING`, "PSL_DATA_USAGE_ONLY_SHARED", "");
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
    const all = [
      "PSL_APP_FUNCTIONALITY",
      "PSL_ANALYTICS",
      "PSL_DEVELOPER_COMMUNICATIONS",
      "PSL_FRAUD_PREVENTION_SECURITY",
      "PSL_ADVERTISING",
      "PSL_PERSONALIZATION",
      "PSL_ACCOUNT_MANAGEMENT",
    ];
    for (const p of all) {
      set(
        `PSL_DATA_USAGE_RESPONSES:${type}:DATA_USAGE_COLLECTION_PURPOSE`,
        p,
        purposes.includes(p) ? "TRUE" : ""
      );
      set(`PSL_DATA_USAGE_RESPONSES:${type}:DATA_USAGE_SHARING_PURPOSE`, p, "");
    }
  }

  fillType("PSL_NAME", true, ["PSL_APP_FUNCTIONALITY"]);
  fillType("PSL_USER_INTERACTION", false, ["PSL_APP_FUNCTIONALITY"]);
  fillType("PSL_OTHER_APP_ACTIVITY", false, ["PSL_APP_FUNCTIONALITY"]);
  fillType("PSL_DEVICE_ID", false, ["PSL_APP_FUNCTIONALITY"]);

  const csv = toCSV(rows);
  fs.writeFileSync(OUT, csv, "utf8");
  return csv;
}

(async () => {
  const csv = fill();
  console.log("CSV ready", OUT, csv.length);

  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const play = google.androidpublisher({ version: "v3", auth });

  try {
    const res = await play.applications.dataSafety({
      packageName: PACKAGE,
      requestBody: { safetyLabels: csv },
    });
    console.log("DATA_SAFETY OK", JSON.stringify(res.data));
  } catch (e) {
    console.error("DATA_SAFETY FAIL", e.message);
    if (e.response) console.error(JSON.stringify(e.response.data, null, 2));
    process.exit(1);
  }
})();
