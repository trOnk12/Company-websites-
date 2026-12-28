'use strict';

const { test, expect } = require('./fixtures');
const base = '/course/backend-ops/chapter-reading-production-evidence';
const guide = '/labs/sql/bookmark-feed-snapshot.html';

test('bookmark export distinguishes exact rows from full pages and preserves earlier progress', async ({page}) => {
  await page.emulateMedia({reducedMotion:'reduce'});
  await page.goto(base+'#lesson-5');
  const previous = page.locator('section[aria-labelledby="lesson-5"] input');
  await previous.check();
  await page.goto(base+'#lesson-6');
  const lesson = page.locator('section[aria-labelledby="lesson-6"]');
  await expect(lesson.getByRole('checkbox')).not.toBeChecked();
  await lesson.getByText('Check your reasoning', {exact:true}).click();
  await expect(lesson.getByText(/Four distinct IDs|four different IDs/)).toBeVisible();
  await lesson.getByRole('checkbox').check();
  await lesson.getByRole('link',{name:'PostgreSQL export lab'}).click();
  await expect(page).toHaveURL(guide);
  const evidenceLink = page.getByRole('link',{name:'recorded PostgreSQL runs'});
  const evidence = await page.request.get(new URL(await evidenceLink.getAttribute('href'), page.url()).href);
  expect(evidence.ok()).toBeTruthy();
  const output = await evidence.text();
  expect(output).toContain('got [4, 3, 5, 4]');
  expect(output).toContain('got [4, 3, 2, 5]');
  expect(output).toContain('newer_commit_seen_between_pages');
  expect(output).toContain('live_second_page_differed');
  await page.getByRole('link',{name:'Return to the bookmark export lesson'}).click();
  await expect(page).toHaveURL(base+'#lesson-6');
  await expect(previous).toBeChecked();
  await expect(lesson.getByRole('checkbox')).toBeChecked();
});

test('direct bookmark guide works without scripts on a narrow phone', async ({browser, baseURL}) => {
  const page = await browser.newPage({baseURL, javaScriptEnabled:false, viewport:{width:320,height:640}});
  try {
    await page.goto(guide);
    await expect(page.getByRole('heading',{name:'Predict both pages'})).toBeVisible();
    await page.getByText('Compare the four exports',{exact:true}).click();
    await expect(page.getByText(/The export is D=40, C=30, B=25, E=15/)).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
    await expect(page.getByRole('link',{name:'All practice labs'})).toHaveAttribute('href','../../course/#labs');
  } finally { await page.close(); }
});
