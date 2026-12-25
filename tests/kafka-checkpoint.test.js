'use strict';

const { test, expect } = require('./fixtures');

test('checkpoint and price recover together before or after a completed save', async ({page}) => {
  await page.goto('/course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-9');
  const previous = page.locator('section[aria-labelledby="lesson-9"] input[data-practice-item]');
  await previous.check();
  const title = 'Why is the price wrong when the reader is caught up?';
  await page.getByRole('link', {name: title, exact: true}).click();
  await expect(page).toHaveURL(/#lesson-10$/);
  const section = page.getByRole('region', {name: title});
  const sql = section.locator('[data-sql-exercise]');
  const editor = sql.getByRole('textbox');
  async function check(before, after, code) {
    if (code) await editor.fill(code);
    await sql.getByRole('button', {name: 'Run SQL'}).click();
    await expect(sql.locator(':scope > [role="status"]')).toHaveText('Finished. Query results follow.');
    const tables = sql.getByRole('table');
    await expect(tables).toHaveCount(2);
    await expect(tables.first().getByRole('cell')).toHaveText(before.map(String));
    await expect(tables.last().getByRole('cell')).toHaveText(after.map(String));
  }
  await check([8,17,8],[9,17,'NULL']);
  await sql.getByRole('button', {name:'Edit SQL'}).click();
  const original = await editor.inputValue();
  const fixed = original.replace('COMMIT;\nBEGIN;\n', '');
  await check([7,17,8],[9,19,'NULL'],fixed);
  await check([8,19,8],[9,19,'NULL'],fixed.replace('ROLLBACK;', 'COMMIT;'));
  await check([7,17,8],[9,21,'NULL'],fixed.replaceAll('19','21'));
  await sql.getByRole('button', {name:'Restore original SQL'}).click();
  await check([8,17,8],[9,17,'NULL']);
  await expect(section.getByRole('link', {name:'checkpoint.py'})).toHaveAttribute('href',/\/labs\/kafka-replay\/checkpoint.py$/);
  const done = section.locator('input[data-practice-item]');
  await expect(done).not.toBeChecked();
  await done.check();
  await page.reload();
  await expect(previous).toBeChecked();
  await expect(done).toBeChecked();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(true);
});
