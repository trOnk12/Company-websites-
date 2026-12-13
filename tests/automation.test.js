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
