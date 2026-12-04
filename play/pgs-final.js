const puppeteer = require("puppeteer-core");
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 120000,
  });
  const pages = await browser.pages();
  const page = pages.find((x) => /play.google.com\/console/i.test(x.url()));
  await page.bringToFront();
  await page.goto(
    "https://play.google.com/console/u/0/developers/7585209785251940649/app/4974069842938446261/games/configuration-summary",
    { waitUntil: "domcontentloaded", timeout: 60000 },
  );
  await sleep(3500);
  const text = await page.evaluate(() => (document.body.innerText || "").slice(0, 2800));
  console.log(text);
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-summary-done.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
