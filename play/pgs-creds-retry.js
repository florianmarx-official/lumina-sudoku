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

  page.on("request", (req) => {
    const u = req.url();
    if (/playconsolegames-pa.*credentials/i.test(u) && req.method() === "POST") {
      console.log("POSTURL", u.split("?")[0]);
      console.log("POSTHEADERS", JSON.stringify(req.headers()));
      console.log("POSTBODY", req.postData());
    }
  });
  page.on("response", async (res) => {
    const u = res.url();
    if (/playconsolegames-pa.*credentials/i.test(u)) {
      let body = "";
      try {
        body = await res.text();
      } catch (_) {}
      console.log("RESP", res.status(), res.request().method(), body.slice(0, 2000));
    }
  });

  const save = await page.evaluate(() => {
    const b = [...document.querySelectorAll("button")].find((e) =>
      /Änderungen speichern/i.test(e.innerText || ""),
    );
    if (!b) return "missing";
    if (b.disabled) return "disabled";
    b.click();
    return "clicked";
  });
  console.log("save", save);
  await sleep(5000);

  const cloud = pages.find((x) => /console.cloud.google.com/i.test(x.url()));
  if (cloud) {
    await cloud.bringToFront();
    await cloud.goto("https://console.cloud.google.com/auth/data-access?project=hopster-506723", {
      waitUntil: "domcontentloaded",
      timeout: 60000,
    });
    await sleep(4000);
    const t = await cloud.evaluate(() => (document.body.innerText || "").slice(0, 3500));
    console.log("\n==== DATENZUGRIFF ====\n", t);
    await cloud.screenshot({ path: "C:/Users/flori/LuminaSudoku/play/pgs-datenzugriff.png" });
  }
  await browser.disconnect();
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
