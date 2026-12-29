// @ts-check
const { test, expect } = require('./fixtures');

test.describe('Tutoring page', () => {
  test('is findable and shareable: local title, canonical, preview image, structured data, sitemap', async ({ page, request }) => {
    await page.goto('/korepetycje/');
    await expect(page).toHaveTitle(/matematyki.*do matury.*Wschowy/);
    await expect(page.locator('link[rel="canonical"]')).toHaveAttribute('href', 'https://pachulski.dev/korepetycje/');
    await expect(page.locator('meta[property="og:image"]')).toHaveAttribute('content', 'https://pachulski.dev/korepetycje/og.png');
    expect((await request.get('/korepetycje/og.png')).status()).toBe(200);
    const ld = JSON.parse(await page.locator('script[type="application/ld+json"]').textContent() || '{}');
    expect([].concat(ld.offers).map(o => o.price)).toEqual(['50', '60']);
    expect(ld.provider.telephone).toBe('+48789174023');
    for (const href of ['tel:+48789174023', 'sms:+48789174023', 'https://wa.me/48789174023']) {
      const contacts = await page.evaluate(() => matchMedia('(pointer:coarse)').matches) ? '.thumbbar' : '.contact-line';
      await expect(page.locator(`${contacts} a[href^="${href}"]`)).toBeVisible();
    }
    await expect(page.locator('#pytania summary')).toHaveText(/płatność.*odwoływanie/i);
    await expect(page.locator('body')).not.toContainText(/rozszerzona|ograniczona liczba/i);
    expect(ld.provider.name).toBe('Mateusz Pachulski');
    expect(await (await request.get('/sitemap.xml')).text()).toContain('https://pachulski.dev/korepetycje/');
  });

  test('a parent can propose a time: the e-mail reads like a person wrote it, and nothing fails to load', async ({ page }) => {
    const errors = [];
    page.on('console', m => { if (m.type() === 'error') errors.push(m.text()); });
    page.on('pageerror', e => errors.push(e.message));
    await page.goto('/korepetycje/');
    await page.click('#termin summary');
    await page.locator('#next').click();
    const dayButton = page.locator('#days button').first();
    const day = await dayButton.getAttribute('data-date');
    await dayButton.click();
    await expect(page.locator('#date')).toHaveValue(day);
    await expect(dayButton).toHaveAttribute('aria-pressed', 'true');
    await page.fill('#hour', '17:00');
    await page.fill('#topic', 'równania');
    await page.click('text=Przygotuj wiadomość');
    const body = decodeURIComponent(await page.locator('#send').getAttribute('href'));
    expect(body).toContain('subject=Korepetycje z matematyki: propozycja terminu');
    expect(body).toContain('godz. 17:00?');
    expect(body).toContain('Co przećwiczyć: równania');
    expect(body).not.toContain('zł');
    expect(body).toContain(day.slice(0, 4));
    await page.fill('#date', '');
    await expect(page.locator('#draft')).toBeHidden();
    await expect(page.locator('#days [aria-pressed="true"]')).toHaveCount(0);
    expect(errors).toEqual([]);
  });
});

test('offer texts include the phone, keep their code, and tag only the selected destination', async ({ page, context }) => {
  await context.grantPermissions(['clipboard-read', 'clipboard-write']);
  await page.goto('/korepetycje/udostepnij/');
  const variants = page.locator('.tabs button');
  await expect(variants).toHaveCount(6);
  const all = await variants.all();
  for (const puzzle of all.slice(3)) {
    await puzzle.click();
    expect(await page.locator('#post').innerText()).not.toContain('https://');
  }
  for (const variant of all.slice(0, 3)) {
    await variant.click();
    const post = await page.locator('#post').innerText();
    expect(post).toContain('+48 789 174 023');
    expect(post).toContain('https://pachulski.dev/korepetycje/?utm_content=M04');
    const href = await page.locator('#wa').getAttribute('href');
    expect(new URL(href).searchParams.get('text')).toBe(post + '&utm_source=whatsapp');
    for (const [id,param,source] of [['fb','u','facebook'], ['mess','link','messenger']]) {
      const share = new URL(await page.locator('#'+id).getAttribute('href'));
      expect(share.searchParams.get(param)).toBe('https://pachulski.dev/korepetycje/?utm_content=M04&utm_source='+source);
    }
    await page.locator('#copy').click();
    await expect.poll(() => page.evaluate(() => navigator.clipboard.readText())).toBe(post);
  }
});

test('a Facebook link to the puzzle opens its solution card, and phones get a ready SMS', async ({ page }) => {
  await page.goto('/korepetycje/#procenty');
  await expect(page.locator('#procenty')).toHaveJSProperty('open', true);
  await expect(page.locator('#procenty')).toContainText('192');
  expect(await page.locator('.cta-touch').getAttribute('href')).toMatch(/^sms:\+48789174023\?&body=Dzie/);
  expect((await page.request.get('/korepetycje/fb/zagadka.jpg')).status()).toBe(200);
});

test('a tutoring draft follows the parent across channels and clears on a new week', async ({page}) => {
  await page.goto('/korepetycje/?utm_content=m04');
  await page.click('#propose');
  await expect(page.locator('#termin')).toHaveJSProperty('open', true);
  await page.click('#next');
  await page.locator('#days button').first().click();
  await page.fill('#hour', '15:30');
  await page.fill('#topic', 'kąty & 20% + ?');
  await page.click('form .cta');
  const message = await page.locator('#message').textContent();
  expect(message).toContain('15:30');
  expect(message).toContain('kąty & 20% + ?');
  expect(message).toContain('Kod ogłoszenia: M04');
  const links = page.locator('.routes a, .thumbbar a:not([href^="tel:"]), .cta-desk');
  await expect(links).toHaveCount(6);
  for (const link of await links.all()) {
    const params = new URL(await link.getAttribute('href') || '').searchParams;
    expect(params.get('text') || params.get('body')).toEqual(message);
  }
  await page.click('#next');
  await expect(page.locator('#draft')).toBeHidden();
  await expect(page.locator('#date')).toHaveValue('');
  await expect(page.locator('.thumbbar a[href^="sms:"]')).not.toHaveAttribute('href', /15%3A30/);
  await page.goto('/korepetycje/?utm_content=invalid#czekolada');
  await expect(page.locator('#czekolada')).toHaveJSProperty('open', true);
  await expect(page.locator('.cta-touch')).not.toHaveAttribute('href', /invalid/);
});

test('individual sharing links support numbered campaigns without tagging puzzles', async ({page}) => {
  await page.goto('/korepetycje/udostepnij/?n=17');
  await expect(page.locator('#post')).toContainText('utm_content=M17');
  await page.selectOption('#channel','olx');
  await expect(page.locator('#post')).toContainText('utm_content=M17&utm_source=olx');
  await page.fill('#code','1000');
  await expect(page.locator('#copy')).toBeHidden();
  await page.fill('#code','9');
  await expect(page.locator('#post')).toContainText('utm_content=M09');
  await page.click('[data-i="3"]');
  await expect(page.locator('#campaign')).toBeHidden();
  await expect(page.locator('#post')).not.toContainText('utm_content');
});


test('tutoring analytics records safe campaign and funnel events, never form text', async ({page, request}) => {
  // Mock the production URL and analytics endpoint, so no real visits are recorded.
  const html = await (await request.get('/korepetycje/')).text();
  const hits = [];
  await page.addInitScript(() => {
    Object.defineProperty(navigator, 'webdriver', {get: () => false});
    // A real random cache buster can contain the sentinel digits 1234 by chance.
    Math.random = () => 0.625;
  });
  await page.route('https://pachulski.dev/**', route => {
    const path = new URL(route.request().url()).pathname;
    return path === '/korepetycje/' ? route.fulfill({contentType:'text/html; charset=utf-8', body:html}) :
      route.fulfill({status:200, body:''});
  });
  await page.route('https://tronk12.goatcounter.com/**', route => {
    hits.push({url: new URL(route.request().url()), headers:route.request().headers()});
    return route.fulfill({status:200, body:''});
  });
  await page.goto('https://pachulski.dev/korepetycje/?utm_content=m04&private=SECRET', {
    referer:'https://m.facebook.com/groups/987?user=SECRET'
  });
  await expect.poll(() => hits.length).toBe(2);
  const landing = hits.find(h=>h.url.searchParams.get('p') === '/korepetycje/');
  expect(landing.url.searchParams.get('r')).toBe('facebook');
  expect(new URLSearchParams(landing.url.searchParams.get('q')).get('utm_campaign')).toBe('tutoring-M04');
  await page.click('#propose');
  await page.click('#next');
  await page.locator('#days button').first().click();
  await page.fill('#hour', '17:00');
  await page.fill('#topic', 'SECRET STUDENT 1234');
  await page.click('form button.cta');
  await expect(page.locator('#message')).toContainText('SECRET STUDENT 1234');
  await page.evaluate(() => document.addEventListener('click', event => {
    if (event.target instanceof Element && event.target.closest('a')) event.preventDefault();
  }, true));
  await page.click('#draft-wa');
  await page.click('#procenty > summary');
  await page.click('#pytania > summary');
  await page.click('#draft-wa');
  await page.locator('#draft-sms').click();
  await expect.poll(() => hits.length).toBe(14);
  expect(hits.map(hit => hit.url.searchParams.get('p')).sort()).toEqual([
    '/korepetycje/','tutoring/visit/M04','tutoring/booking-open/M04','tutoring/booking-start/M04','tutoring/booking-draft/M04',
    'tutoring/contact-intent/M04','tutoring/contact-repeat/M04','tutoring/channel-switch/M04',
    'tutoring/contact-sms-booking/M04','tutoring/booking-contact/M04','tutoring/contact-whatsapp-booking/M04',
    'tutoring/contact-whatsapp-booking/M04','tutoring/example-procenty/M04','tutoring/faq-open/M04'
  ].sort());
  for (const hit of hits) {
    const params = hit.url.searchParams;
    expect([...params.keys()].sort()).toEqual(params.get('p') === '/korepetycje/' ?
      ['p','q','r','rnd','s'] : ['e','p','q','r','rnd','s']);
    expect(params.get('rnd')).toBe('0.625');
    expect(params.get('q')).toBe('?utm_campaign=tutoring-M04&utm_source=facebook');
    expect(hit.url.href).not.toContain('SECRET');
    expect(hit.url.href).not.toContain('1234');
    expect(hit.headers.referer).toBeUndefined();
  }
  await expect(page.locator('#pytania')).not.toContainText(/GoatCounter|statystyk/);
  await expect(page.locator('#kotlin, a[href*="Kotlin"]')).toHaveCount(0);
  await expect(page.locator('footer #analytics-optout')).toBeHidden();
  await page.click('#prywatnosc > summary');
  const optout = page.getByRole('checkbox', {name:'Pomiń moje wizyty w tej przeglądarce'});
  await expect(optout).not.toBeChecked();
  await optout.check();
  await expect(page.locator('#analytics-status')).toBeEmpty();
  await page.reload();
  await page.click('#propose');
  expect(hits).toHaveLength(14);
  await page.click('#prywatnosc > summary');
  await expect(optout).toBeChecked();
  await optout.uncheck();
  await page.reload();
  await expect.poll(() => hits.length).toBe(16);
});

test('privacy shows one clear state on a visit with analytics disabled', async ({page}) => {
  await page.goto('/korepetycje/?analytics=off');
  await page.locator('footer summary').click();
  await expect(page.locator('#analytics-choice')).toBeHidden();
  await expect(page.locator('#analytics-status')).toHaveText('Statystyki są wyłączone dla tej wizyty.');
  await expect(page.locator('main')).not.toContainText(/GoatCounter|Uczę też programowania/);
});

test('the first screen keeps the day picker above the contact bar on a narrow phone', async ({ browser, baseURL }) => {
  const page = await browser.newPage({ viewport: { width: 320, height: 760 }, isMobile: true, hasTouch: true });
  await page.goto(new URL('/korepetycje/?utm_content=M04', baseURL).href);
  await page.evaluate(() => document.fonts.ready);
  const proposal = page.getByRole('button', { name: 'Zaproponuj dzień', exact: true });
  await expect(proposal).toBeVisible();
  const button = await proposal.boundingBox();
  const bar = await page.locator('.thumbbar').boundingBox();
  expect(button.y + button.height).toBeLessThanOrEqual(bar.y);

  await page.getByRole('link', { name: 'Zadania z lekcji' }).click();
  await page.getByRole('link', { name: 'Procenty · klasa 8' }).click();
  await expect(page.locator('#procenty')).toHaveJSProperty('open', true);
  await expect(page.locator('.thumbbar a[href^="sms:"]')).toHaveAttribute('href', /M04/);
  await page.close();
});

test('the mobile preview has one contact area, a complete draft and a way back', async ({page,context}) => {
  await context.grantPermissions(['clipboard-read','clipboard-write']);
  await page.clock.setFixedTime(new Date('2026-12-20T08:13:00Z'));
  await page.goto('/korepetycje/');
  await page.click('#propose');
  await page.click('[data-date="2026-12-23"]');
  await page.fill('#hour','18:02');
  await page.click('#prepare');
  await expect(page.locator('#preview-title')).toBeFocused();
  await expect(page.locator('.thumbbar')).toBeHidden();
  await expect(page.locator('#prepare')).toBeHidden();
  await expect(page.locator('#direct-email')).toBeHidden();
  await expect(page.locator('#message')).toHaveText('Dzień dobry,\nczy możemy umówić się na korepetycje z matematyki w środę 23 grudnia 2026 r. o godz. 18:02?\nPozdrawiam');
  for (const name of ['SMS','WhatsApp','E-mail']) {
    await expect(page.locator('#termin').getByRole('link',{name,exact:true})).toBeVisible();
  }
  for(const width of [320,359,393,768,1280]){
    await page.setViewportSize({width,height:700});
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth &&
      [...document.querySelectorAll('.routes a')].every(a => a.scrollWidth <= a.clientWidth && a.clientHeight >= 44))).toBe(true);
  }
  await page.click('#edit');
  await expect(page.locator('#draft')).toBeHidden();
  await expect(page.locator('#hour')).toHaveValue('18:02');
  await expect(page.locator('#date')).toHaveValue('2026-12-23');
  await expect(page.locator('.cta-desk')).not.toHaveAttribute('href',/18%3A02/);
  await page.click('#extra summary');
  await page.selectOption('#level',{label:'8. klasa'});
  await page.selectOption('#place','online');
  await page.fill('#topic','Trójkąty & kąty + 25%');
  await page.click('#prepare');
  const message = await page.locator('#message').textContent();
  expect(message).toContain('8. klasa');
  expect(message).toContain('online');
  expect(message).toContain('Trójkąty & kąty + 25%');
  await page.click('#copy');
  await expect.poll(()=>page.evaluate(()=>navigator.clipboard.readText())).toBe(message);
  for(const link of await page.locator('.routes a').all()){
    const data=new URL(await link.getAttribute('href')).searchParams;
    expect(data.get('text') || data.get('body')).toEqual(message);
  }
  await page.selectOption('#place','home');
  await expect(page.locator('#draft')).toBeHidden();
  await page.click('#prepare');
  await expect(page.locator('#message')).toContainText('z dojazdem');
  await expect(page.locator('#message')).not.toContainText('online');
  await page.evaluate(()=>window.scrollTo(0,0));
  if (await page.evaluate(()=>matchMedia('(pointer:coarse)').matches)) {
    await expect(page.locator('.thumbbar')).toBeVisible();
    await page.locator('#draft').scrollIntoViewIfNeeded();
    await expect(page.locator('.thumbbar')).toBeHidden();
  }
});

test('analytics distinguishes tagged sources, invalid attempts and edits without collecting fields', async ({page,request})=>{
  const html=await (await request.get('/korepetycje/')).text();
  const hits=[];
  await page.addInitScript(()=>{
    Object.defineProperty(navigator,'webdriver',{get:()=>false});
    Object.defineProperty(navigator,'globalPrivacyControl',{get:()=>location.search.includes('gpc=1')});
  });
  await page.route('https://pachulski.dev/**',r=>r.fulfill({body:html,contentType:'text/html; charset=utf-8'}));
  await page.route('https://tronk12.goatcounter.com/**',r=>{
    hits.push(new URL(r.request().url()).searchParams);
    return r.fulfill({status:200,body:''});
  });
  const base='https://pachulski.dev/korepetycje/';
  for(const q of ['?gpc=1','?analytics=off']){
    await page.goto(base+q);
    await page.click('#propose');
    await page.click('#prepare');
  }
  expect(hits).toEqual([]);
  await page.goto(base+'?utm_source=WhatsApp&utm_content=m19&note=SECRET');
  await page.click('#propose');
  await page.click('#prepare');
  await page.click('#prepare');
  await page.click('#next');
  await page.locator('#days button').first().click();
  await page.fill('#hour','14:09');
  await page.fill('#topic','SECRET');
  await page.click('#extra summary');
  await page.selectOption('#level',{label:'Liceum'});
  await page.click('#prepare');
  await page.click('#edit');
  await page.click('#prepare');
  const expected=['/korepetycje/','visit','booking-open','booking-invalid','booking-start','booking-draft','booking-edit']
    .map(p=>p.startsWith('/')?p:'tutoring/'+p+'/M19').sort();
  await expect.poll(()=>hits.map(p=>p.get('p')).sort()).toEqual(expected);
  for(const p of hits){
    expect(p.get('r')).toBe('whatsapp');
    expect(Number(p.get('s'))).toBeGreaterThan(0);
    expect(new URLSearchParams(p.get('q')).get('utm_source')).toBe('whatsapp');
    expect(decodeURIComponent(p.toString())).not.toMatch(/SECRET|14:09|Liceum/);
  }
  hits.length=0;
  await page.goto(base+'?utm_source=SECRET&utm_content=SECRET',{referer:'https://facebook.com.invalid/SECRET'});
  await expect.poll(()=>hits.length).toBe(2);
  for (const p of hits) {
    expect(p.get('r')).toBe('other');
    expect(p.toString()).not.toContain('SECRET');
  }
});

test('the day picker fits weekdays and dates with enlarged text', async ({page}) => {
  await page.setViewportSize({width: 320, height: 740});
  await page.goto('/korepetycje/');
  await page.locator('#propose').click();
  await page.evaluate(() => document.fonts.ready);
  const days = page.locator('#days button');
  await expect(days).toHaveCount(7);
  for (const size of ['100%', '150%', '200%']) {
    await page.evaluate(size => { document.documentElement.style.fontSize = size; }, size);
    expect(await days.evaluateAll(list => list.every(day => day.clientWidth >= 42 &&
      day.scrollWidth <= day.clientWidth && day.getBoundingClientRect().right <= innerWidth))).toBe(true);
  }
});
