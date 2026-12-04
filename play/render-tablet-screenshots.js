const fs = require("fs");
const path = require("path");
const puppeteer = require("puppeteer-core");

const EDGE = "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe";
const CHROME = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const executablePath = fs.existsSync(EDGE) ? EDGE : CHROME;

const dir = path.join(__dirname, "screenshots");
const outDir = path.join(__dirname, "screenshots", "tablet-png");
fs.mkdirSync(outDir, { recursive: true });

// 1920x1200 ≈ 16:10 landscape — valid for 7" and 10" tablet screenshots
const W = 1920;
const H = 1200;

const pages = [
  { html: "tablet-home.html", out: "t01_home.png" },
  { html: "tablet-game.html", out: "t02_game.png" },
  { html: "tablet-leaderboard.html", out: "t03_leaderboard.png" },
  { html: "tablet-win.html", out: "t04_win.png" },
];

(async () => {
  const browser = await puppeteer.launch({
    executablePath,
    headless: true,
    args: ["--no-sandbox", "--disable-gpu"],
  });
  const page = await browser.newPage();
  await page.setViewport({ width: W, height: H, deviceScaleFactor: 1 });

  for (const p of pages) {
    const file = path.join(dir, p.html);
    const url = "file:///" + file.replace(/\\/g, "/");
    await page.goto(url, { waitUntil: "networkidle0", timeout: 30000 });
    await new Promise((r) => setTimeout(r, 250));
    const out = path.join(outDir, p.out);
    await page.screenshot({
      path: out,
      type: "png",
      clip: { x: 0, y: 0, width: W, height: H },
    });
    console.log("OK", out, fs.statSync(out).size);
  }

  await browser.close();
  console.log("DONE");
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
