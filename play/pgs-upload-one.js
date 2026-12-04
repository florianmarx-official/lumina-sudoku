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
  if (!page) throw new Error("no console tab");
  await page.bringToFront();
  page.setDefaultTimeout(45000);

  const responses = [];
  page.on("response", async (res) => {
    const url = res.url();
    if (/upload|image|achievement|games/i.test(url) && res.request().method() !== "OPTIONS") {
      responses.push({ status: res.status(), method: res.request().method(), url: url.slice(0, 180) });
    }
  });

  await page.waitForSelector("input[type=file]", { timeout: 20000 });
  const file = await page.$("input[type=file]");
  console.log("file found", Boolean(file));
  await file.uploadFile("C:/Users/flori/source/hopster/store/pgs-achs/blattwind.png");
  console.log("uploadFile called");

  for (let i = 0; i < 40; i++) {
    await sleep(500);
    const state = await page.evaluate(() => {
      const replace = [...document.querySelectorAll("button, span, a")].some((e) =>
        /Ersetzen/i.test((e.innerText || "").trim()),
      );
      const save = [...document.querySelectorAll("button")].find((e) =>
        /Als Entwurf speichern/i.test(e.innerText || ""),
      );
      const err = [...document.querySelectorAll("[role=alert], .error, .console-error")].map((e) =>
        (e.innerText || "").trim(),
      ).filter(Boolean).slice(0, 5);
      return {
        replace,
        saveDisabled: save ? save.disabled || save.getAttribute("aria-disabled") : "missing",
        saveText: save && save.innerText,
        err,
      };
    });
    console.log(i, JSON.stringify(state));
    if (state.replace || state.saveDisabled === false || state.saveDisabled === "false") {
      break;
    }
  }

  console.log("NET", JSON.stringify(responses.slice(-20), null, 2));
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-after-upload.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
