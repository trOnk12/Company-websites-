'use strict';

const { test, expect } = require('./fixtures');
const { groups } = require('../_course/catalog.json');

test.describe('Course exercises without JavaScript', () => {
  test.use({ javaScriptEnabled: false });

  test('the directory opens from the keyboard and goes straight to practice', async ({ page }) => {
    await page.setViewportSize({ width: 320, height: 720 });
    await page.goto('/course/');
    const directory = page.locator('.catalog-exercises');
    await directory.getByText('Course exercises', { exact: true }).press('Enter');
    const ids = await page.locator('.course-card').evaluateAll(cards => cards.map(c => c.dataset.progress));
    const links = await directory.locator('a').evaluateAll(items => items.map(a => a.getAttribute('href')));
    expect(links).toEqual(ids.map(id => id + '/#practice'));
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
    await expect(directory.locator('li').filter({ hasText: 'Testing your tests' })).toContainText('Final project only');
    await directory.locator('a[href="backend-ops/#practice"]').click();
    await expect(page).toHaveURL(/\/course\/backend-ops\/#practice$/);
    await expect(page.locator('#practice')).toBeInViewport();
  });
});

test('search distinguishes an exercise from its lab and opens the final project by course alias', async ({ page }) => {
  await page.goto('/course/');
  const search = page.getByRole('searchbox');
  await search.fill('fast second page');
  const results = page.locator('.catalog-search');
  const exercise = results.locator('[data-kind="Exercise"]');
  await expect(exercise.locator('.small')).toHaveText(/^Exercise · Backend engineering/);
  await expect(exercise.locator('a')).toHaveAttribute('href', 'backend-ops/chapter-reading-production-evidence#lesson-6');
  await expect(results.locator('[data-kind="Lab"] a')).toHaveAttribute('href', '../labs/sql/bookmark-feed-snapshot.html');
  await search.fill('KMP exercises');
  await expect(results.locator('[data-kind="Exercise"] a').first()).toHaveAttribute('href', /^kmp\/chapter-.*#lesson-1$/);
  await search.fill('BLE project');
  const project = results.locator('[data-kind="Project"]');
  await expect(project.locator('.small')).toHaveText(/^Project · Bluetooth Low Energy/);
  await project.locator('a').click();
  await expect(page).toHaveURL(/\/course\/ble\/final-project$/);
});

test('labs use the same paths as their primary lessons', async ({ page }) => {
  const { labs } = require('../scripts/content-map');
  await page.goto('/course/#labs');
  const sections = page.locator('#labs .lab-groups > div');
  const actual = await sections.evaluateAll(nodes => nodes.map(node => ({
    title: node.querySelector('h3').textContent,
    hrefs: Array.from(node.querySelectorAll('a'), a => a.getAttribute('href')),
  })));
  const expected = groups.map(group => ({
    title: group.title,
    hrefs: labs.filter(lab => group.courses.includes(lab.lessons[0].split('/')[1])).map(lab => '../' + lab.href),
  })).filter(group => group.hrefs.length);
  expect(actual).toEqual(expected);
  const local = page.locator('#labs li').filter({ hasText: 'fast second page' });
  await expect(local).toContainText('PostgreSQL 17 and Python 3.10+');
});

test('search understands the practice directory and course names', async ({ page }) => {
  await page.goto('/course/');
  const search = page.getByRole('searchbox');
  const results = page.locator('.catalog-search');
  await search.fill('Practice labs');
  await expect(results.locator('li')).toHaveCount(require('../scripts/content-map').labs.length);
  for (const [query, href] of [
    ['backend labs', '../labs/backend-workbench/'],
    ['testing labs', '../labs/still-green/'],
    ['testing exercises', 'testing/'],
  ]) {
    await search.fill(query);
    await expect(results.locator(`a[href="${href}"]`)).toBeVisible();
  }
  await search.fill('Android exercises');
  const count = require('../_course/android/topics.json').flatMap(ch => ch.lessons).length;
  await expect(results.locator('li')).toHaveCount(count);
  await expect(results.locator('a[href^="android/chapter-"]')).toHaveCount(count);
});

test('Back restores the expanded exercise directory and keyboard position', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto('/course/');
  const search = page.getByRole('searchbox');
  const top = (await search.boundingBox()).y;
  const summary = page.locator('.catalog-exercises summary');
  await summary.press('Enter');
  expect((await search.boundingBox()).y).toBe(top);
  const testing = page.locator('.catalog-exercises a[href="testing/#practice"]');
  await testing.click();
  await expect(page.locator('#practice')).toBeInViewport();
  await page.goBack();
  await expect(testing).toBeFocused();
  await expect(testing).toBeInViewport();
  await summary.press('Enter');
  await search.fill('KMP');
  await page.locator('.catalog-search summary').click();
  const extra = page.locator('.catalog-search details a').first();
  await extra.click();
  await page.goBack();
  await expect(extra).toBeFocused();
  await expect(extra).toBeInViewport();
});

test('module links reveal closed lessons and the whole chapter row is a target', async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto('/course/android/');
  const exercises = page.locator('.course-intro a[href="#practice"]');
  await expect(exercises).toHaveText('Exercises');
  await expect(exercises).toBeInViewport({ratio: 1});
  const plan = page.getByRole('navigation', { name: 'Jump to a module' });
  await expect(plan.locator('a[aria-current="step"]')).toHaveAttribute('href', '#module-1');
  await plan.locator('a[href="#module-3"]').click();
  await expect(page.locator('#module-3 .module-check-link')).toBeInViewport();
  await page.reload();
  await expect(page.locator('#module-3 .module-check-link')).toBeInViewport();
  const heights = await page.locator('#practice-chapters + ol a').evaluateAll(links => links.map(a => a.offsetHeight));
  expect(Math.min(...heights)).toBeGreaterThanOrEqual(44);
  await page.locator('[data-chapter-status]').first().click();
  await expect(page).toHaveURL(/\/course\/android\/chapter-/);
});

test('returning from a lab preserves the query and lets the learner retry after a reload', async ({page}) => {
  await page.setViewportSize({width: 360, height: 800});
  await page.goto('/course/');
  const search = page.getByRole('searchbox');
  const lab = page.locator('.catalog-search [data-kind="Lab"] a').first();
  await search.fill('Practice labs');
  const target = await lab.getAttribute('href');
  expect(target).toMatch(/^\.\.\/labs\//);
  for (let attempt = 0; attempt < 2; attempt++) {
    await lab.press('Enter');
    await expect(page).toHaveURL(url => url.pathname === new URL(target, url.origin + '/course/').pathname);
    await page.goBack();
    await expect(search).toHaveValue('Practice labs');
    await expect(lab).toBeFocused();
    await expect(lab).toBeInViewport();
    if (!attempt) await page.reload();
  }
});
