const fs = require("fs");
const path = require("path");
module.paths.unshift(path.join(__dirname, "node_modules"));
const { google } = require("googleapis");

const APP_ID = "599526050239";
const KEY = path.join(__dirname, "play-service-account.json");
const ICON = "C:/Users/flori/source/hopster/store/pgs-achs/";

const ACHS = [
  { id: "CgkIv5OmtLkREAIQAQ", file: "federstart.png", name: "Spring start", desc: "Complete the first hop.", points: 5, sort: 1 },
  { id: "CgkIv5OmtLkREAIQAg", file: "blattwind.png", name: "Leaf wind", desc: "Ride a leaf-wind gust.", points: 10, sort: 2 },
  { id: "CgkIv5OmtLkREAIQAw", file: "jar.png", name: "Firefly jar", desc: "Use a firefly jar.", points: 10, sort: 3 },
  { id: "CgkIv5OmtLkREAIQBA", file: "mooskick.png", name: "Moss kick", desc: "Kick off a moss wall.", points: 15, sort: 4 },
  { id: "CgkIv5OmtLkREAIQBQ", file: "dornenpass.png", name: "Thorn pass", desc: "Pass a thorn vine without crashing.", points: 15, sort: 5 },
  { id: "CgkIv5OmtLkREAIQBg", file: "federkern.png", name: "Spring core", desc: "Reach 150 m in one flight.", points: 20, sort: 6 },
  { id: "CgkIv5OmtLkREAIQBw", file: "dauerflug.png", name: "Long flight", desc: "Reach 400 m in one flight.", points: 25, sort: 7 },
  { id: "CgkIv5OmtLkREAIQCA", file: "gipfel.png", name: "Summit hamster", desc: "Reach 800 m in one flight.", points: 50, sort: 8 },
];

function loc(value) {
  return {
    kind: "gamesConfiguration#localizedStringBundle",
    translations: [
      { kind: "gamesConfiguration#localizedString", locale: "en-US", value },
    ],
  };
}

(async () => {
  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: [
      "https://www.googleapis.com/auth/games",
      "https://www.googleapis.com/auth/androidpublisher",
    ],
  });
  const client = await auth.getClient();
  const results = [];

  for (const a of ACHS) {
    const row = { id: a.id, name: a.name };
    try {
      const got = await client.request({
        url: `https://www.googleapis.com/games/v1configuration/achievements/${a.id}`,
        method: "GET",
      });
      const body = got.data;
      body.draft = body.draft || {};
      body.draft.kind = "gamesConfiguration#achievementConfigurationDetail";
      body.draft.name = loc(a.name);
      body.draft.description = loc(a.desc);
      body.draft.pointValue = a.points;
      body.draft.sortRank = a.sort;
      const put = await client.request({
        url: `https://www.googleapis.com/games/v1configuration/achievements/${a.id}`,
        method: "PUT",
        data: body,
      });
      const afterName = put.data.draft?.name?.translations?.[0]?.value;
      const afterDesc = put.data.draft?.description?.translations?.[0]?.value;
      row.put = { name: afterName, desc: afterDesc, points: put.data.draft?.pointValue };
    } catch (e) {
      row.putErr = e.response?.data || e.message;
    }
    try {
      const png = fs.readFileSync(ICON + a.file);
      const up = await client.request({
        url:
          "https://www.googleapis.com/upload/games/v1configuration/images/" +
          encodeURIComponent(a.id) +
          "/imageType/ACHIEVEMENT_ICON?uploadType=media",
        method: "POST",
        headers: { "Content-Type": "image/png" },
        body: png,
      });
      row.icon = up.data;
    } catch (e) {
      row.iconErr = e.response?.status || e.code || "";
      row.iconMsg = e.response?.data || e.message;
    }
    results.push(row);
    console.log(JSON.stringify(row));
  }
  fs.writeFileSync(path.join(__dirname, "pgs-achs-result.json"), JSON.stringify(results, null, 2));
})().catch((e) => {
  console.error(e.response?.data || e);
  process.exit(1);
});
