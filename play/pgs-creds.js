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
    if (/listClients|credentials/i.test(u) && !/gstatic/i.test(u)) {
      let body = "";
      try {
        body = await res.text();
      } catch (e) {
        body = String(e.message);
      }
      console.log("RESP", res.status(), res.request().method(), u.slice(0, 220));
      console.log("BODY", body.slice(0, 4000));
    }
  });

  const refresh = await page.evaluate(() => {
    const b = [...document.querySelectorAll("button, a")].find((e) =>
      /OAuth-Clients aktualisieren/i.test(e.innerText || ""),
    );
    if (b) b.click();
    return Boolean(b);
  });
  console.log("refresh", refresh);
  await sleep(4000);

  const box = await page.evaluate(() => {
    const el = document.querySelector('[role=listbox][aria-label="OAuth-Client"]');
    if (!el) return null;
    const r = el.getBoundingClientRect();
    return { x: r.x, y: r.y, w: r.width, h: r.height, expanded: el.getAttribute("aria-expanded") };
  });
  console.log("box", box);
  if (box) {
    await page.mouse.click(box.x + box.w / 2, box.y + box.h / 2);
    await sleep(1500);
  }

  const after = await page.evaluate(() => {
    const el = document.querySelector('[role=listbox][aria-label="OAuth-Client"]');
    const opts = [...document.querySelectorAll('[role=option]')].map((e) => (e.innerText || "").trim());
    const expanded = el && el.getAttribute("aria-expanded");
    const overlays = [...document.querySelectorAll(".cdk-overlay-pane, [class*='overlay-pane'], [class*='menu']")]
      .map((e) => (e.innerText || "").trim().slice(0, 400))
      .filter(Boolean);
    return { expanded, opts, overlays, text: el && (el.innerText || "").trim() };
  });
  console.log("AFTER", JSON.stringify(after, null, 2));
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-creds-dropdown.png" });
  await sleep(2000);
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
