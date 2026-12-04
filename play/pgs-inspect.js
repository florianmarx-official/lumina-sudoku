const path = require("path");
module.paths.unshift(path.join(__dirname, "node_modules"));
const { google } = require("googleapis");
const puppeteer = require("puppeteer-core");

const APP_ID = "599526050239";
const KEY = path.join(__dirname, "play-service-account.json");

(async () => {
  const auth = new google.auth.GoogleAuth({
    keyFile: KEY,
    scopes: [
      "https://www.googleapis.com/auth/games",
      "https://www.googleapis.com/auth/androidpublisher",
    ],
  });
  const client = await auth.getClient();
  const base = "https://www.googleapis.com/games/v1configuration";
  try {
    const lbs = await client.request({ url: `${base}/applications/${APP_ID}/leaderboards` });
    console.log("LEADERBOARDS", JSON.stringify(lbs.data, null, 2).slice(0, 2500));
  } catch (e) {
    console.log("LB_ERR", e.response?.data || e.message);
  }
  try {
    const achs = await client.request({ url: `${base}/applications/${APP_ID}/achievements` });
    console.log("ACHS", JSON.stringify(achs.data, null, 2).slice(0, 12000));
  } catch (e) {
    console.log("ACH_ERR", e.response?.data || e.message);
  }

  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 120000,
  });
  const pages = await browser.pages();
  const page = pages.find((x) => /play.google.com\/console/i.test(x.url()));
  console.log("PAGE_URL", page?.url());
  if (!page) {
    await browser.disconnect();
    return;
  }
  await page.bringToFront();
  const info = await page.evaluate(() => {
    const text = document.body.innerText.slice(0, 4000);
    const inputs = [...document.querySelectorAll("input, textarea, select")].map((el) => ({
      tag: el.tagName,
      type: el.type,
      name: el.name,
      aria: el.getAttribute("aria-label"),
      placeholder: el.placeholder,
      value: (el.value || "").slice(0, 80),
      id: el.id,
    }));
    const buttons = [...document.querySelectorAll("button, a[role=button], [role=button]")]
      .map((el) => (el.innerText || el.getAttribute("aria-label") || "").trim())
      .filter(Boolean)
      .slice(0, 40);
    const files = document.querySelectorAll("input[type=file]").length;
    const imgs = [...document.querySelectorAll("img")].slice(0, 8).map((i) => ({
      alt: i.alt,
      src: (i.src || "").slice(0, 80),
      w: i.naturalWidth,
      h: i.naturalHeight,
    }));
    return { text, inputs, buttons, files, imgs };
  });
  console.log("FORM", JSON.stringify(info, null, 2));
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
