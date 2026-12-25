'use strict';

const { test, expect } = require('./fixtures');

async function openExercise(page, chapter, number) {
  await page.goto('/course/' + chapter + '.html#lesson-' + (number - 1));
  const lesson = n => page.locator(`section[aria-labelledby="lesson-${n}"]`);
  const previous = lesson(number - 1).locator('input[data-practice-item]');
  await previous.check();
  await page.locator(`a[href="#lesson-${number}"]`).first().click();
  await expect(page).toHaveURL(new RegExp('#lesson-' + number + '$'));
  const current = lesson(number);
  const done = current.locator('input[data-practice-item]');
  const sql = current.locator('[data-sql-exercise]');
  const edit = sql.getByRole('button', {name: 'Edit SQL'});
  const editor = sql.getByRole('textbox');
  async function check(rows, query) {
    if (query) await editor.fill(query);
    await sql.getByRole('button', {name: 'Run SQL'}).click();
    // Give the worker its full 15-second execution window before checking the result.
    await expect(sql.locator(':scope > [role="status"]')).toHaveText('Finished. Query results follow.', {timeout: 16000});
    await expect(sql.getByRole('table')).toHaveCount(1);
    await expect(sql.getByRole('cell')).toHaveText(rows.flat().map(String));
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(true);
    await expect(done).not.toBeChecked();
  }
  return {
    check,
    async start(rows) {
      await check(rows);
      await edit.click();
      return editor.inputValue();
    },
    async finish(rows) {
      await sql.getByRole('button', { name: 'Restore original SQL' }).click();
      await check(rows);
      await done.check();
      await page.reload();
      await expect(previous).toBeChecked();
      await expect(done).toBeChecked();
    },
  };
}

test('Linux distinguishes the listener from a connected socket even when both use fd 3', async ({page}) => {
  const lab = await openExercise(page, 'android/chapter-read-linux-resource-evidence', 9);
  const launcher = [10, 3, 128515], worker = [11, 3, 128529], helper = [18, 8, 128515];
  const original = await lab.start([launcher, worker]);
  const byFd = original.replace('ORDER BY', 'AND fd = 3\nORDER BY');
  await lab.check([launcher, worker], byFd);
  const fixed = byFd.replace('fd = 3', 'inode = 128515');
  await lab.check([launcher], fixed);
  const addHelper = s => s.replace('(40249, 9, 3, 128499)', '(45355, 18, 8, 128515)');
  await lab.check([launcher, helper], addHelper(fixed));
  await lab.check([launcher, worker], addHelper(byFd));
  await lab.finish([launcher, worker]);
});

test('Docker distinguishes a prior receipt from completion of the requested job', async ({page}) => {
  const lab = await openExercise(page, 'backend-ops/chapter-diagnose-a-running-docker-container', 5);
  const prior = [2, 41, 41], stale = [3, 42, 41];
  const original = await lab.start([prior, stale]);
  const fixed = original.replace('seen IS NOT NULL', 'seen = job');
  await lab.check([prior], fixed);
  await lab.check([prior, [3, 41, 41]], fixed.replace('42', '41'));
  await lab.check([prior, [4, 42, 42]], fixed.replace('(3, 1, 42, 41)', '(3, 1, 42, 41), (4, 8, 42, 42)'));
  await lab.finish([prior, stale]);
});

test('Docker writable layer links to the receipt exercise and explains the first copy', async ({page}) => {
  await page.goto('/course/docker/11-the-containers-own-layer.html');
  await expect(page.getByText(/Later writes use that copy/)).toBeAttached();
  const link = page.getByRole('link', {name:'receipt exercise'});
  await expect(link).toHaveAttribute('href', /\/course\/backend-ops\/chapter-diagnose-a-running-docker-container\.html#lesson-5$/);
  const target = new URL(await link.getAttribute('href'), page.url());
  await page.goto(target.pathname + target.hash);
  await expect(page.locator('#lesson-5')).toHaveText('Why is there a receipt if Docker killed the worker?');
});
