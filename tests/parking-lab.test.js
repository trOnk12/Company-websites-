'use strict';

const { test, expect } = require('./fixtures');

test.beforeEach(async ({ page }) => {
  await page.goto('/labs/parking-design/');
});

test('the last-space race reports claims from the two database connections', async ({ page }) => {
  const run = page.getByRole('button', { name: 'Run both requests' });
  const output = page.locator('#race-output');
  await run.click();
  await expect(output).toHaveText('Ada: confirmed\nBen: lot full\nCommitted state: 0 free · Claims: Ada');
  await page.getByLabel('First request').selectOption('Ben');
  await run.click();
  await expect(output).toHaveText('Ben: confirmed\nAda: lot full\nCommitted state: 0 free · Claims: Ben');
  await page.getByLabel('Available spaces').selectOption('2');
  await run.click();
  await expect(output).toHaveText('Ben: confirmed\nAda: confirmed\nCommitted state: 0 free · Claims: Ada, Ben');
});

test('a lost reply, new identity and aborted first attempt produce distinct outcomes', async ({ page }) => {
  const run = page.getByRole('button', { name: 'Run retry' });
  const output = page.locator('#retry-output');
  await run.click();
  await expect(output).toContainText('Retry: replayed the existing claim\nCommitted state: 1 free · Claims: Ada-1');
  await page.getByLabel('Retry with').selectOption('new');
  await run.click();
  await expect(output).toContainText('Retry: confirmed\nCommitted state: 0 free · Claims: Ada-1, Ada-2');
  await page.getByLabel('Lose the reply').selectOption('before');
  await run.click();
  await expect(output).toContainText('First call: aborted before commit');
  await expect(output).toContainText('Retry: confirmed\nCommitted state: 1 free · Claims: Ada-2');
});

test('each isolation schedule finishes and can be restarted', async ({ page }) => {
  const next = page.getByRole('button', { name: 'Next event' });
  const trace = page.locator('#trace');
  for (const [schedule, verdict] of [
    ['commit', 'Ada owns the only claim'],
    ['rollback', 'Ben owns the only claim'],
    ['repeatable', 'zero on duty'],
    ['serial', 'one on duty'],
  ]) {
    await page.getByRole('combobox', { name: 'Experiment' }).selectOption(schedule);
    await expect(trace).toContainText('Event 1 of 5');
    for (let i = 0; i < 4; i++) await next.click();
    await expect(trace).toContainText(verdict);
    await expect(next).toBeDisabled();
    await page.getByRole('button', { name: 'Start over' }).click();
    await expect(trace).toContainText('Event 1 of 5');
  }
});

test('queue backlog, drops and the design review are available on site', async ({ page }) => {
  const simulate = page.getByRole('button', { name: 'Simulate two minutes' });
  const output = page.locator('#queue-output');
  await simulate.click();
  await expect(output).toHaveText('After peak: 1200 waiting, 0 dropped in total.\nAfter recovery: 0 waiting, 0 dropped in total.');
  await page.getByLabel('Queue limit').fill('300');
  await page.getByLabel('Recovery arrivals/s').fill('100');
  await simulate.click();
  await expect(output).toHaveText('After peak: 300 waiting, 900 dropped in total.\nAfter recovery: 300 waiting, 900 dropped in total.');
  await page.getByRole('link', { name: 'Design review', exact: true }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Three system design reviews');
  await page.getByRole('link', { name: 'Reservation lab', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Run both requests' })).toBeVisible();
});

test('the parking display fences the previous writer in either arrival order', async ({ page }) => {
  await page.goto('/labs/parking-design/cases.html#a-paused-worker-publishes-an-old-parking-count');
  const drill = page.locator('#a-paused-worker-publishes-an-old-parking-count');
  for (const first of ['A', 'B']) {
    await drill.getByLabel('First write after handoff').selectOption(first);
    for (const rule of ['ordinary', 'guarded']) {
      await drill.getByLabel('Write rule').selectOption(rule);
      await drill.getByRole('button', { name: 'Replay the handoff' }).click();
      const trace = drill.locator('output');
      const expected = rule === 'ordinary' && first === 'B' ? 'open' : 'full';
      await expect(trace).toHaveText(new RegExp('display = ' + expected + '$'));
      await expect(trace).toContainText(rule === 'guarded' ? 'A (generation 1): 0 rows changed' : 'A (generation 1): 1 row changed');
    }
  }
});

test('both replies agree with the stored owner only under the correct rule or serial access', async ({page}) => {
  const form = page.locator('#check-replies');
  const output = page.locator('#reply-trace');
  for (const order of ['ABAB','ABBA','AABB','BAAB','BABA','BBAA']) {
    await form.locator('[name=order]').selectOption(order);
    for (const policy of ['blind','ignore','check']) {
      const serial = ['AABB','BBAA'].includes(order);
      const winner = order[serial ? 0 : policy === 'blind' ? 3 : 2] === 'A' ? 'Ada' : 'Ben';
      await form.locator('[name=policy]').selectOption(policy);
      await form.locator('button').click();
      await expect(output).toContainText('Saved owner: ' + winner);
      await expect(output).toContainText(serial || policy === 'check' ? 'The replies match' : 'Two drivers');
      if (!serial && policy !== 'blind') await expect(output).toContainText('changes 0 rows');
    }
  }
});

test('a late cancellation must spare the new ticket even when the buyer is unchanged', async ({ page }) => {
  const lab = page.locator('#late-cancel');
  await lab.getByText('Compare the six runs').click();
  await expect(lab.getByText(/Ben’s name protects/)).toBeVisible();
  const script = await page.request.get('/labs/parking-design/late_cancel.py');
  expect(script.ok()).toBeTruthy();
  expect(await script.text()).toContain('def run(path, rule, crash, buyer)');
  const key = 'course:system-design:done';
  const saved = ['00-promise', '03-conditional-write'];
  await page.evaluate(([k, v]) => localStorage.setItem(k, JSON.stringify(v)), [key, saved]);
  await lab.getByRole('link', { name: 'editable SQL exercise' }).click();
  const section = page.locator('#go-deeper-why-did-ada-lose-her-new-ticket');
  const sql = section.locator('[data-sql-exercise]');
  const run = sql.getByRole('button', { name: 'Run SQL' });
  const result = sql.locator('[data-output] table');
  const editor = sql.getByRole('textbox');
  const surviving = ['42', 'Friday', 'B12', '43', 'Saturday', 'B12'];
  await run.click();
  await expect(result.first().getByRole('cell')).toHaveText(['42']);
  await expect(result.last().getByRole('cell')).toHaveText(['43', 'Saturday', 'B12']);
  await sql.getByRole('button', { name: 'Edit SQL' }).click();
  const original = await editor.inputValue();
  await editor.fill(original.replace("42, 'Friday', 'B12', 'Ada'", "42, 'Friday', 'B12', 'Ben'"));
  await run.click();
  await expect(result.last().getByRole('cell')).toHaveText(surviving);
  await expect(result.first().getByRole('cell')).toHaveCount(0);
  await sql.getByRole('button', { name: 'Restore original SQL' }).click();
  await expect(editor).toHaveValue(original);
  const repair = await section.locator('pre code').last().textContent();
  await editor.fill(original.replace(/UPDATE ticket[^;]+;/, repair));
  await run.click();
  await expect(result.last().getByRole('cell')).toHaveText(surviving);
  await expect(result.first().getByRole('cell')).toHaveCount(0);
  await page.reload();
  await expect(run).toBeVisible();
  expect(await page.evaluate(k => JSON.parse(localStorage.getItem(k)), key)).toEqual(saved);
  await section.getByRole('link', { name: /Crash the local server/ }).click();
  await expect(page).toHaveURL(/\/labs\/parking-design\/#late-cancel$/);
});

test('two checkout servers exercise is reachable and preserves progress', async ({ page }) => {
  const section = page.locator('#concurrent-resale');
  await page.getByRole('link', { name: 'Concurrent resale', exact: true }).click();
  await expect(page).toHaveURL(/#concurrent-resale$/);
  await expect(section.getByRole('heading', { level: 2 })).toBeVisible();
  await expect(section.locator('details[open]')).toHaveCount(0);
  await section.getByText('Check both write orders', { exact: true }).click();
  await expect(section.getByText(/Active tickets after the retry and restart: 42, 43/)).toBeVisible();
  await expect(section.getByText(/Active tickets after the retry and restart: 43, 44/)).toBeVisible();
  await section.getByText('Which promise does each fault break?', { exact: true }).click();
  await expect(section.getByText(/test where only Ben wins would miss/)).toBeVisible();
  const runner = await page.request.get('/labs/parking-design/concurrent_resale.py');
  expect(runner.ok()).toBeTruthy();
  expect(await runner.text()).toContain('sqlite3.SQLITE_BUSY');

  const key = 'course:system-design:done';
  const saved = ['00-promise', '03-conditional-write'];
  await page.evaluate(([k, v]) => localStorage.setItem(k, JSON.stringify(v)), [key, saved]);
  await section.getByRole('link', { name: 'Return to the ticket identity exercise' }).click();
  const lesson = page.locator('#go-deeper-why-did-ada-lose-her-new-ticket');
  await lesson.getByRole('link', { name: 'race two checkout servers for the same freed chair' }).click();
  await expect(page).toHaveURL(/#concurrent-resale$/);
  await expect(section.locator('details[open]')).toHaveCount(0);
  expect(await page.evaluate(k => JSON.parse(localStorage.getItem(k)), key)).toEqual(saved);
});
