'use strict';

const assert = require('node:assert/strict');
const { scenarios, prepareInquiry } = require('../automatyzacja/demo');
const L = require('./build-learning');
const { EXAMPLE_GROUPS, BRAND_PAGE_PUBLIC, automationPage, casePage, brandPage, INTERVIEW, AB_TEST } = require('./build-automation');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');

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
assert.deepEqual(EXAMPLE_GROUPS.map(g => g.title), ['Obsługa klientów', 'Tworzenie treści']);
for (const g of EXAMPLE_GROUPS) for (const item of g.items) {
  assert.ok(html.includes(L.esc(item.problem)), `Example missing on the page: ${item.problem}`);
  assert.ok(item.does && item.you && item.flow, `Example needs what it does, what stays with the owner and its tested flow: ${item.problem}`);
}
if (BRAND_PAGE_PUBLIC) assert.match(html, /href="marka\/">Marka i strona z dowodami/);
else assert.doesNotMatch(html, /automatyzacja\/marka\/|href="marka\/"/, 'Hidden brand page is still linked from /automatyzacja/');

const caseStudy = casePage();
assert.match(html, /href="case-study\/"/);
assert.match(caseStudy, /fikcyjny salon Aurora/);
assert.match(caseStudy, /href="\.\.\/#kontakt"/);

const events = fs.readFileSync(path.join(__dirname, '../automatyzacja/events.js'), 'utf8');
function countEvents(url, navigator = {}, target = 'case-study/') {
  const received = [];
  const page = new URL(url);
  const listeners = {};
  const exampleLink = { href: new URL(target, page).href };
  vm.runInNewContext(events, {
    location: page, navigator, URL, URLSearchParams, Image: class {
      set src(value) { received.push(new URL(value).searchParams.get('p')); }
    },
    document: {
      querySelectorAll: () => [exampleLink],
      querySelector: () => null,
      addEventListener: (name, handler) => { listeners[name] = handler; },
    },
  });
  listeners.click?.({ target: { closest: () => exampleLink } });
  return { received, href: exampleLink.href };
}
assert.deepEqual(countEvents('https://pachulski.dev/automatyzacja/?utm_content=F02&note=private').received,
  ['b2b/visit-offer/F02', 'b2b/open-case-study/F02']);
assert.match(countEvents('https://pachulski.dev/automatyzacja/?utm_content=F02&note=private').href, /\?utm_content=F02$/);
assert.deepEqual(countEvents('https://pachulski.dev/automatyzacja/?utm_content=private').received,
  ['/automatyzacja/', 'b2b/open-case-study/unspecified']);
assert.deepEqual(countEvents('https://pachulski.dev/automatyzacja/?analytics=off').received, []);
assert.deepEqual(countEvents('https://pachulski.dev/automatyzacja/', { globalPrivacyControl: true }).received, []);
assert.deepEqual(countEvents('http://localhost/automatyzacja/').received, []);
assert.deepEqual(countEvents('https://pachulski.dev/automatyzacja/?utm_content=F02', {}, 'case-study/warsztat/#film').received,
  ['b2b/visit-offer/F02', 'b2b/open-workshop/F02']);
assert.deepEqual(countEvents('https://pachulski.dev/automatyzacja/case-study/warsztat/?utm_content=F02', {}, '../../#kontakt').received,
  ['b2b/visit-workshop/F02', 'b2b/workshop-contact/F02']);
assert.match(countEvents('https://pachulski.dev/automatyzacja/?utm_source=facebook', {}, 'case-study/warsztat/').href,
  /\?utm_source=facebook$/);


const brand = brandPage();
assert.equal(INTERVIEW.length, 12);
assert.match(brand, /<link rel="canonical" href="https:\/\/pachulski.dev\/automatyzacja\/marka\/">/);
assert.match(brand, /property="og:image" content="https:\/\/pachulski.dev\/automatyzacja\/marka\/og.png"/);
assert.match(brand, /href="\.\.\/\.\.\/automatyzacja\/marka\/" aria-current="page">Marka i strona www/);
assert.doesNotMatch(brand, /href="\.\.\/\.\.\/automatyzacja\/" aria-current/);
assert.match(brand, /mailto:m\.pachulski94\+wywiad@gmail\.com\?subject=/);
assert.match(brand, /<img src="przyklad-salon.jpg" width="1200" height="615"[^>]+alt="[^"]{40,}">/);
assert.match(brand, /Nie wpisuj danych wrażliwych/);
for (const row of AB_TEST) assert.ok(brand.includes(row.plain) && brand.includes(row.method), `A/B row missing: ${row.label}`);
// The page must pass the same rule it sells: no stock phrases of the brand checker.
for (const phrase of ['indywidualne podejście', 'z pasją', 'kompleksow', 'najwyższej jakości', 'profesjonalizm']) {
  const visible = brand.replace(/<[^>]+>/g, ' ').replace(/„[^”]*”/g, ' ');
  assert.ok(!visible.toLowerCase().includes(phrase), `Stock phrase on the brand page: ${phrase}`);
}
console.log('Checked complete and incomplete work orders, a single missing field, the static example and the brand page.');
