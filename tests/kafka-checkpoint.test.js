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

test('after restart two matching Kafka positions can still hide a stale price', async ({page}) => {
  await page.setViewportSize({width:320,height:780});
  await page.goto('/course/system-design/chapter-follow-a-record-through-apache-kafka#lesson-11');
  const section = page.locator('section[aria-labelledby="lesson-11"]');
  const sql = section.locator('[data-sql-exercise]');
  const tail = ['1','1','Remove D','17','1','2','C=6','17'];
  for (const [label, rows] of [
    ['Original report', tail],
    ['Exit before one commit', ['0','1','A=19','17',...tail]],
    ['Exit after one commit', ['1','1','Remove D','19','1','2','C=6','19']]
  ]) {
    await sql.getByRole('combobox').selectOption({label});
    await sql.getByRole('button',{name:'Run SQL'}).click();
    await expect(sql.getByRole('cell')).toHaveText(rows,{timeout:16000});
  }
  await expect(section.getByRole('link',{name:'broker lab'})).toBeHidden();
  await section.getByText('Compare your answer',{exact:true}).click();
  await expect(section.getByRole('link',{name:'broker lab'})).toHaveAttribute('href','/labs/kafka-replay/durable-restart.md');
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320);
  await section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer'}).check();
  await page.reload();
  await expect(section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer'})).toBeChecked();
});

test('Kafka assignment does not choose the correct database checkpoint for the replacement', async ({page}) => {
  await page.setViewportSize({width:320,height:780});
  await page.goto('/course/system-design/chapter-follow-a-record-through-apache-kafka#lesson-12');
  const previous = page.locator('section[aria-labelledby="lesson-11"] input[data-practice-item]');
  await previous.check();
  const section = page.locator('section[aria-labelledby="lesson-12"]');
  const sql = section.locator('[data-sql-exercise]');
  await expect(section.getByRole('heading', {name:'Which position should a replacement Kafka consumer trust?'})).toBeVisible();
  const old = ['0','2','1','2','1','0','1','0'];
  const fixed = ['0','2','1','1','1','0','1','1'];
  const b = ['1','0','D=8','already saved','1','1','D=9','save'];
  const f = ['0','1','A=19','save','1','1','D=9','save'];
  const d = ['1','2','D=10','save'];
  for (const [label, rows] of [
    ['Original report', [...old,...b]],
    ['Start from SQLite', [...fixed,...f]],
    ['Broker start + one later D=10', [...old,...b,...d]],
    ['SQLite start + one later D=10', [...fixed,...f,...d]]
  ]) {
    await sql.getByRole('combobox').selectOption({label});
    await sql.getByRole('button',{name:'Run SQL'}).click();
    await expect(sql.getByRole('cell')).toHaveText(rows,{timeout:16000});
  }
  await section.getByText('Compare your answer',{exact:true}).click();
  await expect(section.getByRole('link',{name:'actual group handoff'})).toHaveAttribute('href','/labs/kafka-replay/group-resume.md');
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320);
  await section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer'}).check();
  await page.reload();
  await expect(previous).toBeChecked();
  await expect(section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer'})).toBeChecked();
});

test('a delayed claim cannot steal ownership after a replacement crashes', async ({page}) => {
  await page.setViewportSize({width:320,height:780});
  await page.goto('/course/system-design/chapter-follow-a-record-through-apache-kafka#lesson-13');
  const previous = page.locator('section[aria-labelledby="lesson-12"] input[data-practice-item]');
  await previous.check();
  const section = page.locator('section[aria-labelledby="lesson-13"]');
  const sql = section.locator('[data-sql-exercise]');
  await expect(section.getByRole('heading', {name:'Can a delayed ownership request steal a recovered partition?'})).toBeVisible();
  const before = ['B exited','(A, 1, 1, 17)','NULL','C claim','(C, 2, 1, 17)','1'];
  const after = ['B exited','(B, 2, 1, 17)','NULL','C claim','(C, 3, 1, 17)','1'];
  for (const [label, rows] of [
    ['Original report', [...before,'Late A claim','(C, 2, 1, 17)','0']],
    ['B exits after commit', [...after,'Late A claim','(C, 3, 1, 17)','0']],
    ['Allow stale claim', [...before,'Late A claim','(A, 3, 1, 17)','1']],
    ['After commit + allow stale claim', [...after,'Late A claim','(A, 4, 1, 17)','1']]
  ]) {
    await sql.getByRole('combobox').selectOption({label});
    await sql.getByRole('button',{name:'Run SQL'}).click();
    await expect(sql.getByRole('cell')).toHaveText(rows,{timeout:16000});
  }
  await section.getByText('Compare your answer',{exact:true}).click();
  await expect(section.getByRole('link',{name:'real group recovery lab'})).toHaveAttribute('href','/labs/kafka-replay/handoff.html#claim-recovery');
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320);
  await section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer'}).check();
  await page.reload();
  await expect(previous).toBeChecked();
  await expect(section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer'})).toBeChecked();
});
