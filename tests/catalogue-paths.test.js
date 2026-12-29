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
