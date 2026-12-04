const puppeteer = require("puppeteer-core");
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 180000,
  });
  const pages = await browser.pages();
  const play = pages.find((x) => /play.google.com\/console/i.test(x.url()));
  let cloud = pages.find((x) => /console.cloud.google.com/i.test(x.url()));
  await play.bringToFront();

  const creds = await play.evaluate(() => {
    const tables = [...document.querySelectorAll("table")].map((t) =>
      (t.innerText || "").trim().slice(0, 800),
    );
    const androidBlock = (document.body.innerText || "");
    const idx = androidBlock.indexOf("Android");
    return {
      tables,
      slice: androidBlock.slice(idx, idx + 900),
    };
  });
  console.log("CREDS_TABLE", JSON.stringify(creds, null, 2));

  if (!cloud) {
    console.log("no cloud tab");
    await browser.disconnect();
    return;
  }

  await cloud.bringToFront();
  await cloud.goto("https://console.cloud.google.com/auth/clients/create?project=hopster-506723", {
    waitUntil: "domcontentloaded",
    timeout: 60000,
  });
  await sleep(4000);
  const text = await cloud.evaluate(() => (document.body.innerText || "").slice(0, 2500));
  console.log("CREATE_PAGE", text);
  await cloud.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-client-create.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
