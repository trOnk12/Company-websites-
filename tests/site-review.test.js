'use strict';

const { test, expect } = require('./fixtures');

test('local menu links reveal the destination without covering it', async ({ page }) => {
  for (const [path, target] of [['/', '#work'], ['/automatyzacja/', '#zakres'], ['/automatyzacja/nl/', '#przyklad']]) {
    await page.goto(path);
    await page.locator('.home-menu-trigger').press('Enter');
    await page.locator(`#home-menu a[href="${target}"]`).press('Enter');
    await expect(page.locator('#home-menu')).toBeHidden();
    await expect(page.locator(target)).toBeInViewport();
  }
});

test('each visible course group has a matching jump link', async ({ page }) => {
  await page.goto('/course/');
  const groups = await page.locator('.catalog-group').evaluateAll(nodes => nodes.map(n => '#' + n.id));
  const links = page.getByRole('navigation', { name: 'Course paths' }).getByRole('link');
  expect(await links.evaluateAll(nodes => nodes.map(n => n.getAttribute('href')))).toEqual(groups);
  await links.getByText('Software testing').click();
  await expect(page.locator('#group-4 a[href="testing/"]').first()).toBeInViewport();
});

test('long technical names and controls fit a narrow screen', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 720 });
  for (const path of ['/course/kmp/26-framework-or-xcframework.html', '/course/docker/14-tags-move-digests-dont.html',
    '/course/system-design/18-waiter-deadlines.html', '/korepetycje/udostepnij/']) {
    await page.goto(path);
    await page.evaluate(() => document.fonts.ready);
    expect(await page.evaluate(() => document.documentElement.scrollWidth), path).toBeLessThanOrEqual(320);
  }
});
