const puppeteer = require("puppeteer-core");
const fs = require("fs");

const BASE =
  "https://play.google.com/console/u/0/developers/7585209785251940649/app/4974069842938446261/games/edit-achievement?id=";
const ICON = "C:/Users/flori/source/hopster/store/pgs-achs/";

const ACHS = [
  { id: "CgkIv5OmtLkREAIQAg", file: "blattwind.png", name: "Leaf wind" },
  { id: "CgkIv5OmtLkREAIQAQ", file: "federstart.png", name: "Spring start" },
  { id: "CgkIv5OmtLkREAIQAw", file: "jar.png", name: "Firefly jar" },
  { id: "CgkIv5OmtLkREAIQBA", file: "mooskick.png", name: "Moss kick" },
  { id: "CgkIv5OmtLkREAIQBQ", file: "dornenpass.png", name: "Thorn pass" },
  { id: "CgkIv5OmtLkREAIQBg", file: "federkern.png", name: "Spring core" },
  { id: "CgkIv5OmtLkREAIQBw", file: "dauerflug.png", name: "Long flight" },
  { id: "CgkIv5OmtLkREAIQCA", file: "gipfel.png", name: "Summit hamster" },
];

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function formState(page) {
  return page.evaluate(() => {
    const nameEl = document.querySelector('input[aria-label="Name"]');
    const descEl = document.querySelector('textarea[aria-label="Beschreibung"]');
    const save = [...document.querySelectorAll("button")].find((e) =>
      /Als Entwurf speichern/i.test(e.innerText || ""),
    );
    const replace = [...document.querySelectorAll("button, span, a")].some(
      (e) => /^\s*Ersetzen\s*$/i.test((e.innerText || "").trim()),
    );
    return {
      name: nameEl && nameEl.value,
      desc: descEl && descEl.value,
      replace,
      saveDisabled: save ? Boolean(save.disabled) : true,
      savePresent: Boolean(save),
    };
  });
}

async function clickSave(page) {
  return page.evaluate(() => {
    const b = [...document.querySelectorAll("button")].find((e) =>
      /Als Entwurf speichern/i.test(e.innerText || ""),
    );
    if (!b) return "missing";
    if (b.disabled) return "disabled";
    b.click();
    return "clicked";
  });
}

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 180000,
  });
  const pages = await browser.pages();
  const page = pages.find((x) => /play.google.com\/console/i.test(x.url()));
  if (!page) throw new Error("no play console tab");
  await page.bringToFront();
  page.setDefaultTimeout(60000);

  const log = [];
  for (const a of ACHS) {
    const row = { id: a.id, name: a.name };
    console.log("\n>>", a.name);
    const already = page.url().includes(a.id);
    if (!already) {
      await page.goto(BASE + a.id, { waitUntil: "domcontentloaded", timeout: 60000 });
    }
    await page.waitForSelector('input[aria-label="Name"]', { timeout: 45000 });
    await sleep(600);

    let st = await formState(page);
    row.start = st;

    if (!st.replace) {
      await page.waitForSelector("input[type=file]", { timeout: 15000 });
      const file = await page.$("input[type=file]");
      await file.uploadFile(ICON + a.file);
      row.uploaded = true;
      for (let i = 0; i < 50; i++) {
        await sleep(400);
        st = await formState(page);
        if (st.replace && !st.saveDisabled) break;
      }
    }
    row.afterUpload = st;

    if (!st.saveDisabled) {
      row.click = await clickSave(page);
      await sleep(3500);
      row.afterSave = await formState(page);
    } else {
      row.click = "skipped-disabled";
    }
    log.push(row);
    console.log(JSON.stringify(row));
  }

  fs.writeFileSync("C:/Users/flori/LuminaSudoku/play/pgs-fill-result.json", JSON.stringify(log, null, 2));
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-last-ach.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
