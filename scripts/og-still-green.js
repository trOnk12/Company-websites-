#!/usr/bin/env node
'use strict';

// Regenerate the shared preview for Still Green with node scripts/og-still-green.js.
const fs = require('fs');
const path = require('path');
const { chromium } = require('@playwright/test');
const ROOT = path.join(__dirname, '..');
const out = path.join(ROOT, 'labs', 'still-green', 'og.png');
const font = f => `url(data:font/woff2;base64,${fs.readFileSync(path.join(ROOT, 'fonts', f), 'base64')})`;

// Keep the parking bay and the two phones as vector shapes until the final render.
function phone(x, tilt) {
  return `<g transform="translate(${x} 393) rotate(${tilt})">
    <rect x="-91" y="-141" width="182" height="294" rx="33" fill="#0b211e"/>
    <rect x="-91" y="-147" width="182" height="294" rx="33" fill="#0c2821" stroke="#f7f3e7" stroke-width="5"/>
    <rect x="-80" y="-136" width="160" height="272" rx="24" fill="#f7f3e7"/>
    <rect x="-26" y="-127" width="52" height="12" rx="6" fill="#0c2821"/>
    <circle cy="-28" r="52" fill="#146343"/>
    <path d="M-25 -27l17 18 34-39" fill="none" stroke="#bcf997" stroke-width="12" stroke-linecap="round" stroke-linejoin="round"/>
    <text y="74" font-size="38" fill="#103b30">Booked</text>
    <rect x="-30" y="118" width="60" height="6" rx="3" fill="#103b30"/>
  </g>`;
}

const html = `<!doctype html><html lang="en"><meta charset="utf-8"><style>
  @font-face { font-family: Literata; src: ${font('literata-600.woff2')}; font-weight: 600; }
  @font-face { font-family: Atkinson; src: ${font('atkinson-hyperlegible-next-var.woff2')}; font-weight: 200 800; }
  @font-face { font-family: Mono; src: ${font('jetbrains-mono-400.woff2')}; }
  * { box-sizing: border-box; margin: 0; }
  body { height: 100vh; display: flex; flex-direction: column; justify-content: space-between;
         padding: 48px 66px 42px; background: #103b30; color: #f7f3e7; font: 800 44px/1.1 Atkinson; }
  header { display: flex; align-items: center; gap: 25px; }
  header::before { content: ""; width: 14px; height: 34px; transform: skew(-13deg); background: #bcf997;
                   box-shadow: 20px 0 #81c887, 40px 0 #579876; margin-right: 40px; }
  h1 { font: 600 95px/1.12 Literata; letter-spacing: -.038em; }
  h1 span { color: #bcf997; }
  p { font: 550 46px/1.1 Atkinson; }
  footer { font: 30px Mono; color: #b6d8ca; }
  svg { position: absolute; right: 24px; top: 0; width: 560px; height: 630px; }
</style><body>
  <header>Still Green</header>
  <h1>Tests pass.<br><span>App fails.</span></h1>
  <p>Four puzzles. Can you<br>find the missing test?</p>
  <footer>pachulski.dev</footer>
  <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 560 630" text-anchor="middle" font-family="Atkinson" font-weight="800">
    <defs>
      <pattern id="stripes" patternUnits="userSpaceOnUse" width="34" height="34">
        <path d="M0 0L34 34M-17 17L17 51M17 -17L51 17" stroke="#50856d" stroke-width="8"/>
      </pattern>
    </defs>
    <rect x="34" y="62" width="492" height="497" fill="url(#stripes)" rx="16"/>
    <rect x="135" y="62" width="290" height="498" fill="#185343"/>
    <path d="M135 462V62H425V462" fill="none" stroke="#f7f3e7" stroke-width="9"/>
    <text x="280" y="226" font-size="170" fill="#f7f3e7">P</text>
    ${phone(168, -10)}${phone(392, 10)}
  </svg>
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
