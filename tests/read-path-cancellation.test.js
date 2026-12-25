'use strict';

const { runInNewContext } = require('node:vm');
const { test, expect } = require('./fixtures');
const { pool } = require('../labs/read-path/experiments');

const start = [
  ['West SQL starts', 2, 'west'],
  ['400 ms, Ada deadline (504)', 1, 'west']
];
const bothLeave = [...start, ['800 ms, Ben deadline (504)', 0, 'west']];
const queued = ['East waits for pool', 0, 'west'];
const returned = ['West returns session', 0, 'free'];
const reuse = [['East SQL starts', 0, 'east'], ['East gets 200', 0, 'free']];
const scenarios = [
  ['Pool, Ben stays', [
    ...start, ['West returns session', 1, 'free'], ['Ben gets 200', 0, 'free'], ...reuse
  ]],
  ['Pool, keep west running', [
    ...bothLeave, queued, ['East gets 503, no SQL', 0, 'west'],
    ['West finishes late', 0, 'west'], returned
  ]],
  ['Pool, cancel west', [
    ...bothLeave, ['Cancel requested', 0, 'west'], ['West stopped (57014)', 0, 'west'],
    queued, ['Rollback done', 0, 'west'], returned, ...reuse
  ]]
];

test('the standalone lesson code keeps the session until west finishes or rolls back', async () => {
  // The lesson and the offline notes print this function without its module.
  const run = runInNewContext('(' + pool.run.toString() + ')');
  for (const [label, expected] of scenarios) {
    const [, args] = pool.variants.find(([name]) => name === label);
    const rows = await run(...args);
    expect(Array.from(rows, Object.values), label).toEqual(expected);
  }
});

test('a learner compares all three pool traces and returns to the original scenario', async ({ page }) => {
  await page.goto('/course/system-design/18-waiter-deadlines.html');
  await page.getByRole('link', { name: 'Run code' }).click();
  const box = page.locator('[data-read-path="pool"]');
  const select = box.getByRole('combobox');
  const run = box.getByRole('button', { name: 'Run scenario' });
  const status = box.locator(':scope > [role="status"]');
  const output = box.locator('[data-output]');
  const progress = () => page.evaluate(() => localStorage.getItem('course:system-design:done'));
  const before = await progress();
  for (const [label, expected] of scenarios) {
    await select.selectOption({ label });
    await expect(output).toBeEmpty();
    await expect(status).toBeEmpty();
    await run.click();
    await expect(status).toHaveText(label + ' completed.');
    await expect(output.locator('th')).toHaveText(['Event', 'Callers', 'Session 1']);
    const rows = await output.locator('tbody tr').evaluateAll(items =>
      items.map(row => Array.from(row.cells, cell => cell.textContent)));
    expect(rows).toEqual(expected.map(row => row.map(String)));
    expect(await output.evaluate(el => el.scrollWidth <= el.clientWidth + 1)).toBe(true);
  }
  const first = page.locator('[data-read-path="waiters"]');
  await first.getByRole('combobox').selectOption({ label: 'Both callers reach one instance' });
  await expect(first.locator('[data-output]')).toBeEmpty();
  await first.getByRole('button', { name: 'Run scenario' }).click();
  await expect(first.locator('th')).toHaveText(['event', 'short', 'long', 'reads']);
  await expect(first.locator('tbody tr').nth(1).locator('td')).toHaveText(
    ['storage replies', '504 timeout', '200 west', '1']);
  await expect(output.locator('tbody tr').last()).toContainText('East gets 200');
  expect(await progress()).toBe(before);
});
