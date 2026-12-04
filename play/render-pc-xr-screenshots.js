const fs = require("fs");
const path = require("path");
const puppeteer = require("puppeteer-core");

const EDGE = "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe";
const CHROME = "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe";
const executablePath = fs.existsSync(EDGE) ? EDGE : CHROME;
const dir = path.join(__dirname, "screenshots");

const jobs = [
  // PC / Chromebook: 16:9 2560x1440
  {
    outDir: path.join(dir, "pc-png"),
    w: 2560,
    h: 1440,
    pages: [
      { html: "pc-home.html", out: "pc01_home.png" },
      { html: "pc-game.html", out: "pc02_game.png" },
      { html: "pc-leaderboard.html", out: "pc03_leaderboard.png" },
      { html: "pc-win.html", out: "pc04_win.png" },
    ],
  },
  // Android XR: 8:5 3840x2400
  {
    outDir: path.join(dir, "xr-png"),
    w: 3840,
    h: 2400,
    pages: [
      { html: "xr-home.html", out: "xr01_home.png" },
      { html: "xr-game.html", out: "xr02_game.png" },
      { html: "xr-leaderboard.html", out: "xr03_leaderboard.png" },
      { html: "xr-win.html", out: "xr04_win.png" },
    ],
  },
];

(async () => {
  const browser = await puppeteer.launch({
    executablePath,
    headless: true,
    args: ["--no-sandbox", "--disable-gpu", "--force-device-scale-factor=1"],
  });

  for (const job of jobs) {
    fs.mkdirSync(job.outDir, { recursive: true });
    const page = await browser.newPage();
    await page.setViewport({ width: job.w, height: job.h, deviceScaleFactor: 1 });
    for (const p of job.pages) {
      const file = path.join(dir, p.html);
      const url = "file:///" + file.replace(/\\/g, "/");
      await page.goto(url, { waitUntil: "networkidle0", timeout: 60000 });
      await new Promise((r) => setTimeout(r, 300));
      const out = path.join(job.outDir, p.out);
      await page.screenshot({
        path: out,
        type: "png",
        clip: { x: 0, y: 0, width: job.w, height: job.h },
      });
      // Convert to 24-bit PNG without alpha if needed via re-encode note: PNG from puppeteer may have alpha
      console.log("OK", out, fs.statSync(out).size);
    }
    await page.close();
  }

  await browser.close();
  console.log("DONE");
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
