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
  await expect(examples.getByText('Klienci zapominają o wizytach.')).toBeVisible();
  await expect(page.locator('a[href*="marka"]')).toHaveCount(0);
  expect((await request.get('/automatyzacja/marka/')).status()).toBe(404);
});

test('Aurora lets a visitor compare one booking and see the changed details locally', async ({ page }) => {
  await page.goto('/automatyzacja/?utm_content=F02');
  await page.getByRole('link', { name: 'Porównaj przed i po' }).click();
  await expect(page).toHaveURL(/\/case-study\/\?utm_content=F02$/);
  await expect(page.getByText('Dzień dobry, są wolne miejsca po pracy?')).toBeVisible();
  const form = page.getByRole('form', { name: 'Przykładowe zapytanie do salonu' });
  await form.getByLabel('Usługa').selectOption({ label: 'Koloryzacja' });
  await form.getByLabel('Dzień').selectOption({ label: 'Sobota' });
  const preview = form.getByRole('button', { name: 'Pokaż podgląd zgłoszenia' });
  await preview.press('Enter');
  await expect(preview).toBeFocused();
  await expect(page.getByRole('status')).toContainText('Koloryzacja · Sobota · Po 16.00');
  await expect(page.getByRole('status')).toContainText('Termin czeka na potwierdzenie');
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
  await expect(button).toBeFocused();
  await expect(status).toContainText('po sprawdzeniu grafiku');
  await expect(message).toContainText('Wymiana oleju');
  await expect(message).toContainText('Škoda Fabia 2016');

  await form.getByLabel('Usługa').selectOption({ label: 'Diagnostyka usterki' });
  await form.getByLabel('Auto').selectOption({ label: 'Podam przez telefon' });
  await button.click();
  await expect(status).toContainText('dopyta o auto');
  await expect(message).toContainText('Diagnostyka usterki');
  await expect(message).toContainText('Do ustalenia w rozmowie');
  await expect(message).not.toContainText('Fabia');
  await page.getByRole('link', { name: 'Zobacz podgląd skrzynki' }).click();
  await expect(page).toHaveURL(/#skrzynka$/);
  await expect(page.locator('#skrzynka')).toBeFocused();
  await page.getByRole('link', { name: 'Porozmawiajmy o Twojej stronie' }).click();
  await expect(page).toHaveURL(/\/automatyzacja\/\?utm_content=F02&analytics=off#kontakt$/);
});

test('the workshop example and video transcript are available without scripts', async ({ browser, request, baseURL }) => {
  const page = await browser.newPage({ javaScriptEnabled: false });
  await page.goto(new URL('/automatyzacja/case-study/warsztat/', baseURL).href);
  await expect(page.getByText('Przykład zgłoszenia:', { exact: false })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Gdzie wpada zgłoszenie?' })).toBeVisible();
  await expect(page.getByText('W demo środa i przykładowy numer są już uzupełnione.', { exact: false })).toBeVisible();
  await expect(page.locator('video')).toHaveAttribute('preload', 'none');
  const video = await request.get('/automatyzacja/case-study/warsztat/zgloszenie.mp4');
  expect(video.ok()).toBe(true);
  expect(video.headers()['content-type']).toBe('video/mp4');
  await page.close();
});
