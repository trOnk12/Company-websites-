'use strict';

const { expect, test } = require('@playwright/test');

test('the service switches between a ready inquiry and a draft for missing information', async ({ page }) => {
  await page.goto('/automatyzacja/');
  const demo = page.getByRole('region', { name: 'Od wiadomości do wyceny' });
  const result = demo.getByRole('status');
  await expect(demo.getByText('Wschowa', { exact: true })).toBeVisible();

  const incomplete = demo.getByRole('button', { name: 'Brakuje danych' });
  await incomplete.press('Enter');
  await expect(incomplete).toBeFocused();
  await expect(incomplete).toHaveAttribute('aria-pressed', 'true');
  await expect(demo.getByText('Do uzupełnienia', { exact: true })).toHaveCount(2);
  await expect(result).toContainText('proszę podać miejscowość i metraż');

  await demo.getByRole('button', { name: 'Bez metrażu' }).click();
  await expect(result).toContainText('proszę podać metraż lokalu');
  await expect(result).not.toContainText('miejscowość');
  await expect(demo.getByText('Wschowa', { exact: true })).toBeVisible();
  await demo.getByRole('button', { name: 'Pełne dane' }).click();
  await expect(result).toContainText('Przekaż ekipie do wyceny');
  await expect(demo.getByText('45 m²', { exact: true })).toBeVisible();
  await expect(page.getByRole('banner').getByRole('link', { name: 'Kontakt' })).toHaveAttribute('href', '#kontakt');
});

test.describe('service page without scripts', () => {
  test.use({ javaScriptEnabled: false });

  test('the complete example and direct contact remain readable', async ({ page }) => {
    await page.goto('/automatyzacja/');
    await page.getByRole('link', { name: 'Zobacz, jak to działa' }).click();
    const demo = page.getByRole('region', { name: 'Od wiadomości do wyceny' });
    await expect(demo.getByText('45 m²', { exact: true })).toBeVisible();
    await expect(demo.getByRole('status')).toContainText('Przekaż ekipie do wyceny');
    await expect(demo.getByRole('button', { name: 'Brakuje danych' })).toHaveCount(0);
    await expect(page.locator('#kontakt a[href^="mailto:"]')).toHaveCount(2);
  });
});

test('the service page shows need-based examples and the brand page stays hidden', async ({ page, request }) => {
  await page.goto('/automatyzacja/');
  const examples = page.getByRole('region', { name: 'Co mogę zautomatyzować' });
  await expect(examples.getByRole('heading', { name: 'Obsługa klientów' })).toBeVisible();
  await expect(examples.getByRole('heading', { name: 'Tworzenie treści' })).toBeVisible();
  await expect(examples.locator('.service-examples li')).toHaveCount(6);
  const reminder = examples.getByText('Klienci zapominają o wizytach.');
  await expect(reminder).toBeVisible();
  await reminder.click();
  await expect(examples.getByText(/Bez adresu gościa/)).toBeVisible();
  await expect(page.locator('a[href*="marka"]')).toHaveCount(0);
  expect((await request.get('/automatyzacja/marka/')).status()).toBe(404);
});

test('Aurora lets a visitor compare one booking and see the changed details locally', async ({ page }) => {
  await page.goto('/automatyzacja/?utm_content=F02');
  await page.getByRole('link', { name: 'Porównaj przed i po' }).click();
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
  await page.getByRole('link', { name: 'Porozmawiajmy o Twojej stronie' }).click();
  await expect(page).toHaveURL(/\/automatyzacja\/\?utm_content=F02#kontakt$/);
});

test('the workshop shows both sides of a request and preserves the campaign', async ({ page }) => {
  await page.goto('/automatyzacja/?utm_content=F02&analytics=off');
  await page.getByRole('link', { name: 'Zobacz projekt warsztatu' }).click();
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
  await page.getByRole('link', { name: 'Porozmawiajmy o Twojej stronie' }).click();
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

test('the local cover, screenshots and links work at narrow and wide sizes', async ({page}) => {
  await page.goto('/automatyzacja/');
  await page.evaluate(() => document.fonts.ready);
  await expect(page.getByRole('heading', { name: 'Strony WWW dla małych firm' })).toBeVisible();
  await expect(page.locator('#przycisk img')).toHaveCount(2);
  expect(await page.locator('#przycisk img').evaluateAll(imgs => imgs.every(i=>i.naturalWidth===320))).toBe(true);
  await expect(page.locator('footer')).not.toContainText(/Wyłącz pomiar usług dla firm/);
  for (const width of [320,360,412,768,1024,1440]) {
    await page.setViewportSize({width,height:760});
    const edge = await page.evaluate(() => {
      const title=document.querySelector('.cover-art h1').getBoundingClientRect();
      const month=document.querySelector('.paper-month').getBoundingClientRect();
      return {margin:month.left-title.right, overflow:document.documentElement.scrollWidth-innerWidth};
    });
    expect(edge.overflow).toBeLessThanOrEqual(0);
    expect(edge.margin).toBeGreaterThanOrEqual(0);
  }
  await page.locator('#przycisk summary').click();
  await expect(page.locator('#przycisk details')).toContainText('691 px');
  await expect(page.locator('#przycisk a')).toHaveAttribute('href','../korepetycje/?analytics=off');
});

test('all three projects have direct menu destinations', async ({page}) => {
  await page.goto('/automatyzacja/');
  await page.getByRole('button',{name:'Menu'}).click();
  const nav = page.getByRole('banner');
  await expect(nav.getByText('Korepetycje · przed i po')).toHaveAttribute('href',/automatyzacja\/#przycisk$/);
  await expect(nav.getByText('Salon Aurora')).toHaveAttribute('href',/case-study\/$/);
  await nav.getByText('Warsztat Podnośnik').click();
  await page.getByRole('button',{name:'Menu'}).click();
  await expect(nav.locator('a[aria-current="page"]')).toHaveText('Warsztat Podnośnik');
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
