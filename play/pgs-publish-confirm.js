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

  page.on("response", async (res) => {
    const u = res.url();
    if (/playconsolegames-pa/i.test(u) && /publish|publication/i.test(u)) {
      let body = "";
      try {
        body = (await res.text()).slice(0, 1500);
      } catch (_) {}
      console.log("RESP", res.status(), res.request().method(), u.split("?")[0], body);
    }
  });

  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-publish-dialog.png" });

  const click = await page.evaluate(() => {
    const b = [...document.querySelectorAll("button")].find((e) =>
      /Spielprojekt veröffentlichen/i.test(e.innerText || ""),
    );
    if (!b) {
      return {
        missing: true,
        buttons: [...document.querySelectorAll("button")].map((e) => (e.innerText || "").trim()).filter(Boolean).slice(0, 20),
      };
    }
    b.click();
    return { clicked: b.innerText.trim(), disabled: b.disabled };
  });
  console.log("click", JSON.stringify(click));
  await sleep(5000);

  const after = await page.evaluate(() => ({
    url: location.href,
    title: document.title,
    text: (document.body.innerText || "").slice(0, 2800),
  }));
  console.log("AFTER", JSON.stringify(after, null, 2));
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-published.png" });

  await page.goto(
    "https://play.google.com/console/u/0/developers/7585209785251940649/app/4974069842938446261/games/configuration-summary",
    { waitUntil: "domcontentloaded", timeout: 60000 },
  );
  await sleep(3500);
  const summary = await page.evaluate(() => (document.body.innerText || "").slice(0, 2200));
  console.log("SUMMARY", summary);
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-summary-final.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
