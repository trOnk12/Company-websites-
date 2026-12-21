'use strict';

const assert = require('node:assert/strict');
const { scenarios, prepareInquiry } = require('../automatyzacja/demo');
const { BRAND_PAGE_PUBLIC, automationPage, casePage, brandPage, INTERVIEW, AB_TEST } = require('./build-automation');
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
assert.match(html, /<html lang="pl">/);
assert.match(html, /rel="canonical" href="https:\/\/pachulski\.dev\/automatyzacja\/"/);
assert.match(html, /property="og:image" content="https:\/\/pachulski\.dev\/automatyzacja\/przeglad\.png"/);
const main = html.match(/<main\b[^>]*>([\s\S]*?)<\/main>/)[1];
assert.match(main.replace(/<[^>]+>/g, ' ').replaceAll('&nbsp;', ' '), /\b249\s+zł/);
for (const id of ['przyklad', 'kontakt']) {
  assert.ok(html.includes(`href="#${id}"`), `Missing link to #${id}`);
  assert.equal(main.split(`id="${id}"`).length, 2, `Expected a unique #${id} destination`);
}
for (const id of ['book-test', 'book-fix', 'copy-address', 'services-optout']) {
  assert.match(html, new RegExp(`<button[^>]+id="${id}"`));
}
assert.match(main, /href="przeglad-rezerwacji\.pdf"/);
assert.match(main, /href="\.\.\/measured\/004-ai-written-tests\/"/);
assert.match(main, /id="booking-controls"[^>]*hidden/);
assert.match(main, /id="static-outcome">[\s\S]*Przed poprawką[\s\S]*Po poprawce/);
assert.match(main, /id="copy-tools"[^>]*hidden/);
const email = main.match(/id="kontakt"[\s\S]*href="mailto:([^?"]+@[^?"]+)/);
assert.ok(email, 'Expected a direct contact link');
assert.ok(main.includes(`id="address">${email[1]}<`), 'The visible address and mailto destination must match');
assert.match(html, /<script src="przeglad\.js(?:\?[^"]*)?" defer>/);
assert.match(html, /<script src="events\.js(?:\?[^"]*)?" defer>/);
assert.doesNotMatch(html, /id="demo-scenarios"|<img[^>]+goatcounter\.com\/count/);
if (BRAND_PAGE_PUBLIC) assert.match(html, /href="marka\/">Marka i strona z dowodami/);
else assert.doesNotMatch(html, /automatyzacja\/marka\/|href="marka\/"/, 'Hidden brand page is still linked from /automatyzacja/');

const caseStudy = casePage();
assert.match(caseStudy, /fikcyjny salon Aurora/);
assert.match(caseStudy, /href="\.\.\/#kontakt"/);

const events = fs.readFileSync(path.join(__dirname, '../automatyzacja/events.js'), 'utf8');
function analytics(url, { navigator = {}, optedOut = false, target = 'case-study/' } = {}) {
  const page = new URL(url);
  const received = [];
  const handlers = {};
  const exampleLink = { href: new URL(target, page).href };
  const button = selector => ({
    addEventListener(name, handler) { handlers[selector + ':' + name] = handler; },
  });
  vm.runInNewContext(events, {
    location: page, navigator, URL, URLSearchParams,
    localStorage: { getItem: key => key === 'services-analytics-optout' && optedOut ? '1' : null },
    Image: class {
      set src(value) {
        const pixel = new URL(value);
        assert.equal(pixel.origin + pixel.pathname, 'https://tronk12.goatcounter.com/count');
        assert.equal(this.referrerPolicy, 'no-referrer');
        assert.doesNotMatch(decodeURIComponent(pixel.search), /SECRET|private|mailto|subject|@/i);
        received.push(pixel.searchParams.get('p'));
      }
    },
    document: {
      querySelectorAll: () => [exampleLink],
      querySelector: selector => ['#book-test', '#book-fix', '#copy-address'].includes(selector) ? button(selector) : null,
      addEventListener: (name, handler) => { handlers[name] = handler; },
    },
  });
  return {
    received, href: exampleLink.href,
    click(href = exampleLink.href) {
      const link = { href: new URL(href, page).href, closest: selector => selector === '#kontakt' };
      handlers.click?.({ target: { closest: () => link } });
    },
    press: selector => handlers[selector + ':click']?.(),
    copied: () => handlers['review:copied']?.({ detail: 'SECRET' }),
  };
}

const offer = 'https://pachulski.dev/automatyzacja/';
const dutch = automationPage('nl');
assert.deepEqual(Object.keys(require('./review-copy').nl), Object.keys(require('./review-copy').pl));
for (const language of [html, dutch]) {
  assert.doesNotMatch(language, /undefined|\$\{|href="[^"]*case-study/);
  assert.ok(language.includes('hreflang="nl" href="' + offer + 'nl/"'));
  assert.ok(language.includes('hreflang="pl" href="' + offer + '"'));
}
assert.ok(dutch.includes('rel="canonical" href="' + offer + 'nl/"'));
assert.match(dutch, /<html lang="nl">/);
assert.match(dutch, /249 PLN/);
assert.match(dutch, /href="reservering\.pdf"/);
for (const [page, scope, prompt] of [
  [html, /249 zł.*jeden scenariusz.*raport.*jeden ponowny test po Twojej poprawce/, 'Buduję … w …'],
  [dutch, /249 PLN.*één scenario.*rapport.*één hertest na jouw aanpassing/, 'Ik bouw … met …'],
]) {
  assert.match(page.match(/<p class="fee">(.+?)<\/p>/)[1], scope);
  const contact = page.match(/id="kontakt"[\s\S]*?href="(mailto:[^"]+)"/);
  assert.ok(contact, 'The inquiry must open an email draft');
  const link = new URL(contact[1].replaceAll('&amp;', '&'));
  assert.equal(link.pathname, email[1]);
  assert.ok(page.includes(`id="address">${link.pathname}<`));
  assert.ok(link.searchParams.get('body')?.includes(prompt));
}
const toDutch = analytics(offer + '?utm_content=F71&utm_source=facebook&analytics=off&note=SECRET', {target:'nl/'});
assert.equal(toDutch.href, offer + 'nl/?utm_content=F71&utm_source=facebook&analytics=off');
const nlVisit = analytics(offer + 'nl/?utm_content=F74&utm_source=linkedin', {target:'../'});
nlVisit.press('#book-fix');
nlVisit.click('reservering.pdf');
nlVisit.copied();
assert.deepEqual(nlVisit.received, ['b2b/visit-offer-nl/F74','b2b/booking-fix/F74','b2b/open-report/F74','b2b/contact-copy/F74']);
assert.equal(nlVisit.href, offer + '?utm_content=F74&utm_source=linkedin');
for (const code of ['F71', 'F72', 'F73', 'F75', 'F76']) {
  const visit = analytics(offer + `?utm_content=${code.toLowerCase()}&utm_source=SECRET&note=private`);
  visit.click('https://example.org/automatyzacja/przeglad-rezerwacji.pdf');
  visit.click('https://example.org/automatyzacja/#przyklad');
  visit.press('#copy-address');
  assert.deepEqual(visit.received, ['b2b/visit-offer/' + code]);
  for (let i = 0; i < 2; i++) {
    visit.click('#przyklad');
    visit.press('#book-test');
    visit.press('#book-fix');
    visit.click('przeglad-rezerwacji.pdf');
    visit.click('#kontakt');
    visit.copied();
    visit.click('mailto:private@example.org?subject=SECRET');
  }
  assert.deepEqual(visit.received, [
    'visit-offer', 'jump-example', 'booking-test', 'booking-fix', 'open-report', 'jump-contact-offer',
    'contact-copy', 'contact-intent', 'contact-email', 'contact-repeat', 'contact-email',
  ].map(name => `b2b/${name}/${code}`));
}

for (const options of [{ optedOut: true }, { navigator: { doNotTrack: '1' } },
  { navigator: { doNotTrack: 'yes' } }, { navigator: { webdriver: true } }]) {
  const visit = analytics(offer + '?utm_content=F71', options);
  visit.click('#przyklad');
  visit.press('#book-test');
  visit.copied();
  assert.deepEqual(visit.received, []);
}

// Archived examples keep their original events and carry only allowlisted tags to the offer.
function countEvents(url, navigator = {}, target) {
  const visit = analytics(url, { navigator, target });
  visit.click();
  return visit;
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
const disabledReturn = countEvents(offer + 'case-study/?utm_content=F72&analytics=off&note=private', {}, '../#kontakt');
assert.equal(disabledReturn.href, offer + '?utm_content=F72&analytics=off#kontakt');
assert.deepEqual(disabledReturn.received, []);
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
console.log('Checked the booking review, campaign events, privacy controls, archived examples and brand page.');
