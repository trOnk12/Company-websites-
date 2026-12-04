'use strict';

const { expect, test } = require('@playwright/test');

test('the Polish service demo links an answer to its source and handles a missing fact', async ({ page }) => {
  await page.goto('/automatyzacja/');
  const demo = page.getByRole('region', { name: 'Zapytaj przykładowy salon', exact: true });
  const question = demo.getByRole('searchbox', { name: 'Twoje pytanie' });
  const result = demo.getByRole('status');
  await question.fill('Jaka jest cena zdjęcia hybrydy?');
  await question.press('Enter');
  await expect(result).toContainText('35 zł');
  await expect(result.getByRole('link', { name: 'Cennik' })).toHaveAttribute('href', '#demo-cennik');
  await expect(question).toBeFocused();
  await demo.getByRole('button', { name: 'Czy macie jutro wolny termin?' }).click();
  await expect(result).toContainText('nie ma odpowiedzi');
  await expect(result.getByRole('link')).toHaveCount(0);
});
