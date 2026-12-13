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

test('the brand service page shows the A/B evidence and starts the interview by email', async ({ page }) => {
  await page.goto('/automatyzacja/marka/');
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Strona, której nie da się pomylić z szablonem.');
  const evidence = page.getByRole('region', { name: 'Test: zwykłe AI kontra metoda z dowodami' });
  await expect(evidence.getByText('30/100, odrzucona')).toBeVisible();
  await expect(evidence.getByText('100/100, przyjęta')).toHaveCount(2);
  const start = page.getByRole('link', { name: 'Odpowiedz na pytania mailem' });
  await expect(start).toHaveAttribute('href', /^mailto:m\.pachulski94\+wywiad@gmail\.com\?subject=/);
  await expect(page.locator('#kontakt').getByText('m.pachulski94+wywiad@gmail.com')).toBeVisible();
  const example = page.getByRole('img', { name: /Studio Włosów Aurora/ });
  await example.scrollIntoViewIfNeeded();
  await expect(example).toBeVisible();
  await expect.poll(() => example.evaluate(img => img.complete && img.naturalWidth)).toBe(1200);
  await page.getByText('Pytania z wywiadu').click();
  await expect(page.locator('#kontakt ol li')).toHaveCount(12);
});

test('the automation offer links to the brand page', async ({ page }) => {
  await page.goto('/automatyzacja/');
  await page.getByRole('link', { name: 'Marka i strona z dowodami' }).click();
  await expect(page).toHaveURL(/\/automatyzacja\/marka\/$/);
});
