'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { components, render } = require('./design-system');

const root = path.join(__dirname, '..');
const files = ['labs/still-green/index.html', 'labs/missing-trip/index.html', 'labs/trip-receipts/index.html', 'index.html', 'nl/index.html', 'pl/index.html', 'course/index.html', 'design-system/index.html', 'automatyzacja/index.html', 'automatyzacja/nl/index.html', 'automatyzacja/case-study/warsztat/index.html', ...(require('./build-automation').BRAND_PAGE_PUBLIC ? ['automatyzacja/marka/index.html'] : []), 'measured/index.html', 'measured/findings/index.html', 'measured/001-caveman/index.html', 'measured/004-ai-written-tests/index.html', 'measured/005-compose-accessibility/index.html', 'measured/006-mcp-preview/index.html', 'measured/007-rollback/index.html'];
const guide = fs.readFileSync(path.join(root, 'design-system/index.html'), 'utf8');

for (const [component, { variants }] of Object.entries(components)) {
  for (const variant of variants) {
    assert.ok(guide.includes(`data-ui="${component}" data-variant="${variant}"`), `Missing live example for ${component}/${variant}`);
  }
  assert.throws(() => render(component, 'unsupported', {}), /Unknown design component or variant/);
}
assert.throws(() => render('__proto__', 'menu', {}), /Unknown design component or variant/);
assert.throws(() => render('section-nav', 'links', { label: 'Sections', links: [{ href: '#one', text: 'One' }, { href: '#one', text: 'Also one' }] }), /must be unique/);

for (const file of files) {
  const html = fs.readFileSync(path.join(root, file), 'utf8');
  assert.equal((html.match(/data-ui="site-header"/g) || []).length, 1, `${file} must use one design-system header`);
  for (const tag of html.matchAll(/<[^<>]+\bdata-ui="([^"\s]+)"[^<>]*>/g)) {
    const component = tag[1];
    const variant = tag[0].match(/\bdata-variant="([^"\s]+)"/)?.[1];
    assert.ok(Object.hasOwn(components, component) && components[component].variants.includes(variant), `${file} uses an unsupported ${component}/${variant}`);
  }
}

const home = fs.readFileSync(path.join(root, 'index.html'), 'utf8');
assert.ok(home.includes(render('site-header', 'menu', { base: '', home: true })), 'Rebuild the homepage menu');
const intro = home.match(/<section id="top"[^>]*>([\s\S]*?)<\/section>/)?.[1];
assert.ok(intro && intro.includes('id="home-courses-heading"'), 'Keep the courses in the portfolio intro');
assert.doesNotMatch(intro, /href="automatyzacja\//, 'Keep the service in navigation only');
for (const [area, block] of [
  ['services', /<section id="app-review"[^>]*>([\s\S]*?)<\/section>/],
  ['footer', /<footer\b[^>]*>([\s\S]*?)<\/footer>/],
]) {
  const section = home.match(block)?.[1];
  assert.ok(section, `Missing homepage ${area}`);
  const links = [...section.matchAll(/<a\b[^>]*href="(automatyzacja\/[^"]*)"[^>]*>/g)];
  assert.deepEqual(links.map(match => [match[1], match[0].match(/hreflang="([^"]+)"/)?.[1]]),
    [['automatyzacja/', 'pl'], ['automatyzacja/nl/', 'nl']], `Check both review links in the homepage ${area}`);
}

console.log(`Checked ${Object.keys(components).length} components, their live variants and ${files.length} pages.`);

// Require the same destinations and relative order even on legacy pages.
for (const dir of ['course', 'learning', 'measured', 'labs']) {
  const folder = path.join(root, dir);
  for (const file of fs.readdirSync(folder, { recursive: true }).filter(name => name.endsWith('.html'))) {
    const html = fs.readFileSync(path.join(folder, file), 'utf8');
    const base = '../'.repeat(file.split(path.sep).length);
    const current = dir === 'course' || dir === 'labs' ? 'courses' : 'articles';
    assert.ok(html.includes(render('site-header', 'menu', { base, current })), `Inconsistent navigation on ${dir}/${file}`);
  }
}
