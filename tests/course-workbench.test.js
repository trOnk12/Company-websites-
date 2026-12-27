'use strict';

const { test, expect } = require('./fixtures');

test('Ada’s bookmark depends on expiry, invalidation and whose copy we read', async ({ page }) => {
  const path = '/course/backend-ops/11-cache';
  await page.goto(path);
  await page.getByRole('link', { name: 'Run the browser experiment' }).click();
  await expect(page.locator('#experiment')).toHaveValue('11-cache');
  const result = page.locator('#result');
  const runs = [
    ['cache', 'Ada sees: [river]', '9 < 10 is true'],
    ['storage', 'Ada sees: [hill,river]', '10 < 10 is false'],
    ['storage', 'Ada sees: [hill,river]', 'invalidation'],
    ['storage', 'Ben sees: []', 'Only Ada has one']
  ];
  for (const [index, [source, list, reason]] of runs.entries()) {
    await page.locator('#variant').selectOption(String(index));
    await expect(result).toBeEmpty();
    await page.getByRole('button', { name: 'Run experiment' }).click();
    await expect(result).toBeInViewport();
    await expect(result).toContainText('Read from: ' + source);
    await expect(result).toContainText(index < 2 ? 'Saved copy: [river]' : 'Saved copy: none');
    await expect(result).toContainText(list);
    await expect(result).toContainText(reason);
  }
  await page.locator('#lesson').click();
  await expect(page).toHaveURL(path);
  await page.locator('a[href$="still-green/#orders"]').first().click();
  await expect(page).toHaveURL('/labs/still-green/#orders');
});

for (const sample of [
  { course: 'backend-ops', slug: '00-request', first: '200', changed: '404' },
  { course: 'jvm', slug: '00-class-file', first: 'Printed: 8', changed: 'Printed: 9' }
]) {
  test(sample.course + ' lesson opens a working browser exercise and returns', async ({ page }) => {
    const path = '/course/' + sample.course + '/' + sample.slug;
    await page.goto(path);
    await page.getByRole('link', { name: 'Run the browser experiment' }).click();
    await expect(page.locator('#experiment')).toHaveValue(sample.slug);
    const run = page.getByRole('button', { name: 'Run experiment' });
    await run.click();
    await expect(page.locator('#result')).toContainText(sample.first);
    await page.locator('#variant').selectOption('1');
    await run.click();
    await expect(page.locator('#result')).toContainText(sample.changed);
    await page.locator('#lesson').click();
    await expect(page).toHaveURL(new RegExp(path.replaceAll('.', '\\.') + '$'));
  });
}
