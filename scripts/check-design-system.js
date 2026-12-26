'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { components, render } = require('./design-system');

const root = path.join(__dirname, '..');
const sections = { course: 'courses', learning: 'articles', measured: 'measured', labs: 'courses' };
const files = [
  'index.html', 'design-system/index.html', 'automatyzacja/index.html', 'automatyzacja/nl/index.html',
  'automatyzacja/case-study/index.html', 'automatyzacja/case-study/warsztat/index.html',
  ...(require('./build-automation').BRAND_PAGE_PUBLIC ? ['automatyzacja/marka/index.html'] : []),
  ...Object.keys(sections).flatMap(dir => fs.readdirSync(path.join(root, dir), {recursive: true})
    .filter(file => file.endsWith('.html')).map(file => dir + '/' + file.split(path.sep).join('/'))),
];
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
  const [dir] = file.split('/');
  if (sections[dir]) {
    const current = /^labs\/(missing-trip|trip-receipts)\//.test(file) ? 'articles' : sections[dir];
    const base = '../'.repeat(file.split('/').length - 1);
    const landing = file === dir + '/index.html';
    const expected = render('site-header', 'menu', { base, current, landing });
    assert.ok(html.includes(expected), `Check the section links and current location in ${file}`);
  }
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
  ['menu', /<header\b[^>]*>([\s\S]*?)<\/header>/],
  ['footer', /<footer\b[^>]*>([\s\S]*?)<\/footer>/],
]) {
  const section = home.match(block)?.[1];
  assert.ok(section, `Missing homepage ${area}`);
  const links = [...section.matchAll(/<a\b[^>]*href="(automatyzacja\/[^"]*)"[^>]*>/g)];
  assert.deepEqual(links.map(match => [match[1], match[0].match(/hreflang="([^"]+)"/)?.[1]]),
    [['automatyzacja/', 'pl'], ['automatyzacja/nl/', 'nl']], `Check both review links in the homepage ${area}`);
}

console.log(`Checked ${Object.keys(components).length} components, their live variants and ${files.length} pages.`);
