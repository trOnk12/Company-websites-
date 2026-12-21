#!/usr/bin/env node
'use strict';

// Render the three Measured article share cards. Set CHROMIUM_PATH to use a local browser.
const fs = require('fs');
const path = require('path');
const { chromium } = require('@playwright/test');
const ROOT = path.join(__dirname, '..');
const font = f => `url(data:font/woff2;base64,${fs.readFileSync(path.join(ROOT, 'fonts', f)).toString('base64')})`;
const image = f => `data:image/png;base64,${fs.readFileSync(path.join(ROOT, 'measured/005-compose-accessibility/data/before', f)).toString('base64')}`;
const cards = [
  { dir: '005-compose-accessibility', eyebrow: 'MEASURED / 005 · ANDROID', title: 'Two identical buttons. One accessibility bug.', detail: `<div class="pair"><div><img src="${image('R7.png')}" alt=""><span>Button A</span></div><div><img src="${image('K2.png')}" alt=""><span>Button B</span></div></div><p class="caption">Same pixels. Different semantics.</p>`, kind: 'visual' },
  { dir: '006-mcp-preview', eyebrow: 'MEASURED / 006 · MCP', title: 'My MCP tool made a fixed button look broken', detail: `<div class="metric"><strong>3 / 6 <span>→</span> 6 / 6</strong><p>Name checks matching Compose tests after restoring child semantics.</p></div>`, kind: 'metric-card' },
  { dir: '007-rollback', eyebrow: 'MEASURED / 007 · JAVA', title: 'The rollback test passed. Then we ran without a Java compiler.', detail: `<div class="runtime"><div><span>FULL JDK</span><strong>Rollback passed</strong></div><div><span>RESTRICTED RUNTIME</span><strong>Startup failed</strong></div></div>`, kind: 'runtime-card' },
];
const esc = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
function html(card) { return `<!doctype html><html lang="en"><head><meta charset="utf-8"><style>
@font-face { font-family: Lit; src: ${font('literata-600.woff2')}; font-weight: 600; }
@font-face { font-family: Atk; src: ${font('atkinson-hyperlegible-next-var.woff2')}; font-weight: 200 800; }
@font-face { font-family: Mono; src: ${font('jetbrains-mono-400.woff2')}; }
* { box-sizing: border-box; margin: 0; }
body { width: 1200px; height: 630px; background: #f6f2e9; color: #1f2a27; border-left: 18px solid #205647; padding: 55px 68px 42px; display: flex; flex-direction: column; font-family: Atk, sans-serif; }
.eyebrow { font: 21px Mono, monospace; color: #205647; letter-spacing: .02em; }
.content { display: flex; align-items: center; gap: 30px; flex: 1; min-height: 0; }
h1 { font: 600 58px/1.45 Lit, Georgia, serif; letter-spacing: -.02em; }
.visual h1 { width: 650px; flex-shrink: 0; }
.pair { display: flex; gap: 12px; }
.pair div { background: #fffaf0; padding: 8px; border: 1px solid #c6d0c2; text-align: center; }
.pair img { display: block; width: 145px; height: 145px; }
.pair span { display: block; font-size: 19px; margin: 7px 0 2px; color: #205647; font-weight: 700; }
.caption { text-align: center; margin-top: 15px; font-size: 20px; color: #58675e; }
.metric-card .content, .runtime-card .content { display: block; padding-top: 34px; }
.metric-card h1 { max-width: 965px; font-size: 56px; }
.metric { margin-top: 30px; display: flex; align-items: center; gap: 30px; background: #e4ede3; border-left: 6px solid #205647; padding: 18px 24px; }
.metric strong { font: 600 39px Lit, Georgia, serif; color: #205647; white-space: nowrap; }
.metric strong span { color: #758779; }
.metric p { max-width: 510px; font-size: 24px; line-height: 1.25; }
.runtime-card h1 { max-width: 1000px; font-size: 54px; }
.runtime { display: flex; margin-top: 30px; gap: 14px; }
.runtime div { flex: 1; background: #e4ede3; border-left: 6px solid #205647; padding: 14px 20px; }
.runtime div + div { background: #eee3d7; border-color: #9c573a; }
.runtime span { display: block; color: #52665a; font: 17px Mono, monospace; }
.runtime strong { display: block; margin-top: 5px; font-size: 25px; }
.foot { border-top: 2px solid #bec9ba; padding-top: 17px; display: flex; justify-content: space-between; font-size: 22px; }
.foot span { color: #205647; }
</style></head><body class="${card.kind}"><div class="eyebrow">${esc(card.eyebrow)}</div><div class="content"><h1>${esc(card.title)}</h1><div>${card.detail}</div></div><div class="foot"><b>Mateusz Pachulski</b><span>pachulski.dev / measured</span></div></body></html>`; }
(async () => {
  const browser = await chromium.launch(process.env.CHROMIUM_PATH ? { executablePath: process.env.CHROMIUM_PATH } : {});
  try {
    const page = await browser.newPage({ viewport: { width: 1200, height: 630 }, deviceScaleFactor: 1 });
    for (const card of cards) {
      await page.setContent(html(card), { waitUntil: 'load' });
      await page.evaluate(() => document.fonts.ready);
      const overflow = await page.evaluate(() => {
        const body = document.body.getBoundingClientRect();
        return [...document.querySelectorAll('body *')].filter(el => {
          const r = el.getBoundingClientRect();
          return r.left < body.left || r.right > body.right || r.top < body.top || r.bottom > body.bottom || el.scrollWidth > el.clientWidth + 1 || el.scrollHeight > el.clientHeight + 1;
        }).map(el => `${el.tagName}.${el.className} ${el.scrollWidth}/${el.clientWidth} ${el.scrollHeight}/${el.clientHeight} ${JSON.stringify(el.getBoundingClientRect().toJSON())}`);
      });
      if (overflow.length) throw new Error(`${card.dir}: overflow in ${overflow.join(', ')}`);
      const out = path.join(ROOT, 'measured', card.dir, 'og.png');
      await page.screenshot({ path: out });
      console.log(`Wrote ${path.relative(ROOT, out)}`);
    }
  } finally { await browser.close(); }
})().catch(err => { console.error(err); process.exitCode = 1; });
