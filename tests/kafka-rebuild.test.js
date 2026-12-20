'use strict';

const { test, expect } = require('./fixtures');
const chapter = '/course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-4';
const lab = '/labs/kafka-replay/rebuild.html';

test('price replay explains every cutoff and preserves the original chapter checkpoint', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.goto(chapter);
  const lesson = page.locator('section[aria-labelledby="lesson-4"]');
  await lesson.getByText('Hint 1', { exact: true }).click();
  await expect(lesson.getByText(/which line of the replay/)).toBeVisible();
  const checkpoint = lesson.getByRole('checkbox');
  await checkpoint.check();
  await lesson.getByRole('link', { name: 'three-partition price lab' }).click();
  await expect(page).toHaveURL(lab);
  const report = page.getByRole('status');
  const rebuild = page.getByRole('button', { name: 'Rebuild prices' });
  await rebuild.click();
  await expect(report).toContainText('A=15, B=5, C=11, D=6');
  const select = (p, end) => page.getByLabel('P' + p + ' end').selectOption(String(end));
  for (const p0 of [4, 3, 2]) {
    for (const p1 of [2, 1, 3]) {
      for (const p2 of [0, 1]) {
        await select(0, p0);
        await select(1, p1);
        await select(2, p2);
        await expect(report).toBeEmpty();
        await rebuild.click();
        const expected = ['A=15', [null, 'B=4', null, 'B=5'][p1],
          p0 === 4 ? 'C=11' : p0 === 3 ? 'C=9' : null, p2 ? 'D=6' : null].filter(Boolean);
        const verdict = expected.join() === 'A=15,C=9' ? 'Noon prices match. Resume at 3, 2, 0.' :
          expected.length === 2 ? 'The count matches, but the prices or keys differ.' : 'The count differs';
        await expect(report).toContainText(expected.join(', ') + '. ' + verdict);
        if (p0 === 4) await expect(report).toContainText('replaced 9 with 11');
        if (p1 === 1) await expect(report).toContainText('before the deletion');
      }
    }
  }
  for (const [name, code] of [['Rebuild.java', 'scan(parts,start,cut,prices)'], ['Compaction.java', 'retained.containsKey(1L)']]) {
    const source = await page.getByRole('link', { name }).getAttribute('href');
    const file = await page.request.get(new URL(source, page.url()).href);
    expect(await file.text()).toContain(code);
  }
  await page.getByRole('link', { name: 'Return to the price exercise' }).click();
  await expect(page).toHaveURL(chapter);
  await page.reload();
  await expect(checkpoint).toBeChecked();
});

test('the record table and answer work on a narrow screen without JavaScript', async ({ browser, baseURL }) => {
  const page = await browser.newPage({ baseURL, javaScriptEnabled: false, viewport: { width: 320, height: 640 } });
  try {
    await page.goto(lab);
    await expect(page.locator('form')).toBeHidden();
    await expect(page.getByRole('table')).toBeVisible();
    await page.getByText('Compare the three results').click();
    await expect(page.getByText(/Only A=15 and C=11 remain/)).toBeVisible();
    await expect(page.getByText(/A=15 and C=9. Resume/)).toBeVisible();
    await page.getByText('Compare the two histories').click();
    await expect(page.getByText(/Reading below 2 returns A=15 alone/)).toBeVisible();
    expect(await page.locator('.table-wrap').evaluate(t => t.scrollWidth - t.clientWidth)).toBe(0);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  } finally {
    await page.close();
  }
});

test('shipment charges lead to the checked SQL script and back to the same lesson', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });
  const third = chapter.replace('#lesson-4', '#lesson-3');
  await page.goto(third);
  await page.getByRole('link', { name: 'SQL experiment', exact: true }).click();
  await expect(page).toHaveURL('/labs/kafka-replay/receipt.html');
  await page.getByText('Trace the three bills').click();
  await expect(page.getByText(/leaves 13 with one receipt/)).toBeVisible();
  const link = page.getByRole('link', { name: 'receipt.sql', exact: true });
  const source = await page.request.get(new URL(await link.getAttribute('href'), page.url()).href);
  expect(await source.text()).toContain("verify('D. replay after commit',13,1)");
  await page.getByRole('link', { name: 'Return to the shipment exercise' }).click();
  await expect(page).toHaveURL(third);
});
