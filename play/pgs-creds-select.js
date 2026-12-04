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

  const net = [];
  page.on("response", async (res) => {
    const u = res.url();
    if (/playconsolegames-pa/i.test(u)) {
      let body = "";
      try {
        body = (await res.text()).slice(0, 1500);
      } catch (_) {}
      net.push({ s: res.status(), m: res.request().method(), u: u.split("?")[0].slice(-80), body });
    }
  });

  const box = await page.evaluate(() => {
    const el = document.querySelector('[role=listbox][aria-label="OAuth-Client"]');
    if (!el) return null;
    const r = el.getBoundingClientRect();
    return { x: r.x, y: r.y, w: r.width, h: r.height, expanded: el.getAttribute("aria-expanded") };
  });
  console.log("box", box);

  if (box && box.expanded !== "true") {
    await page.mouse.click(box.x + box.w / 2, box.y + box.h / 2);
    await sleep(800);
  }

  // Click the visible option just below the combobox
  if (box) {
    await page.mouse.click(box.x + 180, box.y + box.h + 28);
    await sleep(600);
  }

  const selected = await page.evaluate(() => {
    const el = document.querySelector('[role=listbox][aria-label="OAuth-Client"]');
    return {
      text: el && (el.innerText || "").trim(),
      expanded: el && el.getAttribute("aria-expanded"),
    };
  });
  console.log("selected", selected);

  if (!/Android-Client|qipu/i.test(selected.text || "")) {
    await page.keyboard.press("ArrowDown");
    await sleep(200);
    await page.keyboard.press("Enter");
    await sleep(500);
  }

  const selected2 = await page.evaluate(() => {
    const el = document.querySelector('[role=listbox][aria-label="OAuth-Client"]');
    const save = [...document.querySelectorAll("button")].find((e) =>
      /Änderungen speichern/i.test(e.innerText || ""),
    );
    return {
      text: el && (el.innerText || "").trim(),
      saveDisabled: save ? Boolean(save.disabled) : "missing",
    };
  });
  console.log("selected2", selected2);

  if (selected2.saveDisabled === false) {
    const click = await page.evaluate(() => {
      const b = [...document.querySelectorAll("button")].find((e) =>
        /Änderungen speichern/i.test(e.innerText || ""),
      );
      if (!b) return "missing";
      b.click();
      return "clicked";
    });
    console.log("save", click);
    await sleep(4000);
  } else {
    console.log("save still disabled, trying click anyway");
    await page.evaluate(() => {
      const b = [...document.querySelectorAll("button")].find((e) =>
        /Änderungen speichern/i.test(e.innerText || ""),
      );
      if (b) b.click();
    });
    await sleep(4000);
  }

  const after = await page.evaluate(() => ({
    url: location.href,
    title: document.title,
    text: (document.body.innerText || "").slice(800, 2800),
    saveDisabled: [...document.querySelectorAll("button")].some(
      (e) => /Änderungen speichern/i.test(e.innerText || "") && e.disabled,
    ),
  }));
  console.log("AFTER", JSON.stringify(after, null, 2));
  console.log("NET", JSON.stringify(net, null, 2));
  await page.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-creds-saved.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
