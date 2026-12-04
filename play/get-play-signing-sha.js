const { google } = require("googleapis");
const path = require("path");
const fs = require("fs");
const { execFileSync } = require("child_process");

const PACKAGE = "com.luminasudoku.app";
const VC = 9;

async function main() {
  const auth = new google.auth.GoogleAuth({
    keyFile: path.join(__dirname, "play-service-account.json"),
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const client = await auth.getClient();

  const list = await client.request({
    url: `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${PACKAGE}/generatedApks/${VC}`,
  });
  const gen = list.data.generatedApks[0];
  console.log("certificateSha256Hash:", gen.certificateSha256Hash);

  const split =
    (gen.generatedSplitApks || []).find((s) => s.moduleName === "base" && !s.splitId) ||
    (gen.generatedSplitApks || [])[0];
  if (!split) throw new Error("No split apk");

  const dl = await client.request({
    url:
      `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${PACKAGE}` +
      `/generatedApks/${VC}/downloads/${encodeURIComponent(split.downloadId)}:download?alt=media`,
    responseType: "arraybuffer",
  });

  const out = path.join(__dirname, "play-signed-base.apk");
  fs.writeFileSync(out, Buffer.from(dl.data));
  console.log("wrote", out, fs.statSync(out).size);

  const sdk = path.join(process.env.LOCALAPPDATA, "Android", "Sdk", "build-tools");
  const versions = fs.readdirSync(sdk).sort().reverse();
  const apksigner = path.join(sdk, versions[0], "apksigner.bat");
  console.log("using", apksigner);

  const outp = execFileSync(apksigner, ["verify", "--print-certs", out], {
    encoding: "utf8",
    shell: true,
  });
  console.log(outp);

  // Parse SHA-1
  const m = outp.match(/SHA-1 digest:\s*([0-9a-f:]+)/i) || outp.match(/SHA1:\s*([0-9a-f:]+)/i);
  if (m) {
    console.log("\n=== PLAY APP SIGNING SHA-1 (add to Firebase) ===");
    console.log(m[1].toUpperCase());
  }
}

main().catch((e) => {
  console.error("FAIL", e.message);
  if (e.response?.data) console.error(JSON.stringify(e.response.data).slice(0, 800));
  process.exit(1);
});
