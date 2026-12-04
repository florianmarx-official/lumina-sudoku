const puppeteer = require("puppeteer-core");
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const CREDS_URL =
  "https://play.google.com/console/u/0/developers/7585209785251940649/app/4974069842938446261/games/configuration-credentials";
const PUB_URL =
  "https://play.google.com/console/u/0/developers/7585209785251940649/app/4974069842938446261/games/publication";

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 180000,
  });
  const pages = await browser.pages();
  const cloud = pages.find((x) => /console.cloud.google.com/i.test(x.url()));
  const play = pages.find((x) => /play.google.com\/console/i.test(x.url()));

  if (cloud) {
    await cloud.evaluate(() => {
      const b = [...document.querySelectorAll("button")].find((e) => /^\s*Ok\s*$/i.test((e.innerText || "").trim()));
      if (b) b.click();
    });
  }

  await play.bringToFront();
  await play.goto(CREDS_URL, { waitUntil: "domcontentloaded", timeout: 60000 });
  await sleep(3500);

  pageOn(play);

  await play.evaluate(() => {
    const android = [...document.querySelectorAll("input[type=radio]")];
    if (android[0]) android[0].click();
  });

  const nameInput = await play.evaluate(() => {
    const el = [...document.querySelectorAll("input[type=text]")].find((e) => e.value === "Hopster" || e.value === "");
    return el ? el.getBoundingClientRect().toJSON() : null;
  });
  if (nameInput) {
    await play.mouse.click(nameInput.x + 40, nameInput.y + 12);
    await play.keyboard.down("Control");
    await play.keyboard.press("KeyA");
    await play.keyboard.up("Control");
    await play.keyboard.type("Hopster Play Signing", { delay: 10 });
  }

  // refresh clients
  await play.evaluate(() => {
    const b = [...document.querySelectorAll("button, a")].find((e) =>
      /OAuth-Clients aktualisieren/i.test(e.innerText || ""),
    );
    if (b) b.click();
  });
  await sleep(4000);

  const box = await play.evaluate(() => {
    const el = document.querySelector('[role=listbox][aria-label="OAuth-Client"]');
    if (!el) return null;
    const r = el.getBoundingClientRect();
    return { x: r.x, y: r.y, w: r.width, h: r.height, expanded: el.getAttribute("aria-expanded"), text: el.innerText };
  });
  console.log("box", box);
  if (box) {
    await play.mouse.click(box.x + box.w / 2, box.y + box.h / 2);
    await sleep(1000);
  }
  await play.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-signing-dropdown.png" });

  const opts = await play.evaluate(() =>
    [...document.querySelectorAll('[role=option]')].map((e) => ({
      text: (e.innerText || "").trim(),
      rect: e.getBoundingClientRect().toJSON(),
    })),
  );
  console.log("opts", JSON.stringify(opts, null, 2));

  const signing = opts.find((o) => /App Signing|65p6qm7mksvmhrpb0vt94ktlbh2opsns/i.test(o.text));
  if (signing) {
    await play.mouse.click(signing.rect.x + 40, signing.rect.y + signing.rect.height / 2);
    console.log("picked signing");
  } else if (box) {
    // click second option if two clients; first is upload, second signing
    const pick = opts.find((o) => /Hopster Play App Signing/i.test(o.text)) || opts[1] || opts[0];
    if (pick) {
      await play.mouse.click(pick.rect.x + 40, pick.rect.y + pick.rect.height / 2);
      console.log("picked fallback", pick.text);
    } else {
      await play.mouse.click(box.x + 180, box.y + box.h + 80);
      console.log("clicked below for second option");
    }
  }
  await sleep(800);

  const selected = await play.evaluate(() => {
    const el = document.querySelector('[role=listbox][aria-label="OAuth-Client"]');
    const save = [...document.querySelectorAll("button")].find((e) => /Änderungen speichern/i.test(e.innerText || ""));
    return {
      text: el && (el.innerText || "").trim(),
      saveDisabled: save ? Boolean(save.disabled) : "missing",
    };
  });
  console.log("selected", selected);

  if (selected.saveDisabled === false) {
    await play.evaluate(() => {
      const b = [...document.querySelectorAll("button")].find((e) => /Änderungen speichern/i.test(e.innerText || ""));
      if (b) b.click();
    });
    await sleep(5000);
  }
  const after = await play.evaluate(() => (document.body.innerText || "").slice(700, 2500));
  console.log("AFTER", after);
  await play.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-signing-saved.png" });

  await play.goto(PUB_URL, { waitUntil: "domcontentloaded", timeout: 60000 });
  await sleep(3000);
  const pub = await play.evaluate(() => (document.body.innerText || "").slice(0, 1800));
  console.log("PUB", pub);
  await play.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-pub-after-signing.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});

function pageOn(page) {
  page.on("response", async (res) => {
    const u = res.url();
    if (/playconsolegames-pa.*credentials/i.test(u)) {
      let body = "";
      try {
        body = (await res.text()).slice(0, 800);
      } catch (_) {}
      console.log("RESP", res.status(), res.request().method(), body);
    }
  });
}
