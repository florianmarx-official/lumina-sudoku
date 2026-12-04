const fs = require("fs");
const path = require("path");
const puppeteer = require("puppeteer-core");

const EDGE = "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe";
const CHROME = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const executablePath = fs.existsSync(EDGE) ? EDGE : CHROME;

const dir = path.join(__dirname, "screenshots");
const outDir = path.join(__dirname, "screenshots", "png");
fs.mkdirSync(outDir, { recursive: true });

const pages = [
  { html: "home.html", out: "01_home.png" },
  { html: "game4.html", out: "02_easy_4x4.png" },
  { html: "game6.html", out: "03_medium_6x6.png" },
  { html: "game9.html", out: "04_hard_9x9.png" },
  { html: "leaderboard.html", out: "05_leaderboard.png" },
  { html: "win.html", out: "06_win.png" },
];

(async () => {
  const browser = await puppeteer.launch({
    executablePath,
    headless: true,
    args: ["--no-sandbox", "--disable-gpu", "--font-render-hinting=none"],
  });
  const page = await browser.newPage();
  await page.setViewport({ width: 1080, height: 1920, deviceScaleFactor: 1 });

  for (const p of pages) {
    const file = path.join(dir, p.html);
    const url = "file:///" + file.replace(/\\/g, "/");
    await page.goto(url, { waitUntil: "networkidle0", timeout: 30000 });
    await new Promise((r) => setTimeout(r, 200));
    const out = path.join(outDir, p.out);
    await page.screenshot({ path: out, type: "png", clip: { x: 0, y: 0, width: 1080, height: 1920 } });
    console.log("OK", out, fs.statSync(out).size);
  }

  await browser.close();
  console.log("DONE");
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
