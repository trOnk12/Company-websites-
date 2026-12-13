#!/usr/bin/env node
'use strict';

// Renders the link preview for /automatyzacja/marka/ in the same style as /automatyzacja/og.png.
//   node scripts/og-marka.js
const fs = require('fs');
const path = require('path');
const { chromium } = require('@playwright/test');

const ROOT = path.join(__dirname, '..');
const font = f => `url(data:font/woff2;base64,${fs.readFileSync(path.join(ROOT, 'fonts', f)).toString('base64')})`;
const html = `<!DOCTYPE html><html lang="pl"><head><meta charset="utf-8"><style>
  @font-face { font-family: Lit; src: ${font('literata-600.woff2')}; font-weight: 600; }
  @font-face { font-family: Atk; src: ${font('atkinson-hyperlegible-next-var.woff2')}; font-weight: 200 800; }
  * { margin: 0; box-sizing: border-box; }
  body { width: 1200px; height: 630px; background: #F6F2E9; color: #1F2A27; font-family: Atk, sans-serif;
         padding: 70px 80px 62px; display: flex; flex-direction: column; border-left: 18px solid #205647; }
  .eyebrow { font-size: 24px; letter-spacing: .02em; color: #205647; text-transform: uppercase; }
  h1 { font-family: Lit, Georgia, serif; font-weight: 600; font-size: 66px; line-height: 1.1; margin-top: 54px; max-width: 900px; }
  p { font-size: 28px; color: #5A665E; margin-top: 30px; }
  .foot { margin-top: auto; display: flex; justify-content: space-between; font-size: 24px; border-top: 2px solid #B7C4B8; padding-top: 26px; }
  .foot span { color: #205647; }
</style></head><body>
  <div class="eyebrow">Marka i strona www dla małych firm</div>
  <h1>Strona, której nie da się pomylić z szablonem.</h1>
  <p>Każde zdanie, kolor i font z faktów o Twojej firmie.</p>
  <div class="foot"><b style="font-weight:400">Mateusz Pachulski</b><span>pachulski.dev/automatyzacja/marka</span></div>
</body></html>`;

(async () => {
  const browser = await chromium.launch(process.env.CHROMIUM_PATH ? { executablePath: process.env.CHROMIUM_PATH } : {});
  const page = await browser.newPage({ viewport: { width: 1200, height: 630 } });
  await page.setContent(html, { waitUntil: 'load' });
  await page.evaluate(() => document.fonts.ready);
  if (await page.evaluate(() => document.body.scrollHeight > 630)) throw new Error('The preview text does not fit in 1200×630.');
  const out = path.join(ROOT, '_marka', 'media', 'og-marka.png'); // strona schowana; przy przywróceniu zapisz do automatyzacja/marka/og.png
  await page.screenshot({ path: out });
  await browser.close();
  console.log(`Wrote ${path.relative(ROOT, out)}`);
})();
