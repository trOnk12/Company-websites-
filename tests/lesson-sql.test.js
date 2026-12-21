'use strict';

const { test, expect } = require('@playwright/test');

test('run, change, repair and restore the reservation contract in its lesson', async ({ page }) => {
  await page.goto('/course/system-design/00-promise.html');
  await expect(page.getByRole('heading', { name: 'Read the two bookings' })).toBeVisible();
  await expect(page.locator('[data-sql-exercise]')).toBeHidden();
  await page.getByRole('link', { name: 'Run SQL', exact: true }).click();
  const exercise = page.locator('[data-sql-exercise]');
  const run = exercise.getByRole('button', { name: 'Run SQL' });
  const status = exercise.locator(':scope > [role="status"]');
  await run.click();
  await expect(exercise.getByRole('cell', { name: 'Ada' })).toBeVisible();
  await expect(exercise.getByRole('cell', { name: 'Ben' })).toBeVisible();
  await exercise.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = exercise.getByRole('textbox', { name: 'SQL to run' });
  const original = await editor.inputValue();
  await editor.fill(original.replace("WHERE space = 'B12'", "WHERE driver = 'B12'"));
  await run.click();
  await expect(exercise.getByRole('table')).toHaveAccessibleName('Result 1 · 0 rows');
  await exercise.getByRole('button', { name: 'Restore original SQL' }).click();
  await run.click();
  await expect(exercise.getByRole('table')).toHaveAccessibleName('Result 1 · 2 rows');
  await expect(exercise.getByRole('cell', { name: 'Ada' })).toBeVisible();
  await expect(exercise.getByRole('cell', { name: 'Ben' })).toBeVisible();
  await editor.fill(original.replace("'Ben', 'B12'", "'Ben', 'B13'"));
  await run.click();
  await expect(exercise.getByRole('cell')).toHaveText(['Ada']);
  await editor.fill('SELECT FROM');
  await run.click();
  await expect(status).toContainText('SQLite:');
  await exercise.getByRole('button', { name: 'Restore original SQL' }).click();
  await expect(editor).toHaveValue(original);
  await run.click();
  await expect(exercise.getByRole('cell', { name: 'Ben' })).toBeVisible();
});

test('duplicate outbox delivery adds zero rows after the first consumer effect', async ({ page }) => {
  await page.goto('/course/system-design/07-outbox.html');
  const exercise = page.locator('[data-sql-exercise]').first();
  await exercise.getByRole('button', { name: 'Run SQL' }).click();
  const tables = exercise.getByRole('table');
  await expect(tables).toHaveCount(4);
  await expect(tables.nth(0).getByRole('cell')).toHaveText(['1', '1']);
  await expect(tables.nth(1).getByRole('cell')).toHaveText(['1', '1']);
  await expect(tables.nth(2).getByRole('cell')).toHaveText(['0', '1']);
  await expect(tables.nth(3).getByRole('cell')).toHaveText(['1', '1']);
});

test('outbox failure mutations expose a lost effect and an unsafe duplicate', async ({ page }) => {
  await page.goto('/course/system-design/07-outbox.html');
  const exercise = page.locator('[data-sql-exercise]').first();
  await exercise.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = exercise.getByRole('textbox', { name: 'SQL to run' });
  const run = exercise.getByRole('button', { name: 'Run SQL' });
  const status = exercise.locator(':scope > [role="status"]');
  const original = await editor.inputValue();
  const delivery = "INSERT INTO dashboard_booking VALUES (41, 301)\nON CONFLICT(event_id) DO NOTHING;";
  const mark = 'UPDATE outbox SET published = 1 WHERE event_id = 41;';

  const markedTooEarly = original
    .replaceAll(delivery, '')
    .replace(mark, '')
    .replace('-- Result 2:', `${mark}\n\n-- Result 2:`);
  await editor.fill(markedTooEarly);
  await run.click();
  await expect(exercise.getByRole('table').nth(3).getByRole('cell')).toHaveText(['1', '0']);

  await editor.fill(original.replaceAll('ON CONFLICT(event_id) DO NOTHING;', ';'));
  await run.click();
  await expect(status).toContainText('UNIQUE constraint failed: dashboard_booking.event_id');
});

test('retry traffic keeps the bounded queue full until its budget ends', async ({ page }) => {
  await page.goto('/course/system-design/08-overload.html');
  const exercise = page.locator('[data-sql-exercise]').first();
  const run = exercise.getByRole('button', { name: 'Run SQL' });
  await run.click();
  const table = exercise.getByRole('table');
  await expect(table).toHaveCount(1);
  await expect(table.getByRole('cell')).toHaveText([
    'no_retries_after_peak', '15', '300', '0',
    'no_retries_after_peak', '60', '300', '900',
    'no_retries_after_peak', '75', '0', '900',
    'no_retries_after_peak', '120', '0', '900',
    'unbounded_retries', '15', '300', '0',
    'unbounded_retries', '60', '300', '900',
    'unbounded_retries', '75', '300', '900',
    'unbounded_retries', '120', '300', '900'
  ]);

  await exercise.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = exercise.getByRole('textbox', { name: 'SQL to run' });
  await editor.fill((await editor.inputValue()).replace("('unbounded_retries', 120)", "('unbounded_retries', 70)"));
  await run.click();
  const cells = table.getByRole('cell');
  await expect(cells.nth(26)).toHaveText('200');
  await expect(cells.nth(30)).toHaveText('0');
});

test('changing the transaction outcome changes the lock diagram and its explanation', async ({ page }) => {
  await page.goto('/course/system-design/03-conditional-write.html');
  const figure = page.locator('.stepper').first();
  await figure.getByRole('combobox', { name: 'Ada’s transaction' }).selectOption('changed');
  await expect(figure.locator('.diagram-prediction')).toBeVisible();
  await figure.getByRole('button', { name: 'One row', exact: true }).click();
  await figure.getByRole('button', { name: 'Reveal next step' }).click();
  await expect(figure.locator('.caps .changed-outcome').filter({ hasText: 'Ada rolls back.' })).toBeVisible();
  await figure.locator('.dots label').last().click();
  await expect(figure.getByText('Booked: Ben', { exact: true })).toBeVisible();
  await figure.getByRole('combobox').selectOption('original');
  await figure.getByRole('button', { name: 'Zero rows', exact: true }).click();
  await figure.getByRole('button', { name: 'Reveal next step' }).click();
  await figure.locator('.dots label').last().click();
  await expect(figure.getByText('Booked: Ada', { exact: true })).toBeVisible();
  await expect(figure.getByText('Booked: Ben', { exact: true })).toBeHidden();
  expect(await figure.locator('.stage').evaluate(el => el.scrollWidth - el.clientWidth)).toBeLessThanOrEqual(1);
});

test('committing the losing reservation exposes two grants despite the same free count', async ({ page }) => {
  await page.goto('/course/system-design/03-conditional-write.html');
  const exercise = page.locator('[data-sql-exercise]').first();
  await exercise.getByRole('button', { name: 'Run SQL' }).click();
  const results = exercise.locator('[data-output] table');
  await expect(results).toHaveCount(3);
  await expect(results.nth(0)).toHaveAccessibleName('Result 1 · 1 row');
  await expect(results.nth(1)).toHaveAccessibleName('Result 2 · 0 rows');
  await expect(results.nth(0).getByRole('cell')).toHaveText(['0']);
  await expect(results.nth(1).getByRole('cell')).toHaveCount(0);
  await expect(results.nth(2).getByRole('cell')).toHaveText(['Ada', '0']);
  await exercise.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = exercise.getByRole('textbox', { name: 'SQL to run' });
  await editor.fill((await editor.inputValue()).replace('ROLLBACK;', 'COMMIT;'));
  await exercise.getByRole('button', { name: 'Run SQL' }).click();
  await expect(results.nth(2).getByRole('cell')).toHaveText(['Ada', '0', 'Ben', '0']);
});

test('a count of zero, an empty update and updating the free count to zero are distinct', async ({ page }) => {
  await page.goto('/course/system-design/03-conditional-write.html');
  const depth = page.locator('details.depth-puzzle').filter({ hasText: 'How can zero be a result or a row count?' });
  await depth.locator(':scope > summary').click();
  const run = depth.getByRole('button', { name: 'Run SQL' });
  const tables = depth.getByRole('table');
  const cells = tables.getByRole('cell');

  await run.click();
  await expect(tables).toHaveCount(4);
  await expect(tables.nth(0)).toHaveAccessibleName('Result 1 · 1 row');
  await expect(tables.nth(1)).toHaveAccessibleName('Result 2 · 0 rows');
  await expect(cells).toHaveText(['0', '0', '0']);

  await depth.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = depth.getByRole('textbox', { name: 'SQL to run' });
  const original = await editor.inputValue();
  await editor.fill(original.replace(' AND free > 0\nRETURNING', '\nRETURNING'));
  await run.click();
  await expect(cells).toHaveText(['0', '-1', '1', '-1']);

  await depth.getByRole('button', { name: 'Restore original SQL' }).click();
  await run.click();
  await expect(tables.nth(1)).toHaveAccessibleName('Result 2 · 0 rows');
  await expect(cells).toHaveText(['0', '0', '0']);

  await editor.fill(original.replace("('west', 0)", "('west', 1)"));
  await run.click();
  await expect(tables.nth(1)).toHaveAccessibleName('Result 2 · 1 row');
  await expect(cells).toHaveText(['1', '0', '1', '0']);
});

test('a retried request ID keeps the first booking and a new ID adds one row', async ({ page }) => {
  await page.goto('/course/system-design/04-retry-identity.html');
  await page.locator('summary').filter({ hasText: 'prove the rule with four rows' }).click();
  const exercise = page.locator('[data-sql-exercise]');
  await exercise.getByRole('button', { name: 'Run SQL' }).click();
  const results = exercise.getByRole('table');
  await expect(results).toHaveCount(2);
  await expect(results.nth(0)).toHaveAccessibleName('Result 1 · 1 row');
  await expect(results.nth(0).getByRole('cell')).toHaveText(['Ada', '17', 'west', '301']);
  await expect(results.nth(1)).toHaveAccessibleName('Result 2 · 2 rows');
  await expect(results.nth(1).getByRole('cell')).toHaveText([
    'Ada', '17', 'west', '301',
    'Ada', '18', 'west', '302'
  ]);
});

test('the same history page survives all three access plans', async ({ page }) => {
  await page.goto('/course/system-design/05-history.html');
  await page.locator('summary').filter({ hasText: 'Can the database find the right page with less work?' }).click();
  const exercise = page.locator('[data-sql-exercise]').nth(1);
  const run = exercise.getByRole('button', { name: 'Run SQL' });
  const tables = exercise.getByRole('table');
  await run.click();
  await expect(tables.nth(0)).toContainText('TEMP B-TREE');
  await expect(tables.nth(1).getByRole('cell')).toHaveText(['7']);
  await expect(tables.nth(2)).toContainText('COVERING INDEX');
  await expect(tables.nth(2)).not.toContainText('TEMP B-TREE');
  await expect(tables.nth(3).getByRole('cell')).toHaveText(['7']);
  await exercise.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = exercise.getByRole('textbox', { name: 'SQL to run' });
  await editor.fill((await editor.inputValue()).replace('ON history(owner, started DESC, id DESC)', 'ON history(owner)'));
  await run.click();
  await expect(tables.nth(2)).toContainText('TEMP B-TREE');
  await expect(tables.nth(3).getByRole('cell')).toHaveText(['7']);
});

test('move the commit boundary and observe a reservation without an event', async ({ page }) => {
  await page.goto('/course/system-design/07-outbox.html');
  await page.locator('summary').filter({ hasText: 'Why not save the booking and event in two commits?' }).click();
  const exercise = page.locator('[data-sql-exercise]').nth(1);
  const run = exercise.getByRole('button', { name: 'Run SQL' });
  const counts = exercise.getByRole('table').nth(1).getByRole('cell');
  await run.click();
  await expect(counts).toHaveText(['0', '0']);
  await exercise.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = exercise.getByRole('textbox', { name: 'SQL to run' });
  const committed = (await editor.inputValue()).replace('ROLLBACK;', 'COMMIT;');
  await editor.fill(committed);
  await run.click();
  await expect(counts).toHaveText(['1', '1']);
  await editor.fill(committed.replace('INSERT INTO pending_event VALUES (41, 301);', ''));
  await run.click();
  await expect(counts).toHaveText(['1', '0']);
});

test('moving an unseen session above the cursor changes the prediction and the SQL page', async ({ page }) => {
  await page.goto('/course/system-design/05-history.html');
  const figure = page.locator('.stepper').first();
  await figure.getByRole('combobox', { name: 'Between page requests' }).selectOption('changed');
  await figure.getByRole('button', { name: 'Session 7', exact: true }).click();
  await expect(figure.locator('.diagram-prediction [role="status"]')).toContainText('newer than the cursor');
  await figure.getByRole('button', { name: 'No session', exact: true }).click();
  await figure.getByRole('button', { name: 'Reveal next step' }).click();
  await expect(figure.getByText('Cursor: empty', { exact: true })).toBeVisible();
  const exercise = page.locator('[data-sql-exercise]').first();
  await exercise.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = exercise.getByRole('textbox', { name: 'SQL to run' });
  await editor.fill((await editor.inputValue()).replace("INSERT INTO history VALUES ('Ada', 101, 10);", 'UPDATE history SET started = 101 WHERE id = 7;'));
  await exercise.getByRole('button', { name: 'Run SQL' }).click();
  await expect(exercise.getByRole('table').nth(1).getByRole('cell')).toHaveText(['8']);
  await expect(exercise.getByRole('table').nth(3)).toHaveAccessibleName('Result 4 · 0 rows');
});

test('a dependent read rejects a replica until it applies the confirmed position', async ({ page }) => {
  await page.goto('/course/system-design/06-freshness.html');
  const exercise = page.locator('[data-sql-exercise]').first();
  await exercise.getByRole('button', { name: 'Run SQL' }).click();
  const tables = exercise.getByRole('table');
  await expect(tables).toHaveCount(4);
  await expect(tables.nth(0).getByRole('cell')).toHaveText(['301', '41']);
  await expect(tables.nth(1).getByRole('cell')).toHaveText(['replica behind']);
  await expect(tables.nth(2).getByRole('cell')).toHaveText(['301']);
  await expect(tables.nth(3).getByRole('cell')).toHaveText(['booking found']);

  await exercise.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = exercise.getByRole('textbox', { name: 'SQL to run' });
  const sql = await editor.inputValue();
  const replay = "INSERT INTO replica_bookings\nSELECT * FROM primary_bookings WHERE write_position = 41;\nUPDATE replica_state SET applied_position = 41;";
  await editor.fill(sql.replace(replay, '').replace('-- Result 2:', replay + '\n\n-- Result 2:'));
  await exercise.getByRole('button', { name: 'Run SQL' }).click();
  await expect(tables.nth(1).getByRole('cell')).toHaveText(['booking found']);

  await editor.fill(sql.replace('-- Result 4:', "INSERT INTO replica_bookings VALUES (302, 'Ben', 'B13', 42);\nUPDATE replica_state SET applied_position = 42;\n-- Result 4:")
    .replace(/(Result 4:[\s\S]+?)VALUES \(41, 301, 'Ada'\)/, "$1VALUES (42, 302, 'Ada')"));
  await exercise.getByRole('button', { name: 'Run SQL' }).click();
  await expect(tables.nth(3).getByRole('cell')).toHaveText(['booking not found']);
  await editor.fill((await editor.inputValue()).replace("VALUES (42, 302, 'Ada')", "VALUES (42, 302, 'Ben')"));
  await exercise.getByRole('button', { name: 'Run SQL' }).click();
  await expect(tables.nth(3).getByRole('cell')).toHaveText(['booking found']);
});

test('an older Raft log still loses the vote after adding more old entries', async ({ page }) => {
  await page.goto('/course/system-design/10-consensus.html');
  await page.getByRole('link', { name: 'Run SQL', exact: true }).click();
  const exercise = page.locator('[data-sql-exercise]');
  const run = exercise.getByRole('button', { name: 'Run SQL' });
  const votes = exercise.locator('tbody tr td:last-child');
  await run.click();
  await expect(votes).toHaveText(['deny vote', 'deny vote', 'grant vote']);
  await exercise.getByRole('button', { name: 'Edit SQL' }).click();
  const editor = exercise.getByRole('textbox', { name: 'SQL to run' });
  const original = await editor.inputValue();
  await editor.fill(original.replace('2, 9)', '2, 90)'));
  await run.click();
  await expect(votes.first()).toHaveText('deny vote');
  await editor.fill(original.replace('2, 9)', '3, 9)'));
  await run.click();
  await expect(votes.first()).toHaveText('grant vote');
});
