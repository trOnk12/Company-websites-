'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const { components, render } = require('./design-system');

const root = path.join(__dirname, '..');
const files = ['index.html', 'course/index.html', 'design-system/index.html', 'automatyzacja/index.html', 'measured/index.html', 'measured/001-caveman/index.html', 'measured/002-superpowers/index.html', 'measured/003-break-the-agent/index.html', 'measured/004-ai-written-tests/index.html', 'guides/index.html', 'guides/claude-md/index.html', 'guides/hooks/index.html', 'guides/skills-subagents/index.html', 'guides/android-project/index.html'];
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

console.log(`Checked ${Object.keys(components).length} components, their live variants and ${files.length} pages.`);
