const puppeteer = require("puppeteer-core");
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 60000,
  });
  const pages = await browser.pages();
  const cloud = pages.find((x) => /console.cloud.google.com/i.test(x.url()));
  console.log("url", cloud.url());
  await cloud.bringToFront();
  await sleep(2000);
  const info = await cloud.evaluate(() => ({
    url: location.href,
    title: document.title,
    text: (document.body.innerText || "").slice(0, 2000),
    combos: [...document.querySelectorAll('[role=combobox], mat-select, select, cfc-select, .mdc-select')].length,
    inputs: document.querySelectorAll("input").length,
  }));
  console.log(JSON.stringify(info, null, 2));
  await cloud.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-cloud-now.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
