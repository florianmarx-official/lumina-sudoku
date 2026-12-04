const puppeteer = require("puppeteer-core");

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 30000,
  });
  const pages = await browser.pages();
  for (const p of pages) {
    console.log("TAB", p.url(), "title?", await p.title().catch(() => "?"));
  }
  const page = pages.find((x) => /play.google.com\/console/i.test(x.url()));
  if (!page) {
    await browser.disconnect();
    return;
  }
  await page.bringToFront();
  const frames = page.frames().map((f) => ({ url: f.url(), name: f.name() }));
  console.log("FRAMES", JSON.stringify(frames, null, 2));
  const info = await page.evaluate(() => {
    const q = (sel) => document.querySelectorAll(sel).length;
    const nameEl = document.querySelector('input[aria-label="Name"]');
    const descEl = document.querySelector('textarea[aria-label="Beschreibung"]');
    const files = [...document.querySelectorAll("input[type=file]")].map((el) => ({
      accept: el.accept,
      hidden: el.hidden || el.style.display,
      className: el.className,
    }));
    const uploadBtn = [...document.querySelectorAll("button, span, div")].find((e) =>
      /^\s*Hochladen\s*$/i.test((e.innerText || "").trim()),
    );
    return {
      url: location.href,
      title: document.title,
      name: nameEl && nameEl.value,
      desc: descEl && descEl.value,
      files,
      inputs: q("input"),
      textareas: q("textarea"),
      buttons: q("button"),
      uploadBtn: Boolean(uploadBtn),
      bodyLen: (document.body && document.body.innerText || "").length,
      snippet: (document.body && document.body.innerText || "").slice(0, 1500),
    };
  });
  console.log(JSON.stringify(info, null, 2));
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-now.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
