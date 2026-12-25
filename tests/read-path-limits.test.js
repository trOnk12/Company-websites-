'use strict';

const { runInNewContext } = require('node:vm');
const { test, expect } = require('./fixtures');
const { limits } = require('../labs/read-path/experiments');
const path = '/course/system-design/19-map-deadline.html';

test('the exported code predicts both replies at every arrival, including both release boundaries', () => {
  const run = runInNewContext('(' + limits.run.toString() + ')');
  // Fixed schedules calculated from the exercise independently of the model.
  const cases = [
    ['Slow route', 1600, 1250, 1000, 'stop', 504],
    ['Fast route', 1100, 750, 750, 'finish', 200],
    ['Ignore the clock', 1600, 1250, 1250, 'finish', 504],
    ['Slow reply', 1600, 900, 900, 'finish', 504]
  ];
  let count = 0;
  for (const [label, limit, fresh, original, outcome, status] of cases) {
    const [, args] = limits.variants.find(([name]) => name === label);
    const changed = [];
    for (let at = 700; at <= 1350; at += 25) {
      const rows = run(...args.slice(0, -1), at);
      expect(Array.from(rows, Object.values), label + ' at ' + at).toEqual([
        ['Limit (ms)', limit, 1000], ['Free at (ms)', fresh, original],
        ['East', 'finish', outcome], ['Cara', status, status],
        ['Dan', at < fresh ? 503 : 200, at < original ? 503 : 200]
      ]);
      if (rows[4].Fresh !== rows[4].Original) changed.push(at);
      count++;
    }
    expect(changed).toEqual(label === 'Slow route'
      ? [1000, 1025, 1050, 1075, 1100, 1125, 1150, 1175, 1200, 1225] : []);
  }
  expect(count).toBe(108);
  // East finishes at 900 and the gateway receives the answer exactly at 1000.
  expect(run(600, 300, 100, true, 975)[3]).toMatchObject({ Fresh: 504, Original: 504 });
});

test('both 504s survive the hint, the saved diagram and re-opening a completed course', async ({ page }) => {
  await page.goto('/course/system-design/');
  const previous = await page.evaluate(() => {
    const slugs = window.COURSE_INDEX.cur['system-design'].filter(slug => slug !== 'map-deadline');
    localStorage.setItem('course:system-design:done', JSON.stringify(slugs));
    return slugs;
  });
  const done = () => page.evaluate(() => JSON.parse(localStorage.getItem('course:system-design:done')));
  await page.goto('/course/system-design/18-waiter-deadlines.html');
  await page.locator('.pager a[href="19-map-deadline.html"]').click();
  const caps = page.locator('.stepper .caps > li');
  await caps.nth(0).locator('label.next').click();
  const question = caps.nth(1);
  await question.getByRole('button', { name: /Both, since/ }).click();
  await expect(question.getByRole('status')).toContainText('650 ms');
  await expect(caps.nth(2)).toBeHidden();
  await question.getByRole('button', { name: 'Only the original limit' }).click();
  await question.getByRole('button', { name: 'Reveal next step' }).press('Enter');
  await expect(caps.nth(2)).toBeFocused();
  await page.reload();
  await expect(caps.nth(2)).toBeVisible();
  expect(await done()).toEqual(previous);
  await expect(page.locator('.depth-puzzle[open]')).toHaveCount(0);
  const quiz = page.locator('fieldset.quiz');
  await quiz.nth(0).getByText('Both rules', { exact: true }).click();
  await expect(quiz.nth(0)).toContainText('50 ms too early');
  await quiz.nth(0).getByText('Only the original limit', { exact: true }).click();
  await quiz.nth(1).getByText('It stopped checking the clock during the read').click();
  expect(await done()).toEqual(previous);
  await quiz.nth(2).getByText('End Cara’s wait at 1,000 and keep reading for Ben').click();
  await page.reload();
  expect(await done()).toEqual([...previous, 'map-deadline']);
});

test('change Dan’s arrival by keyboard, clear stale results and keep the code and table readable', async ({ page }) => {
  await page.goto(path);
  await page.getByRole('link', { name: 'Run code' }).click();
  const box = page.locator('[data-read-path="limits"]');
  const dial = box.getByRole('slider', { name: /Dan arrives/ });
  const select = box.getByRole('combobox');
  const run = box.getByRole('button', { name: 'Run scenario' });
  const status = box.locator(':scope > [role="status"]');
  const rows = box.locator('tbody tr');
  const check = async (ms, cara, first, second) => {
    await expect(rows).toHaveCount(0);
    await expect(status).toBeEmpty();
    await expect(dial).toHaveAttribute('aria-valuetext', ms + ' ms');
    await expect(box.locator('[data-call]')).toContainText(', ' + ms + ')');
    await run.press('Enter');
    await expect(run).toBeFocused();
    await expect(rows.nth(3).locator('td')).toHaveText(['Cara', cara, cara]);
    await expect(rows.nth(4).locator('td')).toHaveText(['Dan', first, second]);
    await expect(status).toContainText(ms + ' ms');
  };
  await check(1050, '504', '503', '200');
  for (let i = 0; i < 3; i++) await dial.press('ArrowLeft');
  await check(975, '504', '503', '503');
  await dial.press('ArrowRight');
  await check(1000, '504', '503', '200');
  await dial.press('ArrowRight');
  await select.selectOption({ label: 'Slow reply' });
  await check(1025, '504', '200', '200');
  await select.selectOption({ label: 'Ignore the clock' });
  await check(1025, '504', '503', '503');
  await select.selectOption({ label: 'Fast route' });
  await check(1025, '200', '200', '200');
  await select.selectOption({ label: 'Slow route' });
  await dial.press('End');
  await check(1350, '504', '200', '200');
  for (const width of [320, 360]) {
    await page.setViewportSize({ width, height: 740 });
    await page.evaluate(() => document.fonts.ready);
    for (const element of [page.locator('html'), page.locator('.stage'), box.locator('pre.code').first(), box.locator('table')]) {
      expect(await element.evaluate(el => el.scrollWidth <= el.clientWidth + 1)).toBe(true);
    }
  }
});
