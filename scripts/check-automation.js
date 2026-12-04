'use strict';

const assert = require('node:assert/strict');
const { scenarios, prepareInquiry } = require('../automatyzacja/demo');
const { automationPage } = require('./build-automation');

const complete = prepareInquiry(scenarios.complete);
assert.deepEqual(complete, {
  service: 'Montaż klimatyzacji',
  town: 'Wschowa',
  area: '45 m²',
  step: 'Przekaż ekipie do wyceny. Ekipa ustala cenę i termin.',
});

const incomplete = prepareInquiry(scenarios.incomplete);
assert.equal(incomplete.town, 'Do uzupełnienia');
assert.equal(incomplete.area, 'Do uzupełnienia');
assert.match(incomplete.step, /proszę podać miejscowość i metraż/);

const partial = prepareInquiry({ ...scenarios.incomplete, town: 'Wschowa' });
assert.equal(partial.town, 'Wschowa');
assert.match(partial.step, /proszę podać metraż lokalu/);

const html = automationPage();
assert.match(html, /id="demo-scenarios"[^>]+hidden/);
assert.match(html, /data-field="town">Wschowa/);
assert.match(html, /href="#kontakt">Kontakt/);
assert.match(html, /property="og:image" content="https:\/\/pachulski.dev\/automatyzacja\/og.png"/);
console.log('Checked complete and incomplete work orders, a single missing field and the static example.');
