const puppeteer = require("puppeteer-core");
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const APP =
  "https://play.google.com/console/u/0/developers/7585209785251940649/app/4974069842938446261/games/";

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 180000,
  });
  const pages = await browser.pages();
  const page = pages.find((x) => /play.google.com\/console/i.test(x.url()));
  await page.bringToFront();

  for (const path of ["configuration-summary", "publication"]) {
    await page.goto(APP + path, { waitUntil: "domcontentloaded", timeout: 60000 });
    await sleep(3500);
    const text = await page.evaluate(() => (document.body.innerText || "").slice(0, 3500));
    console.log("\n====", path, "====\n", text);
    await page.screenshot({ path: `C:/Users/flori/LuminaSudoku/play/pgs-${path}-2.png` });
  }

  const publishBtn = await page.evaluate(() => {
    const b = [...document.querySelectorAll("button")].find((e) =>
      /^\s*Veröffentlichen\s*$/i.test((e.innerText || "").trim()),
    );
    if (!b) return { missing: true };
    return {
      disabled: Boolean(b.disabled),
      aria: b.getAttribute("aria-disabled"),
      text: b.innerText.trim(),
    };
  });
  console.log("PUBLISH_BTN", publishBtn);

  if (publishBtn && !publishBtn.missing && !publishBtn.disabled && publishBtn.aria !== "true") {
    await page.evaluate(() => {
      const b = [...document.querySelectorAll("button")].find((e) =>
        /^\s*Veröffentlichen\s*$/i.test((e.innerText || "").trim()),
      );
      if (b) b.click();
    });
    await sleep(2500);
    const dialog = await page.evaluate(() => ({
      text: (document.body.innerText || "").slice(0, 2500),
      buttons: [...document.querySelectorAll("button")].map((e) => (e.innerText || "").trim()).filter(Boolean).slice(0, 30),
    }));
    console.log("DIALOG", JSON.stringify(dialog, null, 2));
    await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-publish-dialog.png" });

    const confirm = await page.evaluate(() => {
      const labels = [
        /^\s*Veröffentlichen\s*$/i,
        /Jetzt veröffentlichen/i,
        /Bestätigen/i,
        /OK/i,
        /Weiter/i,
      ];
      const buttons = [...document.querySelectorAll("button")];
      for (const re of labels) {
        const b = buttons.find((e) => re.test((e.innerText || "").trim()) && !e.disabled);
        if (b) {
          b.click();
          return b.innerText.trim();
        }
      }
      return "no-confirm";
    });
    console.log("confirm", confirm);
    await sleep(4000);
    const after = await page.evaluate(() => ({
      url: location.href,
      text: (document.body.innerText || "").slice(0, 2500),
    }));
    console.log("AFTER", JSON.stringify(after, null, 2));
    await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-published.png" });
  }

  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
