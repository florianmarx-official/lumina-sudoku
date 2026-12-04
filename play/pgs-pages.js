const puppeteer = require("puppeteer-core");
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const APP =
  "https://play.google.com/console/u/0/developers/7585209785251940649/app/4974069842938446261/games/";

const URLS = [
  APP + "achievements",
  APP + "configuration-properties",
  APP + "configuration-credentials",
  APP + "configuration-summary",
  APP + "publication",
  APP + "leaderboards",
];

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 120000,
  });
  const pages = await browser.pages();
  const page = pages.find((x) => /play.google.com\/console/i.test(x.url()));
  await page.bringToFront();

  for (const url of URLS) {
    const key = url.split("/").pop();
    console.log("\n====", key, "====");
    await page.goto(url, { waitUntil: "domcontentloaded", timeout: 60000 });
    await sleep(3500);
    const info = await page.evaluate(() => {
      const text = (document.body.innerText || "").slice(0, 4500);
      const buttons = [...document.querySelectorAll("button, a, [role=button]")]
        .map((e) => (e.innerText || e.getAttribute("aria-label") || "").trim().replace(/\s+/g, " "))
        .filter((t) => t && t.length < 80)
        .slice(0, 50);
      const selects = [...document.querySelectorAll("mat-select, [role=combobox], select, .mdc-select")].map(
        (e) => ({
          tag: e.tagName,
          aria: e.getAttribute("aria-label"),
          text: (e.innerText || "").trim().slice(0, 80),
        }),
      );
      return { url: location.href, title: document.title, text, buttons, selects };
    });
    console.log(JSON.stringify({ url: info.url, title: info.title, selects: info.selects, buttons: info.buttons }, null, 2));
    console.log("---TEXT---");
    console.log(info.text);
    await page.screenshot({ path: `C:/Users/flori/LuminaSudoku/play/pgs-${key}.png` });
  }

  const cloud = pages.find((x) => /console.cloud.google.com/i.test(x.url()));
  if (cloud) {
    const cinfo = await cloud.evaluate(() => ({
      url: location.href,
      title: document.title,
      text: (document.body.innerText || "").slice(0, 3500),
    }));
    console.log("\n==== CLOUD CLIENTS ====");
    console.log(cinfo.text);
    await cloud.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-cloud-clients.png" });
  }
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
