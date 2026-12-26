'use strict';

const { test, expect } = require('./fixtures');

test('local menu links reveal the destination without covering it', async ({ page }) => {
  for (const [path, target] of [['/', '#android-accessibility'], ['/automatyzacja/', '#zakres'], ['/automatyzacja/nl/', '#przyklad']]) {
    await page.goto(path);
    await page.locator('.home-menu-trigger').press('Enter');
    await page.locator(`#home-menu a[href="${target}"]`).press('Enter');
    await expect(page.locator('#home-menu')).toBeHidden();
    await expect(page.locator(target)).toBeInViewport();
  }
});

test('a narrow screen keeps the articles visible and closes Menu on a portfolio jump', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 640 });
  await page.goto('/');
  const header = page.getByRole('navigation', { name: 'Sections', exact: true });
  await expect(header.getByRole('link')).toHaveText(['Courses', 'Articles']);
  await header.getByRole('button', { name: 'Menu', exact: true }).press('Enter');
  await header.getByRole('link', { name: 'Portfolio', exact: true }).press('Enter');
  await expect(header.locator('#home-menu')).toBeHidden();
  await expect(page.locator('#work')).toBeInViewport();
});

test('localized service menus identify the language of the articles', async ({ page }) => {
  for (const [path, name] of [['/automatyzacja/', 'Artykuły (EN)'], ['/automatyzacja/nl/', 'Artikelen (EN)']]) {
    await page.goto(path);
    const header = page.getByRole('banner');
    await header.getByRole('button', { name: 'Menu' }).press('Enter');
    const articles = header.getByRole('link', { name, exact: true });
    await expect(articles).toBeVisible();
    await articles.press('Enter');
    await expect(page).toHaveURL(/\/learning\/$/);
  }
});

test('the same sections stay in order and mark the active area on direct visits', async ({ page }) => {
  const wide = page.viewportSize().width >= 896;
  for (const [path, section, current] of [
    ['/course/', 'Courses', 'page'],
    ['/course/android/', 'Courses', 'location'],
    ['/learning/', 'Articles', 'page'],
    ['/learning/mcp-wrong-trip.html', 'Articles', 'location'],
    ['/measured/', 'AI experiments', 'page'],
    ['/measured/006-mcp-preview/', 'AI experiments', 'location'],
  ]) {
    await page.goto(path);
    const header = page.getByRole('navigation', { name: 'Sections', exact: true });
    const primary = ['Courses', 'Articles', 'AI experiments', 'Portfolio', 'Contact'];
    const links = header.getByRole('link');
    await expect(links, path).toHaveText(wide ? primary : primary.slice(0, 2));
    if (!wide) await header.getByRole('button', { name: 'Menu', exact: true }).press('Enter');
    expect((await links.allTextContents()).slice(0, primary.length), path).toEqual(primary);
    await expect(header.getByRole('link', { name: section, exact: true })).toHaveAttribute('aria-current', current);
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
  for (const path of ['/', '/learning/', '/learning/mcp-wrong-trip.html', '/measured/', '/course/',
    '/course/kmp/26-framework-or-xcframework.html', '/course/docker/14-tags-move-digests-dont.html',
    '/course/system-design/18-waiter-deadlines.html', '/korepetycje/udostepnij/']) {
    await page.goto(path);
    await page.evaluate(() => document.fonts.ready);
    expect(await page.evaluate(() => document.documentElement.scrollWidth), path).toBeLessThanOrEqual(320);
  }
});
