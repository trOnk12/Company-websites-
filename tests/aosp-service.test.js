'use strict';

const { test, expect } = require('./fixtures');
const slug = 'chapter-inside-aosp-follow-a-platform-service';

test('a running process, a successful lookup and a successful sample are separate checks', async ({ page }) => {
  await page.goto('/course/android/');
  const previous = 'course:android:practice:' + slug + ':decide-whether-a-framework-update-fits-a-vendor-image';
  await page.evaluate(key => localStorage.setItem(key, 'true'), previous);
  await page.goto('/course/android/' + slug + '.html#lesson-4');
  const controls = page.locator('input[data-practice-item]');
  await expect(controls).toHaveCount(4);
  await expect(controls.nth(2)).toBeChecked();
  const exercise = page.getByRole('region', { name: 'Which scanner actually returned a sample?' });
  const sql = exercise.locator('[data-sql-exercise]');
  const run = sql.getByRole('button', { name: 'Run SQL' });
  const editor = sql.getByRole('textbox');
  const check = async (letters, query) => {
    if (query) await editor.fill(query);
    await run.click();
    await expect(sql.locator(':scope > [role="status"]')).toHaveText('Finished. Query results follow.');
    await expect(sql.locator('tbody td:first-child')).toHaveText(letters);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(true);
  };
  await check(['A', 'B', 'C']);
  await sql.getByRole('button', { name: 'Edit SQL' }).click();
  const start = await editor.inputValue();
  const lookup = start.replace('ORDER BY', "AND instance = 'default'\nORDER BY");
  await check(['B','C'], lookup);
  const successful = lookup.replace('ORDER BY', "AND reply = 'OK'\nORDER BY");
  await check(['C'], successful);
  await check([], successful.replace("'default','OK'", "'default',NULL"));
  await expect(sql.locator('[data-output]')).toContainText('No rows matched.');
  await sql.getByRole('button', { name: 'Restore original SQL' }).click();
  await check(['A','B','C']);
  await expect(exercise.getByRole('link', { name: 'trace.py' })).toHaveAttribute('href', /\/labs\/aosp-service\/trace.py$/);
  await expect(controls.last()).not.toBeChecked();
  await controls.last().check();
  await page.reload();
  await expect(page.locator('input[data-practice-item]:checked')).toHaveCount(2);
  await expect(controls.nth(2)).toBeChecked();
  await expect(controls.last()).toBeChecked();
});
