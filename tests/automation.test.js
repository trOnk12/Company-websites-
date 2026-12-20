'use strict';

const { expect, test } = require('@playwright/test');

test('the review compares both outcomes and links to the actual report', async ({page,request}) => {
  await page.goto('/automatyzacja/');
  await expect(page.getByRole('heading', { level: 1 })).toContainText('Budujesz z AI?');
  await expect(page.locator('.fee')).toContainText('249 zł');
  const before = page.locator('#book-test');
  const after = page.locator('#book-fix');
  const status = page.locator('#outcome');
  await expect(before).toHaveAttribute('aria-pressed','true');
  await expect(page.locator('#owner')).toHaveText('Bartek');
  await expect(status).toContainText('Dwa potwierdzenia');
  await after.press('Enter');
  await expect(after).toBeFocused();
  await expect(before).toHaveAttribute('aria-pressed','false');
  await expect(after).toHaveAttribute('aria-pressed','true');
  await expect(status).toContainText('Jedno potwierdzenie');
  await expect(page.locator('#owner')).toHaveText('Ania');
  await expect(page.locator('#bartek')).toHaveText('Termin zajęty');
  await before.click();
  await expect(page.locator('#bartek')).toHaveText('Potwierdzono');
  await expect(page.locator('#owner')).toHaveText('Bartek');
  await page.locator('.example summary').click();
  await expect(page.locator('.example details')).toContainText('100 ze 100 prób');
  const pdf = await request.get('/automatyzacja/przeglad-rezerwacji.pdf');
  expect(pdf.ok()).toBe(true);
  expect((await pdf.body()).subarray(0,5).toString()).toBe('%PDF-');
  const social = await request.get('/automatyzacja/przeglad.png');
  expect(social.ok()).toBe(true);
  const bytes = await social.body();
  expect([bytes.readUInt32BE(16), bytes.readUInt32BE(20)]).toEqual([1200,630]);
  expect((await request.get('/automatyzacja/marka/')).status()).toBe(404);
});

test('the review still explains both outcomes and provides contact without scripts', async ({ browser, baseURL }) => {
  const page = await browser.newPage({ javaScriptEnabled: false });
  await page.goto(new URL('/automatyzacja/', baseURL).href);
  await expect(page.locator('#booking-controls')).toBeHidden();
  await expect(page.locator('#static-outcome')).toContainText('Po poprawce termin ma Ania');
  await expect(page.locator('#copy-tools')).toBeHidden();
  const link = page.getByRole('link',{name:'Napisz e-mail'});
  const target = new URL(await link.getAttribute('href'));
  expect(target.protocol).toBe('mailto:');
  expect(target.pathname).toBe(await page.locator('#address').textContent());
  expect(target.searchParams.get('body')).toContain('Chcę sprawdzić');
  await page.close();
});

test('the service menu keeps campaign and privacy flags on the same page', async ({page}) => {
  await page.goto('/automatyzacja/?utm_content=F71&analytics=off');
  const nav = page.getByRole('banner');
  await nav.getByRole('button',{name:'Menu'}).click();
  await expect(nav.getByText('Przykład z rezerwacją')).toHaveAttribute('href','#przyklad');
  await expect(nav.locator('a[href*="case-study"]')).toHaveCount(0);
  await nav.getByText('Zakres i cena').click();
  await expect(page).toHaveURL(/utm_content=F71&analytics=off#zakres$/);
  for (const path of ['/automatyzacja/case-study/', '/automatyzacja/case-study/warsztat/']) {
    await page.goto(path);
    await expect(page.locator('meta[name=robots]')).toHaveAttribute('content','noindex,follow');
  }
});

test('the receipts, contact and simulation fit phone and desktop screens', async ({page}) => {
  await page.goto('/automatyzacja/');
  await page.evaluate(() => document.fonts.ready);
  for (const width of [320,360,390,412,768,834,1024,1440]) {
    await page.setViewportSize({width,height:760});
    const layout = await page.evaluate(() => {
      const [a,b]=Array.from(document.querySelectorAll('.slot b'), tag=>tag.getBoundingClientRect());
      const buttons = Array.from(document.querySelectorAll('.review button,.review-actions a'));
      return {margin:b.left-a.right, left:a.left, right:b.right, overflow:document.documentElement.scrollWidth-innerWidth,
        targets:buttons.filter(x=>x.offsetWidth).every(x=>x.offsetHeight>=44)};
    });
    expect(layout.overflow).toBeLessThanOrEqual(0);
    expect(layout.margin).toBeGreaterThan(0);
    expect(layout.left).toBeGreaterThan(0);
    expect(layout.right).toBeLessThan(width);
    expect(layout.targets).toBe(true);
  }
});

test('Aurora lets a visitor compare one booking and see the changed details locally', async ({ page }) => {
  await page.goto('/automatyzacja/case-study/?utm_content=F02');
  await expect(page).toHaveURL(/\/case-study\/\?utm_content=F02$/);
  await expect(page.getByText('Dzień dobry, są wolne miejsca po pracy?')).toBeVisible();
  const form = page.getByRole('form', { name: 'Przykładowe zapytanie do salonu' });
  const check = form.getByRole('button', { name: 'Sprawdź, co odpisze salon' });
  await check.click();
  await expect(page.getByRole('status')).toContainText('we wtorek od 17.00 do 18.00');
  await form.getByLabel('Usługa').selectOption({ label: 'Koloryzacja' });
  await expect(page.getByRole('status')).not.toContainText('17.00');
  await check.click();
  await expect(page.getByRole('status')).toContainText('w czwartek od 17.00 do 19.00');
  await expect(page.getByRole('status')).toContainText('tylko 60 min');
  await form.getByLabel('Dzień').selectOption({ label: 'Sobota' });
  await check.press('Enter');
  await expect(check).toBeFocused();
  await expect(page.getByRole('status')).toContainText('Koloryzacja · Sobota · Po 16.00');
  await expect(page.getByRole('status')).toContainText('Termin czeka na potwierdzenie');
  await expect(page.getByRole('status')).toContainText('w przyszłym tygodniu w czwartek');
  await form.getByLabel('Dzień').selectOption({ label: 'Czwartek' });
  await expect(page.getByRole('status')).not.toContainText('Sobota');
  await page.getByRole('link', { name: 'Zapytaj o przegląd aplikacji' }).click();
  await expect(page).toHaveURL(/\/automatyzacja\/\?utm_content=F02#kontakt$/);
});

test('the workshop shows both sides of a request and preserves the campaign', async ({ page }) => {
  await page.goto('/automatyzacja/case-study/warsztat/?utm_content=F02&analytics=off');
  await expect(page).toHaveURL(/\/case-study\/warsztat\/\?utm_content=F02&analytics=off$/);
  await expect(page.getByRole('heading', { name: 'Warsztat Podnośnik' })).toBeVisible();

  const form = page.getByRole('form', { name: 'Przykładowe zgłoszenie serwisowe' });
  const button = form.getByRole('button', { name: 'Pokaż, co dostanie warsztat' });
  const status = page.locator('#workshop-status');
  const message = page.locator('#workshop-message');
  await expect(message).toBeHidden();
  await button.press('Enter');
  await expect(page.locator('#skrzynka')).toBeFocused();
  await expect(status).toContainText('po sprawdzeniu grafiku');
  await expect(message).toContainText('Wymiana oleju');
  await expect(message).toContainText('Škoda Fabia 2016');

  await expect(message).toContainText('Brakuje 15 min');
  await expect(message).toContainText('w czwartek o 16.15');
  await expect(page.locator('#workshop-reply')).toBeInViewport();
  await page.getByRole('link', {name:'Zmień zgłoszenie'}).click();
  await expect(form.getByLabel('Usługa')).toBeFocused();
  await form.getByLabel('Kiedy możesz przyjechać?').selectOption('thu');
  await expect(message).toBeHidden();
  await button.click();
  await expect(message).toContainText('Jest wystarczająco dużo czasu');
  await form.getByLabel('Usługa').selectOption({ label: 'Diagnostyka usterki' });
  await button.click();
  await expect(message).toContainText('w piątek o 16.30');
  await form.getByLabel('Auto').selectOption({ label: 'Podam przez telefon' });
  await button.click();
  await expect(status).toContainText('dopyta o auto');
  await expect(message).toContainText('Diagnostyka usterki');
  await expect(message).toContainText('Auto do ustalenia w rozmowie');
  await expect(message).not.toContainText('Fabia');
  await expect(message).not.toContainText('16.30');
  await expect(message).toContainText('Jaki to model i rocznik?');
  await expect(page.locator('#skrzynka')).toBeFocused();
  await page.getByRole('link', { name: 'Zapytaj o przegląd aplikacji' }).click();
  await expect(page).toHaveURL(/\/automatyzacja\/\?utm_content=F02&analytics=off#kontakt$/);
});

test('the workshop example and video transcript are available without scripts', async ({ browser, request, baseURL }) => {
  const page = await browser.newPage({ javaScriptEnabled: false });
  await page.goto(new URL('/automatyzacja/case-study/warsztat/', baseURL).href);
  await expect(page.getByText('Przykład zgłoszenia:', { exact: false })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Gdzie trafia zgłoszenie?' })).toBeVisible();
  await page.getByText('Przeczytaj opis nagrania').click();
  await expect(page.getByText('Mechanik proponuje czwartek o 16.15.', { exact: false })).toBeVisible();
  await expect(page.locator('video')).toHaveAttribute('preload', 'none');
  const video = await request.get('/automatyzacja/case-study/warsztat/zgloszenie.mp4');
  expect(video.ok()).toBe(true);
  expect(video.headers()['content-type']).toBe('video/mp4');
  await page.close();
});

test('each fictional inquiry yields a fitting time or asks for the missing car', async ({page}) => {
  // Check every combination against a fixed set of expected responses.
  const posted = [];
  page.on('request', req => { if(req.method() !== 'GET') posted.push(req.method()); });
  await page.goto('/automatyzacja/case-study/warsztat/');
  const garage = await page.locator('#workshop-form').evaluate(form => {
    const replies=[];
    for (const service of ['oil','diagnostics']) for(const car of ['fabia','unknown']) for(const day of ['wed','thu','fri']) {
      for (const [k,v] of Object.entries({service,car,day})) form.elements.namedItem(k).value=v;
      form.dispatchEvent(new Event('change'));
      form.requestSubmit();
      replies.push(document.getElementById('workshop-reply').textContent);
    }
    return replies;
  });
  const ask = '„Jaki to model i rocznik? Sprawdzę, ile czasu potrzebujemy.”';
  const thu = '„Czy pasuje w czwartek o 16.15?”';
  const fri = '„Czy pasuje w piątek o 16.30?”';
  expect(garage).toEqual([thu,thu,fri,ask,ask,ask,fri,fri,fri,ask,ask,ask]);
  await page.goto('/automatyzacja/case-study/');
  const salon = await page.locator('#aurora-preview').evaluate(form => {
    const replies=[];
    for (const service of form.elements.service.options) for (const day of form.elements.day.options) for (const time of form.elements.time.options) {
      service.selected = day.selected = time.selected = true;
      form.dispatchEvent(new Event('change'));
      form.requestSubmit();
      replies.push(document.querySelector('#aurora-result strong').textContent);
    }
    return replies;
  });
  expect(salon).toHaveLength(27);
  const daySlots = [
    ['we wtorek','17.00','10.00','13.00'],['w czwartek','17.00','9.00','12.00'],
    ['w sobotę',null,'9.00','13.00'],
  ];
  for (const [i,reply] of salon.entries()) {
    const t = i % 3, d = Math.floor(i/3)%3, minutes = [60,120,30][Math.floor(i/9)];
    const alternative = d === 2 ? t === 0 || (t === 2 && minutes === 120) : d === 0 && minutes === 120;
    const slot = alternative ? daySlots[minutes === 120 ? 1 : 0] : daySlots[d];
    expect(reply).toContain(slot[0] + ' od ' + slot[t+1]);
    expect(reply.includes('przyszłym tygodniu')).toBe(d===2 && alternative);
    const [start,end] = reply.match(/\d+\.\d+/g).map(h=>Number(h.split('.')[0])*60+Number(h.split('.')[1]));
    expect(end-start).toBe(minutes);
  }
  expect(posted).toEqual([]);
});

test('the Dutch review works across the language switch', async ({page}) => {
  await page.goto('/automatyzacja/?utm_content=F74&analytics=off&private=discard');
  await page.getByRole('link', {name:'Nederlands',exact:true}).click();
  await expect(page).toHaveURL(/\/nl\/\?utm_content=F74&analytics=off$/);
  await expect(page.locator('html')).toHaveAttribute('lang','nl');
  await expect(page.locator('#outcome')).toContainText('Twee bevestigingen');
  await page.locator('#book-fix').click();
  await expect(page.locator('#bartek')).toHaveText('Volgeboekt');
  await expect(page.locator('#outcome')).toContainText('Eén bevestiging');
  const contact = new URL(await page.locator('#kontakt a[href^="mailto:"]').getAttribute('href'));
  expect(contact.searchParams.get('body')).toContain('Ik bouw');
  await page.getByRole('link', {name:'Polski',exact:true}).click();
  await expect(page).toHaveURL(/automatyzacja\/\?utm_content=F74&analytics=off$/);
});
