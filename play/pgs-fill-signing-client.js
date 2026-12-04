const puppeteer = require("puppeteer-core");
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function fillAt(page, x, y, value) {
  await page.mouse.click(x, y);
  await sleep(200);
  await page.keyboard.down("Control");
  await page.keyboard.press("KeyA");
  await page.keyboard.up("Control");
  await sleep(80);
  await page.keyboard.type(value, { delay: 10 });
  await sleep(200);
}

(async () => {
  const browser = await puppeteer.connect({
    browserURL: "http://127.0.0.1:9333",
    defaultViewport: null,
    protocolTimeout: 120000,
  });
  const pages = await browser.pages();
  const cloud = pages.find((x) => /console.cloud.google.com/i.test(x.url()));
  await cloud.bringToFront();
  await sleep(500);

  const dump = await cloud.evaluate(() =>
    [...document.querySelectorAll("input")].map((el) => ({
      type: el.type,
      aria: el.getAttribute("aria-label"),
      placeholder: el.placeholder,
      value: el.value,
      rect: el.getBoundingClientRect().toJSON(),
    })),
  );
  console.log("dump", JSON.stringify(dump, null, 2));

  const fields = dump.filter((d) => d.type === "text" || d.type === "");
  const name = fields.find((f) => /Android-Client|Hopster Play/i.test(f.value) || (!f.placeholder && f.rect.y > 200));
  const pkg = fields.find((f) => f.placeholder === "com.example");
  const sha = fields.find((f) => /12:34:56/.test(f.placeholder || ""));

  console.log("picked", { name, pkg, sha });
  if (!name || !pkg || !sha) throw new Error("missing fields");

  await fillAt(cloud, name.rect.x + 40, name.rect.y + 12, "Hopster Play App Signing");
  await fillAt(cloud, pkg.rect.x + 40, pkg.rect.y + 12, "com.hopster.arcade");
  await fillAt(
    cloud,
    sha.rect.x + 40,
    sha.rect.y + 12,
    "3E:2B:B6:FC:22:8C:2F:E9:01:4F:70:82:46:B2:AD:EF:01:FE:DF:7C",
  );

  const values = await cloud.evaluate(() =>
    [...document.querySelectorAll("input")].map((el) => el.value),
  );
  console.log("values", values);
  await cloud.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-client-filled.png" });

  const click = await cloud.evaluate(() => {
    const b = [...document.querySelectorAll("button")].find((e) => /^\s*Erstellen\s*$/i.test((e.innerText || "").trim()));
    if (!b) return "missing";
    b.click();
    return "clicked";
  });
  console.log("create", click);
  await sleep(5000);
  const after = await cloud.evaluate(() => ({
    url: location.href,
    title: document.title,
    text: (document.body.innerText || "").slice(0, 2500),
  }));
  console.log(JSON.stringify(after, null, 2));
  await cloud.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-client-created.png" });
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
