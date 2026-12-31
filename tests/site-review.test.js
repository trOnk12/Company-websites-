'use strict';

const { test, expect } = require('./fixtures');

test('local menu links reveal the destination without covering it', async ({ page }) => {
  for (const [path, target] of [['/', '#work'], ['/automatyzacja/', '#zakres'], ['/automatyzacja/nl/', '#przyklad']]) {
    await page.setViewportSize({ width: 360, height: 800 });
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
  await links.getByText('Foundations & testing').click();
  await expect(page.locator('#foundations [data-progress="structures"]')).toBeInViewport();
});

test('older course bookmarks land directly on BLE and testing', async ({page}) => {
  await page.goto('/course/#device');
  await expect(page.locator('#device a[href="ble/"]').first()).toBeInViewport();
  await page.goto('/');
  await page.goto('/course/#group-4');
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

test('Tab leaves the open phone menu with an unobscured link', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 720 });
  for (const route of ['/', '/course/', '/learning/', '/measured/006-mcp-preview/', '/labs/trip-receipts/']) {
    await page.goto(route);
    const menu = page.locator('#home-menu');
    const trigger = page.locator('.home-menu-trigger');
    await trigger.press('Enter');
    await expect(menu).toBeVisible();
    await menu.getByRole('link', { name: 'Contact' }).press('Tab');
    await expect(menu).toBeHidden();
    await expect(page.locator('.primary-links .nav-courses a')).toBeFocused();
    await trigger.press('Enter');
    await page.keyboard.press('Shift+Tab');
    await expect(menu).toBeHidden();
    await expect(page.locator('.site-header .brand')).toBeFocused();
  }
});

test('Back restores course search and the expanded results', async ({ page }) => {
  await page.goto('/course/');
  const search = page.getByRole('searchbox');
  const results = page.locator('.catalog-search li:visible');
  const mcpResults = [
    '../measured/006-mcp-preview/', '../learning/ai-agent-mcp-queue',
    '../labs/trip-receipts/', 'llm/chapter-choose-how-much-to-delegate#lesson-2'
  ];
  const expectMcpResults = () => expect.poll(() =>
    results.locator('a').evaluateAll(nodes => nodes.map(n => n.getAttribute('href')))).toEqual(mcpResults);
  await search.fill('MCP');
  await expectMcpResults();
  await results.first().getByRole('link').click();
  await expect(page).toHaveURL(/\/measured\/006-mcp-preview\/$/);
  await page.goBack();
  await expect(search).toHaveValue('MCP');
  await expectMcpResults();
  await search.fill('KMP');
  await page.locator('.catalog-search summary').click();
  const extra = page.locator('.catalog-search details a').first();
  await extra.click();
  await page.goBack();
  await expect(search).toHaveValue('KMP');
  await expect(extra).toBeVisible();
});

test('all practice labs lead back to the directory', async ({ page }) => {
  const { labs } = require('../scripts/content-map');
  for (const lab of labs) {
    await page.goto('/' + lab.href);
    await expect(page.locator('a[href="../../course/#labs"]').first(), lab.title).toBeVisible();
    await expect(page.locator('.primary-links [aria-current]')).toHaveText('Courses');
  }
});

test.describe('reading with scripts disabled', () => {
  test.use({ javaScriptEnabled: false });
  test('the complete menu stays reachable and progress has a fallback', async ({ page }) => {
    await page.setViewportSize({ width: 320, height: 720 });
    await page.goto('/course/me');
    await expect(page.locator('.primary-links a:visible')).toHaveCount(5);
    await expect(page.getByText('Loading…')).toBeHidden();
    await page.getByRole('link', {name:'browse all courses'}).click();
    await expect(page.locator('#mobile .course-card').first()).toBeVisible();
    await expect(page.locator('#labs a')).toHaveCount(require('../scripts/content-map').labs.length);
    await page.locator('.primary-links .nav-articles a').click();
    const articles = require('../scripts/content-map').articles;
    const listed = await page.locator('#articles .log-entry h3 a').evaluateAll(links => links.map(a => a.getAttribute('href')));
    expect(listed.sort()).toEqual(articles.map(a => a.href.slice('learning/'.length)).sort());
  });
});
