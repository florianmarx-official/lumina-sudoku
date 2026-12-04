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

  const fileInfo = await page.evaluate(() => {
    const el = document.querySelector("input[type=file]");
    return {
      files: el && el.files && el.files.length,
      name: el && el.files && el.files[0] && el.files[0].name,
      size: el && el.files && el.files[0] && el.files[0].size,
      accept: el && el.accept,
      hidden: el && (el.hidden || getComputedStyle(el).display),
      opacity: el && getComputedStyle(el).opacity,
      w: el && el.getBoundingClientRect().width,
      h: el && el.getBoundingClientRect().height,
    };
  });
  console.log("fileInfo", fileInfo);

  const buttons = await page.evaluate(() =>
    [...document.querySelectorAll("button, a, span")].map((e, i) => ({
      i,
      tag: e.tagName,
      text: (e.innerText || "").trim().slice(0, 40),
      aria: e.getAttribute("aria-label"),
    })).filter((x) => /hochladen|ersetzen|upload|symbol/i.test(x.text + (x.aria || ""))),
  );
  console.log("btns", JSON.stringify(buttons, null, 2));

  // Try dispatching change on existing input
  await page.evaluate(() => {
    const el = document.querySelector("input[type=file]");
    if (!el) return;
    el.dispatchEvent(new Event("input", { bubbles: true }));
    el.dispatchEvent(new Event("change", { bubbles: true }));
  });
  await sleep(1500);

  const save1 = await page.evaluate(() => {
    const save = [...document.querySelectorAll("button")].find((e) =>
      /Als Entwurf speichern/i.test(e.innerText || ""),
    );
    return save && { disabled: save.disabled, aria: save.getAttribute("aria-disabled") };
  });
  console.log("after dispatch", save1);

  // File chooser via Hochladen click
  try {
    const [chooser] = await Promise.all([
      page.waitForFileChooser({ timeout: 8000 }),
      page.evaluate(() => {
        const b = [...document.querySelectorAll("button, span, a")].find((e) =>
          /^\s*Hochladen\s*$/i.test((e.innerText || "").trim()) ||
          /^\s*Ersetzen\s*$/i.test((e.innerText || "").trim()),
        );
        if (b) b.click();
      }),
    ]);
    console.log("chooser opened");
    await chooser.accept(["C:/Users/flori/source/hopster/store/pgs-achs/blattwind.png"]);
    console.log("chooser accepted");
  } catch (e) {
    console.log("chooser err", e.message);
  }

  for (let i = 0; i < 20; i++) {
    await sleep(500);
    const st = await page.evaluate(() => {
      const save = [...document.querySelectorAll("button")].find((e) =>
        /Als Entwurf speichern/i.test(e.innerText || ""),
      );
      const img = [...document.querySelectorAll("img")].map((im) => ({
        w: im.naturalWidth,
        alt: im.alt,
        src: (im.src || "").slice(0, 70),
      }));
      const drop = (document.body.innerText || "").includes("PNG- oder JPG-Datei");
      return {
        disabled: save && (save.disabled || save.getAttribute("aria-disabled")),
        imgs: img.filter((x) => x.w === 512 || /icon|symbol|achievement/i.test(x.alt + x.src)),
        drop,
      };
    });
    console.log(i, JSON.stringify(st));
    if (st.disabled === false || st.disabled === "false") break;
  }
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-chooser.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
