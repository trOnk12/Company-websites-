#!/usr/bin/env node
'use strict';

// Regenerate the shared preview for both challenges with node scripts/og-still-green.js.
const fs = require('fs');
const path = require('path');
const { chromium } = require('@playwright/test');
const ROOT = path.join(__dirname, '..');
const out = path.join(ROOT, 'labs', 'still-green', 'og.png');
const font = f => `url(data:font/woff2;base64,${fs.readFileSync(path.join(ROOT, 'fonts', f), 'base64')})`;

const html = `<!doctype html><html lang="en"><meta charset="utf-8"><style>
  @font-face { font-family: Literata; src: ${font('literata-600.woff2')}; font-weight: 600; }
  @font-face { font-family: Atkinson; src: ${font('atkinson-hyperlegible-next-var.woff2')}; font-weight: 200 800; }
  @font-face { font-family: Mono; src: ${font('jetbrains-mono-400.woff2')}; }
  * { box-sizing: border-box; margin: 0; }
  body { height: 100vh; display: flex; flex-direction: column; justify-content: space-between;
         padding: 48px 68px 60px; background: #f6f2e9; color: #205647; border-left: 18px solid;
         font: 700 44px/1.2 Atkinson, sans-serif; }
  header { display: flex; align-items: center; justify-content: space-between;
           padding-bottom: 20px; border-bottom: 2px solid #b7c4b8; }
  header span { font: 35px Mono, monospace; }
  h1 { font: 600 98px/1.23 Literata, serif; letter-spacing: -.02em; color: #202b27; margin-bottom: 32px; }
  h1 span { color: #205647; }
  section { display: flex; align-items: center; justify-content: space-between; padding: 22px 50px 22px 28px;
            border-radius: 22px; background: #233730; color: #fffcf6; }
  svg { width: 100px; height: 100px; }
  p, strong { display: flex; align-items: center; gap: 30px; }
  strong { gap: 15px; color: #a7efba; font: 42px Mono, monospace; }
  strong::before { content: ''; width: 28px; height: 14px; border: solid; border-width: 0 0 6px 6px;
                   transform: translateY(-4px) rotate(-45deg); }
</style><body>
  <header>Still Green <span>pachulski.dev</span></header>
  <h1>Break the app.<br><span>Keep the tests green.</span></h1>
  <section>
    <svg viewBox="0 0 100 100">
      <circle cx="50" cy="50" r="50" fill="#f6f2e9"/>
      <g fill="none" stroke="#205647" stroke-width="6" stroke-linecap="round">
        <circle cx="45" cy="45" r="20"/><path d="M60 60L75 75"/>
      </g>
    </svg>
    <p>Screenshot <strong>PASS</strong></p>
    <p>Tap <strong>PASS</strong></p>
  </section>
</body></html>`;

(async () => {
  const browser = await chromium.launch({ executablePath: process.env.CHROMIUM_PATH });
  try {
    const page = await browser.newPage({ viewport: { width: 1200, height: 630 }, offline: true });
    await page.setContent(html);
    await page.evaluate(async () => {
      await document.fonts.ready;
      if ([...document.fonts].some(font => font.status !== 'loaded')) throw new Error('Missing preview font.');
      if (document.body.scrollHeight > innerHeight || document.body.scrollWidth > innerWidth) {
        throw new Error('The preview does not fit in 1200×630.');
      }
    });
    await page.screenshot({ path: out });
    console.log(`Wrote ${path.relative(ROOT, out)}`);
  } finally { await browser.close(); }
})();
