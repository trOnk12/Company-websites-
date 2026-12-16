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

test('each offer text includes the phone and copies the same text as WhatsApp', async ({ page, context }) => {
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
    expect(new URL(href).searchParams.get('text')).toBe(post);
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
  await page.fill('#code','1000');
  await expect(page.locator('#copy')).toBeHidden();
  await page.fill('#code','9');
  await expect(page.locator('#post')).toContainText('utm_content=M09');
  await page.click('[data-i="3"]');
  await expect(page.locator('#campaign')).toBeHidden();
  await expect(page.locator('#post')).not.toContainText('utm_content');
});
