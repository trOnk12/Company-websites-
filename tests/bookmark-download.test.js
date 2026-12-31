'use strict';

const {test, expect} = require('./fixtures');
const chapter = '/course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks';
const part = (page, n) => page.locator(`section[aria-labelledby="lesson-${n}"]`);

test('a changing list and a lost reply have separate, resumable predictions', async ({page}) => {
  await page.emulateMedia({reducedMotion:'reduce'});
  await page.goto('/course/backend-ops/chapter-reading-production-evidence.html#lesson-5');
  await part(page, 5).getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true}).check();
  await page.goto('/course/system-design/05-history.html');
  const link = page.getByRole('link', {name:'Try a download that loses two bookmarks'});
  await expect(link).toHaveAttribute('href','https://pachulski.dev' + chapter);
  // Follow the canonical course link on the local preview, never on the public site.
  const local = new URL(page.url()).origin;
  await page.route('https://pachulski.dev/course/**', route =>
    route.fulfill({status:302, headers:{location:local + new URL(route.request().url()).pathname}}));
  await link.click();
  await expect(page).toHaveURL(url => url.pathname === chapter);
  await expect(page.locator('article > .lede')).toContainText('three failures');
  for (const [n, correct, other, hint, result] of [
    [1, 'Only 5', '7 and 5', 'above or below', '4 saved'],
    [5, 'Only 5', '7 and 6', 'Which position', '+ 7, 6']
  ]) {
    const section = part(page, n);
    const figure = section.locator('.stepper');
    const press = name => figure.getByRole('button',{name,exact:true}).click();
    const status = figure.getByRole('status');
    await figure.locator('button.next:visible').click();
    await figure.locator('button.next:visible').click();
    await press(other);
    await expect(status).toContainText(hint);
    await expect(figure.getByText('Reveal next step')).toBeHidden();
    await press(correct);
    await press('Reveal next step');
    await expect(figure.locator('.caps li').nth(3)).toBeVisible();
    await figure.getByRole('combobox').selectOption('changed');
    await expect(figure.getByText('Reveal next step')).toBeHidden();
    await press(correct);
    await expect(status).not.toBeEmpty();
    await press(other);
    await press('Reveal next step');
    await expect(figure.locator('svg .changed-outcome').filter({hasText:result})).toBeVisible();
    await expect(section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true})).not.toBeChecked();
  }
  await part(page, 1).getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true}).check();
  await page.reload();
  for (const n of [1,5]) {
    const fig = part(page,n).locator('.stepper');
    await expect(fig.getByRole('combobox')).toHaveValue('changed');
    await expect(fig.locator('.caps li').nth(3)).toBeVisible();
    expect(await fig.locator('.stage').evaluate(e => e.scrollWidth <= e.clientWidth+1)).toBe(true);
  }
  await expect(part(page,1).getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true})).toBeChecked();
  await expect(part(page,5).getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true})).not.toBeChecked();
  await page.goto('/course/backend-ops/chapter-reading-production-evidence.html#lesson-5');
  await expect(part(page,5).getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true})).toBeChecked();
});

const reports = {
  2: [
    ['Original report', [5,'08:00']],
    ['Keep 7 at 10:00', [7,'10:00',5,'08:00']],
    ['Use the starting list', [7,'10:00',6,'09:00']],
    ['Use only the time', [6,'09:00',5,'08:00']]
  ],
  3: [
    ['Original report', [7,'New Elm',5,'Fir']],
    ['Keep unmatched IDs', [7,'New Elm',6,'NULL',5,'Fir']],
    ['Copy names too', [7,'Elm',6,'Ash',5,'Fir']],
    ['Rename without deleting', [7,'New Elm',6,'Ash',5,'Fir']]
  ],
  4: [
    ['Original report', []],
    ['Find missing content', [7,'Elm']],
    ['Find unexpected content', [7,'New Elm']],
    ['Try the fixed file', []],
    ['Repeat a row', [7,2]]
  ],
  6: [
    ['Original report', [4,'9,8']],
    ['Save together', [2,'9,8']],
    ['Finish the save', [4,'9,8,7,6']]
  ],
  7: [
    ['Original report', [3,7,4,6]],
    ['Switch to account 1', []],
    ['Ask after position 4', [5,5]],
    ['Ask after position 5', []]
  ]
};

for (const [n, cases] of Object.entries(reports)) {
  test('download lesson ' + n + ' checks exact SQLite results and leaves completion to the learner', async ({page}) => {
    await page.setViewportSize({width:320,height:780});
    await page.goto(chapter + '#lesson-' + n);
    const section = part(page,n);
    const sql = section.locator('[data-sql-exercise]');
    const picker = sql.getByRole('combobox');
    const editor = sql.getByRole('textbox');
    await expect(picker.locator('option')).toHaveCount(cases.length);
    await sql.getByRole('button',{name:'Edit SQL'}).click();
    for (const [label, expected] of cases) {
      await picker.selectOption({label});
      await expect(sql.getByRole('table')).toHaveCount(0);
      expect(await editor.evaluate(e => e.scrollWidth <= e.clientWidth+1 && e.scrollHeight <= e.clientHeight+1), label).toBe(true);
      await sql.getByRole('button',{name:'Run SQL'}).click();
      await expect(sql.locator(':scope > [role=status]')).toHaveText('Finished. Query results follow.',{timeout:16000});
      await expect(sql.getByRole('cell')).toHaveText(expected.map(String));
      if (!expected.length) await expect(sql.getByText('No rows matched.')).toBeVisible();
      expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth+1)).toBe(true);
    }
    await expect(section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true})).not.toBeChecked();
    const last = await editor.inputValue();
    await editor.fill('SELECT 1;');
    await expect(sql.getByRole('table')).toHaveCount(0);
    await sql.getByRole('button',{name:'Restore this query'}).click();
    await expect(editor).toHaveValue(last);
    await section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true}).check();
    await page.reload();
    await expect(section.getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true})).toBeChecked();
  });
}

test.describe('written route', () => {
  test.use({reducedMotion:'reduce', viewport:{width:320,height:760}});
  test('the two diagrams and their answers work without site scripts', async ({page}) => {
    await page.route('**/*.js', route => route.abort());
    await page.goto(chapter);
    await expect(page.locator('html')).not.toHaveClass(/\bjs\b/);
    for (const n of [1,5]) {
      const section = part(page,n);
      const fig = section.locator('figure');
      for (let i=0; i<3; i++) {
        await fig.locator('.caps li').nth(i).locator('label.next').click();
        await expect(fig.locator('.caps li').nth(i+1)).toBeVisible();
      }
      await expect(fig.locator('.caps li').nth(3)).toBeVisible();
      await section.getByText('Compare your answer',{exact:true}).click();
      await expect(section.locator('details.recall p').first()).toBeVisible();
    }
    await expect(page.getByRole('button',{name:'Run SQL'})).toHaveCount(0);
    await expect(part(page,4).locator('pre')).toContainText('EXCEPT');
  });
});

test('repeat the page in its original file or restart in the new file', async ({page}) => {
  await page.setViewportSize({width:320,height:780});
  await page.goto(chapter + '#lesson-8');
  const expired = part(page, 8);
  const old = part(page, 7).getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true});
  await old.check();
  await expect(expired.getByRole('heading', {name:'Can you use an old position in a new file?'})).toBeVisible();
  await expect(expired.getByRole('link',{name:'recorded HTTP run'})).toHaveAttribute('href', '/labs/sql/export-expiry-output.txt');
  await expect(expired.getByText('9, 8, 7, 5, 4',{exact:true})).toBeHidden();
  await expired.getByText('Compare your answer',{exact:true}).click();
  await expect(expired.getByText('9, 8, 7, 5, 4',{exact:true})).toBeVisible();
  await expired.getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true}).check();
  await page.goto(chapter + '#lesson-9');
  const late = part(page,9);
  const sql = late.locator('[data-sql-exercise]');
  for (const [label, rows] of [
    ['Original report', ['42','3','7','42','4','6']],
    ['Match the file number', []],
    ['Match a reply for file 43', ['43','3','7','43','4','5']]
  ]) {
    await sql.getByRole('combobox').selectOption({label});
    await sql.getByRole('button',{name:'Run SQL'}).click();
    await expect(sql.getByRole('status')).toContainText('Finished. Query results follow.',{timeout:16000});
    await expect(sql.getByRole('cell')).toHaveText(rows);
    if (!rows.length) await expect(sql.getByText('No rows matched.')).toBeVisible();
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(320);
  await page.reload();
  await expect(old).toBeChecked();
  await expect(expired.getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true})).toBeChecked();
  await expect(late.getByRole('checkbox', {name:'I attempted the exercise and compared my answer', exact:true})).not.toBeChecked();
});
