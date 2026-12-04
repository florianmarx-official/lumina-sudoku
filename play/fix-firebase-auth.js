/**
 * Add SHA-1 fingerprints to Firebase Android app and refresh google-services.json.
 * Also probes Google Cloud OAuth web clients for Play Games / Google Sign-In.
 */
const fs = require("fs");
const path = require("path");
const { google } = require("googleapis");

const PROJECT = "lumina-sudoku-80585";
const APP_ID = "1:938352188782:android:5eeed9d5db4c63f663357f";
const KEY = path.join(__dirname, "play-service-account.json");
const GS_OUT = path.join(__dirname, "..", "app", "google-services.json");

// Without colons, uppercase hex
const SHAS = [
  { name: "debug", shaHash: "189E89763928FEDB4AB2EC395006455D94DF3998", certType: "SHA_1" },
  { name: "release", shaHash: "0989836F1123C29FD8A41646A242ABAC10032501", certType: "SHA_1" },
];

async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: [
      "https://www.googleapis.com/auth/cloud-platform",
      "https://www.googleapis.com/auth/firebase",
    ],
  });
  const client = await auth.getClient();
  const appEnc = encodeURIComponent(APP_ID);
  const base = `https://firebase.googleapis.com/v1beta1/projects/${PROJECT}/androidApps/${appEnc}`;

  // List existing SHA
  try {
    const list = await client.request({ url: `${base}/sha` });
    console.log("Existing SHA:", JSON.stringify(list.data, null, 2));
  } catch (e) {
    console.log("SHA list ERR", e.response?.status, JSON.stringify(e.response?.data || e.message).slice(0, 600));
  }

  for (const s of SHAS) {
    try {
      const res = await client.request({
        url: `${base}/sha`,
        method: "POST",
        data: { shaHash: s.shaHash, certType: s.certType },
      });
      console.log("Added", s.name, res.data?.name || "ok");
    } catch (e) {
      const msg = e.response?.data?.error?.message || e.message;
      // 409 already exists is fine
      console.log("Add", s.name, e.response?.status || "", msg.slice(0, 200));
    }
  }

  // Download google-services.json
  try {
    const res = await client.request({ url: `${base}/config` });
    if (res.data?.configFileContents) {
      const json = Buffer.from(res.data.configFileContents, "base64").toString("utf8");
      fs.writeFileSync(GS_OUT, json);
      console.log("Wrote", GS_OUT);
      const parsed = JSON.parse(json);
      const oauth = parsed.client?.[0]?.oauth_client || [];
      console.log("oauth_client count:", oauth.length);
      console.log(
        "oauth_client:",
        JSON.stringify(
          oauth.map((o) => ({ type: o.client_type, id: (o.client_id || "").slice(0, 40) + "…" })),
          null,
          2
        )
      );
    } else {
      console.log("No configFileContents", JSON.stringify(res.data).slice(0, 400));
    }
  } catch (e) {
    console.log("config ERR", e.response?.status, JSON.stringify(e.response?.data || e.message).slice(0, 600));
  }

  // List OAuth clients in GCP
  try {
    const res = await client.request({
      url: `https://oauth2.googleapis.com/v2/tokeninfo`,
    });
    console.log("tokeninfo", res.data);
  } catch (_) {
    /* ignore */
  }

  try {
    // Cloud Resource Manager / IAM not needed — try listing credentials via Google API
    const res = await client.request({
      url: `https://content-iam.googleapis.com/v1/projects/${PROJECT}/serviceAccounts`,
    });
    console.log("SAs ok count", (res.data.accounts || []).length);
  } catch (e) {
    console.log("SA list", e.response?.status || e.message.slice(0, 100));
  }

  // Identity Toolkit: check if Google provider is configured
  try {
    const res = await client.request({
      url: `https://identitytoolkit.googleapis.com/admin/v2/projects/${PROJECT}/config`,
      method: "GET",
    });
    console.log("Identity config signIn", JSON.stringify(res.data.signIn || res.data).slice(0, 1500));
  } catch (e) {
    console.log(
      "Identity config ERR",
      e.response?.status,
      JSON.stringify(e.response?.data || e.message).slice(0, 800)
    );
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
