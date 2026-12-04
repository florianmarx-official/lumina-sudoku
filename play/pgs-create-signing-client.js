const puppeteer = require("puppeteer-core");
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 120000,
  });
  const pages = await browser.pages();
  const cloud = pages.find((x) => /console.cloud.google.com/i.test(x.url()));
  await cloud.bringToFront();

  const combos = await cloud.evaluate(() =>
    [...document.querySelectorAll('[role=combobox], mat-select')].map((el, i) => ({
      i,
      tag: el.tagName,
      aria: el.getAttribute("aria-label"),
      text: (el.innerText || "").trim().slice(0, 80),
      rect: el.getBoundingClientRect().toJSON(),
    })),
  );
  console.log("combos", JSON.stringify(combos, null, 2));

  const target = combos.find((c) => /Anwendungstyp/i.test(c.aria || c.text)) || combos[1] || combos[0];
  console.log("target", target);
  await cloud.mouse.click(target.rect.x + 80, target.rect.y + target.rect.height / 2);
  await sleep(1000);

  const options = await cloud.evaluate(() =>
    [...document.querySelectorAll('[role=option]')].map((e) => ({
      text: (e.innerText || "").trim(),
      rect: e.getBoundingClientRect().toJSON(),
    })),
  );
  console.log("options", JSON.stringify(options, null, 2));
  await cloud.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-client-type.png" });

  const android = options.find((o) => /^\s*Android\s*$/i.test(o.text));
  if (android) {
    await cloud.mouse.click(android.rect.x + 40, android.rect.y + android.rect.height / 2);
    console.log("clicked Android");
  } else {
    await cloud.keyboard.type("Android", { delay: 40 });
    await sleep(300);
    await cloud.keyboard.press("Enter");
    console.log("typed Android");
  }
  await sleep(1500);
  await cloud.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-client-android.png" });

  const after = await cloud.evaluate(() => ({
    text: (document.body.innerText || "").slice(0, 2200),
    inputs: [...document.querySelectorAll("input, textarea")].map((el) => ({
      aria: el.getAttribute("aria-label"),
      type: el.type,
      placeholder: el.placeholder,
      value: el.value,
      rect: el.getBoundingClientRect().toJSON(),
    })),
  }));
  console.log(JSON.stringify(after, null, 2));
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
