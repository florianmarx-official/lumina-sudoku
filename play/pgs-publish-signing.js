const puppeteer = require("puppeteer-core");
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const CREDS =
  "https://play.google.com/console/u/0/developers/7585209785251940649/app/4974069842938446261/games/edit-credential?id=CgkIv5OmtLkREAIQCg";
const PUB =
  "https://play.google.com/console/u/0/developers/7585209785251940649/app/4974069842938446261/games/publication";

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 180000,
  });
  const pages = await browser.pages();
  const page = pages.find((x) => /play.google.com\/console/i.test(x.url()));
  await page.bringToFront();

  await page.goto(CREDS, { waitUntil: "domcontentloaded", timeout: 60000 });
  await sleep(3000);

  const boxes = await page.evaluate(() =>
    [...document.querySelectorAll("input[type=checkbox], [role=checkbox]")].map((el) => ({
      type: el.type,
      role: el.getAttribute("role"),
      aria: el.getAttribute("aria-label"),
      checked: el.checked || el.getAttribute("aria-checked"),
      text: (el.innerText || el.parentElement?.innerText || "").trim().slice(0, 120),
      rect: el.getBoundingClientRect().toJSON(),
    })),
  );
  console.log("boxes", JSON.stringify(boxes, null, 2));

  const clicked = await page.evaluate(() => {
    const label = [...document.querySelectorAll("label, span, div")].find((e) =>
      /Für Neuinstallationen verwenden/i.test((e.innerText || "").trim()) &&
      (e.innerText || "").trim().length < 80,
    );
    const cb = document.querySelector("input[type=checkbox]");
    if (cb && !cb.checked) {
      cb.click();
      return { via: "checkbox", now: cb.checked };
    }
    if (label) {
      label.click();
      return { via: "label" };
    }
    return { via: "none" };
  });
  console.log("toggle", clicked);
  await sleep(500);

  const save = await page.evaluate(() => {
    const b = [...document.querySelectorAll("button")].find((e) => /Änderungen speichern/i.test(e.innerText || ""));
    if (!b) return "missing";
    if (b.disabled) return "disabled";
    b.click();
    return "clicked";
  });
  console.log("save", save);
  await sleep(3500);
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-signing-default.png" });

  await page.goto(PUB, { waitUntil: "domcontentloaded", timeout: 60000 });
  await sleep(3000);

  const pubBtn = await page.evaluate(() => {
    const b = [...document.querySelectorAll("button")].find((e) =>
      /^\s*Veröffentlichen\s*$/i.test((e.innerText || "").trim()),
    );
    return b ? { disabled: b.disabled, text: b.innerText.trim() } : { missing: true };
  });
  console.log("pubBtn", pubBtn);
  if (pubBtn && !pubBtn.disabled && !pubBtn.missing) {
    await page.evaluate(() => {
      const b = [...document.querySelectorAll("button")].find((e) =>
        /^\s*Veröffentlichen\s*$/i.test((e.innerText || "").trim()),
      );
      if (b) b.click();
    });
    await sleep(1500);
    const confirm = await page.evaluate(() => {
      const b = [...document.querySelectorAll("button")].find((e) =>
        /Spielprojekt veröffentlichen/i.test(e.innerText || ""),
      );
      if (!b) return "no-dialog";
      b.click();
      return "clicked";
    });
    console.log("confirm", confirm);
    await sleep(4000);
  }
  const after = await page.evaluate(() => (document.body.innerText || "").slice(0, 1800));
  console.log("AFTER", after);
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-published-2.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
