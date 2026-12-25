'use strict';

const { test, expect } = require('./fixtures');
const examples = require('../labs/read-path/experiments');

async function runExample(key, label) {
  const { run, variants } = examples[key];
  const selected = variants.find(([name]) => name === label);
  expect(selected).toBeDefined();
  return run(...selected[1]);
}

test('read-path model distinguishes idle workers from equal outstanding counts', async () => {
  const faster = await runExample('routing', 'Fewest outstanding requests');
  const tied = await runExample('routing', 'Equal counts, unequal work');
  expect(faster[2]).toMatchObject({ worker: 'B', start: 10, waiting: 0 });
  expect(tied[2]).toMatchObject({ worker: 'A', start: 100, waiting: 90 });
});

test('read-path model removes a failed shared read before the next request', async () => {
  const cleaned = await runExample('coalescing', 'Shared west read fails');
  const stuck = await runExample('coalescing', 'Keep the failed promise');
  expect(cleaned[0]).toEqual(stuck[0]);
  expect(cleaned[1]).toMatchObject({ westCalls: 2, replies: 'west map' });
  expect(stuck[1]).toMatchObject({ westCalls: 1, replies: 'unavailable' });
});

test('read-path model frees a missing probe slot and admits the next trial at its boundary', async () => {
  const rows = await runExample('breaker', 'Missing reply with a probe deadline');
  expect(rows.slice(-5)).toEqual([
    { time: 130, event: 'probe deadline', state: 'open', decision: 'failure' },
    { time: 229, event: 'before new trial', state: 'open', decision: 'refuse' },
    { time: 230, event: 'new trial', state: 'probing', decision: 'call' },
    { time: 235, event: 'reply', state: 'closed', decision: 'success' },
    { time: 236, event: 'after recovery', state: 'closed', decision: 'call' }
  ]);
});

test('read-path model lets storage finish after both callers leave, then starts fresh', async () => {
  const rows = await runExample('waiters', 'Both deadlines expire on one instance');
  expect(rows).toEqual([
    { event: 'deadline', short: '504 timeout', long: 'waiting', reads: 1, pending: 1 },
    { event: 'Ben deadline', short: '504 timeout', long: '504 timeout', reads: 1, pending: 1 },
    { event: 'storage replies', short: '504 timeout', long: '504 timeout', reads: 1, pending: 0 },
    { event: 'later lookup: 200 west', short: 'finished', long: 'finished', reads: 2, pending: 0 }
  ]);
});

test('a learner makes a prediction, gets a hint, then reveals the next event', async ({ page }) => {
  await page.goto('/course/system-design/00-promise.html');
  const figure = page.locator('.stepper');
  const caps = figure.locator('.caps > li');
  await caps.nth(0).locator('label.next').click();
  const prediction = caps.nth(1).locator('.diagram-prediction');
  await prediction.getByRole('button', { name: 'Two requests for B12', exact: true }).click();
  await expect(prediction.getByRole('status')).toContainText('A tap asks');
  await expect(caps.nth(2)).toBeHidden();
  await prediction.getByRole('button', { name: 'Two current bookings for B12', exact: true }).click();
  await caps.nth(1).getByRole('button', { name: 'Reveal next step' }).press('Enter');
  await expect(caps.nth(2)).toBeFocused();
  await expect(caps.nth(2)).toContainText('Ada');
  const reopened = await page.context().newPage();
  await reopened.goto('/course/system-design/00-promise.html');
  await expect(reopened.locator('.caps > li').nth(2)).toBeVisible();
  expect(await reopened.evaluate(() => JSON.parse(localStorage.getItem('course:system-design:done') || '[]'))).toEqual([]);
  await reopened.close();
});

for (const sample of [
  { slug: '15-routing', option: 'Fewest outstanding requests', row: ['3','B','10','10','20','0'] },
  { slug: '15-routing', option: 'Equal counts, unequal work', row: ['3','A','10','100','110','90'] },
  { slug: '16-coalescing', option: 'Shared west read fails', row: ['burst','1','1','unavailable, unavailable, east map'] },
  { slug: '16-coalescing', option: 'Keep the failed promise', row: ['later read','1','1','unavailable'] },
  { slug: '17-circuit-breaker', option: 'Recovery probe fails', row: ['116','next','open','refuse'] },
  { slug: '17-circuit-breaker', option: 'Missing reply with a probe deadline', row: ['230','new trial','probing','call'] },
  { slug: '18-waiter-deadlines', option: 'One caller on each instance', row: ['storage replies','504 timeout','200 west','2'] },
  { slug: '18-waiter-deadlines', option: 'Both deadlines expire on one instance', row: ['Ben deadline','504 timeout','504 timeout','1','1'] }
]) {
  test(sample.slug + ' shows the outcome for ' + sample.option, async ({ page }) => {
    await page.goto('/course/system-design/' + sample.slug + '.html');
    await page.getByRole('link', { name: 'Run code' }).click();
    const box = page.locator(sample.slug === '18-waiter-deadlines' ? '[data-read-path="waiters"]' : '[data-read-path]');
    await box.getByRole('combobox').selectOption({ label: sample.option });
    await box.getByRole('button', { name: 'Run scenario' }).click();
    await expect(box.locator(':scope > [role="status"]')).toContainText(sample.option);
    expect(await box.locator('tbody tr').evaluateAll(rows =>
      rows.map(row => Array.from(row.cells, c => c.textContent)))).toContainEqual(sample.row);
  });
}

test('finishing the first puzzle resumes at demand after leaving the course', async ({ page }) => {
  await page.goto('/course/system-design/');
  await page.getByRole('link', { name: 'Start learning' }).click();
  await expect(page).toHaveURL(/00-promise\.html$/);
  for (const q of await page.locator('fieldset.quiz').all()) {
    const id = await q.locator('input[data-ok]').getAttribute('id');
    await q.locator('label[for="' + id + '"]').click();
  }
  const next = page.locator('.pager a.primary');
  await expect(next).not.toHaveClass(/locked/);
  await next.click();
  await expect(page).toHaveURL(/01-demand\.html$/);
  const freshTab = await page.context().newPage();
  await freshTab.goto('/course/system-design/');
  await freshTab.locator('[data-resume="system-design"]').click();
  await expect(freshTab).toHaveURL(/01-demand\.html$/);
  await freshTab.close();
});
