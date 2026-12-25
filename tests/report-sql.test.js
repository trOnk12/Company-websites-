'use strict';

const { test, expect } = require('./fixtures');
const url = '/course/backend-ops/chapter-build-a-sql-report-that-survives-awkward-data.html';

async function open(page, n) {
  await page.goto(url + '#lesson-' + n);
  const section = page.locator('section[aria-labelledby="lesson-' + n + '"]');
  const box = section.locator('[data-sql-exercise]');
  const editor = box.getByRole('textbox', { name: 'SQL to run' });
  const result = box.locator('[data-output]');
  const run = async (rows, sql) => {
    if (sql) await editor.fill(sql);
    await box.getByRole('button', { name: 'Run SQL' }).click();
    await expect(box.locator(':scope > [role="status"]')).toHaveText('Finished. Query results follow.', {timeout: 16000});
    await expect(result.getByRole('cell')).toHaveText(rows.flat().map(String));
    await expect(result.getByRole('row')).toHaveCount(rows.length + 1);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(true);
  };
  const edit = async () => {
    await box.getByRole('button', { name: 'Edit SQL' }).click();
    return editor.inputValue();
  };
  return { section, box, run, edit };
}

test('contrast an unpaid order with no order, restore SQL and keep prior progress', async ({ page }) => {
  const { section, box, run, edit } = await open(page, 1);
  const done = section.locator('[data-practice-item]');
  await expect(done).toHaveAttribute('data-practice-item',
    'chapter-build-a-sql-report-that-survives-awkward-data:can-a-customer-with-zero-paid-orders-appear-in-the-report');
  await done.check();
  await page.reload();
  const original = [[1,10], [1,11], [2,12], [3,'NULL']];
  await run(original);
  await expect(box.getByRole('columnheader')).toHaveText(['customer','order_number']);
  const start = await edit();
  const filter = clause => start.replace('ORDER BY', clause + '\nORDER BY');
  await run([[1,10]], filter("WHERE o.state = 'paid'"));
  await run([[1,10], [3,'NULL']], filter("WHERE o.state = 'paid' OR o.id IS NULL"));
  await section.getByText('Hint 2', { exact: true }).click();
  await expect(section.getByText(/If order 12 fails/)).toBeVisible();
  const repaired = filter(" AND o.state = 'paid'");
  await run([[1,10], [2,'NULL'], [3,'NULL']], repaired);
  await run([[1,10], [1,11], [2,'NULL'], [3,'NULL']], repaired.replace("11, 1, 'open'", "11, 1, 'paid'"));
  await expect(section.getByRole('link', { name: 'paid_orders.py' })).toHaveAttribute('href', /\/labs\/sql\/paid_orders.py$/);
  await box.getByRole('button', { name: 'Restore original SQL' }).click();
  await run(original);
  await page.reload();
  await expect(done).toBeChecked();
  await expect(page.locator('[data-practice-item]:checked')).toHaveCount(1);
});

test('one payment per tagged order survives a second tag and equal amounts', async ({ page }) => {
  const { section, run, edit } = await open(page, 2);
  await expect(section.locator('[data-practice-item]')).toHaveAttribute('data-practice-item',
    'chapter-build-a-sql-report-that-survives-awkward-data:why-does-a-second-tag-double-the-reported-revenue');
  await run([[3,1500,500]]);
  const start = await edit();
  const code = await section.locator('p code').filter({ hasText: /^SELECT SUM\(o.cents\) FROM/ }).innerText();
  const fixed = start.slice(0, start.indexOf('SELECT')) + code;
  await run([[1000]], fixed);
  const add = id => fixed.replace("(11, 'red')", "(11, 'red'), (" + id + ", 'blue')");
  await run([[1000]], add(11));
  await run([[1700]], add(12));
  await expect(section.locator('[data-practice-item]')).not.toBeChecked();
});

test('a closing balance can conceal an overdraft until entries have a definite order', async ({ page }) => {
  const { run, edit } = await open(page, 3);
  const first = ['a',10,500,500], last = ['b',30,50,50];
  await run([first, ['a',20,-700,100], ['a',21,300,100], last]);
  const start = await edit();
  const fixed = start.replace('ORDER BY day', 'ORDER BY day, id');
  await run([first, ['a',20,-700,-200], ['a',21,300,100], last], fixed);
  await run([first, ['a',19,300,800], ['a',20,-700,100], last], fixed.replace('21, 300','19, 300'));
});

test('partial refunds keep both payments and each draft survives switching queries', async ({page}) => {
  const { section, box, run, edit } = await open(page, 4);
  const versions = box.getByRole('combobox', { name: 'Query to try' });
  const sql = box.getByRole('textbox');
  const rest = [[2,400,0], [3,0,0]];
  const wrong = [[1,2000,300], ...rest];
  await run(wrong);
  const initial = await edit();
  const draft = initial.replace('SUM(p.cents)', 'SUM(DISTINCT p.cents)');
  await run([[1,500,300], ...rest], draft);
  async function select(label, rows) {
    await versions.selectOption({label});
    await expect(box.getByRole('table')).toHaveCount(0);
    await run(rows);
  }
  await select('Show the receipt pairs', [
    [1,10,20],[1,10,21],[1,11,20],[1,11,21],[2,12,'NULL'],[3,'NULL','NULL']
  ]);
  await select('Group payments only', [[1,2000,150], ...rest]);
  const repaired = [[1,1000,150], ...rest];
  await select('Group both sides', repaired);
  const fixed = await sql.inputValue();
  const brokenEdit = fixed.replace('100)', '200)');
  await sql.fill(brokenEdit);
  await expect(box.getByRole('table')).toHaveCount(0);
  await run([[1,1000,250], ...rest]);
  await select('Third refund after grouping', [[1,1000,200], ...rest]);
  await select('Third refund before grouping', [[1,3000,400], ...rest]);
  await versions.selectOption({label: 'Group both sides'});
  await expect(sql).toHaveValue(brokenEdit);
  await box.getByRole('button', {name:'Restore this query'}).click();
  await expect(sql).toHaveValue(fixed);
  await run(repaired);
  await versions.selectOption({label:'Original report'});
  await expect(sql).toHaveValue(draft);
  await box.getByRole('button', {name:'Restore original SQL'}).click();
  await expect(sql).toHaveValue(initial);
  await run(wrong);
  await expect(section.locator('[data-practice-item]')).not.toBeChecked();
});

test('the refund exercise keeps a complete written route with scripts off', async ({page}) => {
  await page.route('**/*.js', route => route.abort());
  await page.goto(url + '#lesson-4');
  const section = page.locator('section[aria-labelledby="lesson-4"]');
  await expect(section.getByRole('combobox')).toHaveCount(0);
  await expect(section.locator('pre code')).toContainText('LEFT JOIN refunds AS r');
  await expect(section.getByText(/Keep the first change/)).toBeVisible();
  await section.getByText('Compare your answer', {exact:true}).click();
  await expect(section.getByText(/The box office kept 850/)).toBeVisible();
});
