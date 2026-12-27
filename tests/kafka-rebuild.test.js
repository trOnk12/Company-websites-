'use strict';

const { test, expect } = require('./fixtures');
const chapter = '/course/system-design/chapter-follow-a-record-through-apache-kafka#lesson-4';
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
    const source = await page.getByRole('link', { name, exact: true }).getAttribute('href');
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
    await expect(page.getByLabel('Report boundaries')).toBeHidden();
    await expect(page.getByLabel('Choose a cutover policy')).toBeHidden();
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

test('active peer exercise keeps existing progress and exposes three real handoff outcomes', async ({page}) => {
  const lesson6 = chapter.replace('#lesson-4', '#lesson-6');
  await page.goto(chapter);
  const old = page.locator('section[aria-labelledby="lesson-5"] input');
  await old.check();
  await page.goto(lesson6);
  const section = page.locator('section[aria-labelledby="lesson-6"]');
  await expect(section.getByRole('checkbox')).not.toBeChecked();
  await section.getByText('Hint 1', {exact:true}).click();
  await section.getByText('Compare your answer', {exact:true}).click();
  await expect(section.getByText(/produces 23/)).toBeVisible();
  await section.getByText('Check your reasoning', {exact:true}).click();
  await expect(section.getByText(/B starts at 1/)).toBeVisible();
  await section.getByRole('checkbox').check();
  await section.getByRole('link',{name:'active-peer billing lab'}).click();
  await expect(page).toHaveURL('/labs/kafka-replay/handoff.html#active-peer');
  const lab = page.locator('#active-peer');
  await lab.getByText('Compare the three handoffs').click();
  await expect(lab.getByRole('cell',{name:'23',exact:true})).toBeVisible();
  await expect(lab.getByRole('cell',{name:'20',exact:true})).toHaveCount(2);
  for (const [file, fragment] of [['ActivePeer.java','Runtime.getRuntime().halt(23)'], ['shared_bill.py','inserted == 1']]) {
    const link = lab.getByRole('link',{name:file,exact:true});
    const response = await page.request.get(new URL(await link.getAttribute('href'),page.url()).href);
    expect(response.ok()).toBeTruthy();
    expect(await response.text()).toContain(fragment);
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true);
  await lab.getByRole('link',{name:'Return to the shared bill exercise'}).click();
  await page.reload();
  await expect(old).toBeChecked();
  await expect(section.getByRole('checkbox')).toBeChecked();
});

test('expired deletion drill returns to lesson seven and preserves older progress', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.goto(chapter);
  const old = page.locator('section[aria-labelledby="lesson-4"]').getByRole('checkbox');
  await old.check();
  const seventh = chapter.replace('#lesson-4', '#lesson-7');
  await page.goto(seventh);
  const lesson = page.locator('section[aria-labelledby="lesson-7"]');
  await lesson.getByRole('link', { name: 'expired-deletion lab' }).click();
  await expect(page).toHaveURL(lab + '#expired-delete');
  await page.getByText('Compare the three checkout states').click();
  await expect(page.getByText(/Only the second is correct/)).toBeVisible();
  await page.getByText('Inspect the observed broker results').click();
  await expect(page.getByText(/Both fresh rebuilds contain A=15 and C=6/)).toBeVisible();
  const source = await page.getByRole('link', { name: 'TombstoneExpiry.java' }).getAttribute('href');
  expect(await (await page.request.get(new URL(source, page.url()).href)).text()).toContain('require(skipped.equals(Map.of("C","6"))');
  await page.getByRole('link', { name: 'Return to the deleted-product exercise' }).click();
  await expect(page).toHaveURL(seventh);
  await expect(old).toBeChecked();
  const checkpoint = lesson.getByRole('checkbox');
  await checkpoint.check();
  await page.reload();
  await expect(checkpoint).toBeChecked();
});

test('expired deletion prediction fits a phone with JavaScript disabled', async ({ browser, baseURL }) => {
  const page = await browser.newPage({ baseURL, javaScriptEnabled: false, viewport: { width: 320, height: 640 }, reducedMotion: 'reduce' });
  try {
    await page.goto(lab + '#expired-delete');
    await page.getByText('Compare the three checkout states').press('Enter');
    await expect(page.getByText(/Only the second is correct/)).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  } finally { await page.close(); }
});

test('live rebuild checks all four cutover policies and preserves lesson seven', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.goto(chapter.replace('#lesson-4','#lesson-7'));
  const seventh = page.locator('section[aria-labelledby="lesson-7"]').getByRole('checkbox');
  await seventh.check();
  const eighth = chapter.replace('#lesson-4','#lesson-8');
  await page.goto(eighth);
  const section = page.locator('section[aria-labelledby="lesson-8"]');
  await section.getByRole('link',{ name: 'live rebuild lab' }).click();
  await expect(page).toHaveURL(lab+'#live-rebuild');
  const result = page.locator('#live-result');
  for (const [policy,expected] of [
    ['early','A=15, C=6 · next 4'], ['blind','A=17, D=8 · next 7'],
    ['mixed','A=17, D=8 · next 8'], ['guard','A=19, D=8 · next 8']
  ]) {
    await page.getByLabel('Switch policy').selectOption(policy);
    await expect(result).toBeEmpty();
    await page.getByRole('button',{name:'Try cutover'}).click();
    await expect(result).toContainText(expected);
  }
  await expect(result).toContainText('After D is removed: A=19, next 9');
  await page.getByText('Inspect the actual cutover trace').click();
  await expect(page.getByText(/Stale cutover accepted: 7/)).toBeVisible();
  const source = await page.getByRole('link',{name:'LiveRebuild.java'}).getAttribute('href');
  expect(await (await page.request.get(new URL(source,page.url()).href)).text()).toContain('serving.compareAndSet(expected,candidate)');
  await page.getByRole('link',{name:'Return to the live rebuild exercise'}).click();
  await expect(page).toHaveURL(eighth);
  await expect(seventh).toBeChecked();
  const checkpoint = section.getByRole('checkbox');
  await checkpoint.check();
  await page.reload();
  await expect(checkpoint).toBeChecked();
});

test('live rebuild prediction works without JavaScript at 320px', async ({ browser, baseURL }) => {
  const page = await browser.newPage({ baseURL, javaScriptEnabled: false, viewport: { width: 320,height: 640 },reducedMotion:'reduce' });
  try {
    await page.goto(lab+'#live-rebuild');
    await expect(page.locator('#live-form')).toBeHidden();
    await page.getByText('Compare the two maps at the first cut').press('Enter');
    await expect(page.getByText(/Installing the replacement now brings C back/)).toBeVisible();
    await page.getByText('Check the four policies').press('Enter');
    await expect(page.getByText(/The guarded switch gives A=19/)).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  } finally { await page.close(); }
});

test('partition routing and reverse publication have concrete repair predictions and native evidence', async ({page}) => {
  await page.goto(chapter);
  const scope = page.locator('section[aria-labelledby="lesson-4"]');
  await expect(scope.getByText(/cleaner works on one partition at a time/)).toBeVisible();
  await scope.getByText('Check your reasoning', {exact:true}).click();
  await expect(scope.getByText(/p0 then p1 gives C=12, p1 then p0 gives C=9/)).toBeVisible();
  const link = scope.getByRole('link',{name:'partition-local compaction lab'});
  expect(await link.getAttribute('href')).toContain('/labs/kafka-replay/rebuild.html#partition-scope');
  const route = '/labs/kafka-replay/';
  const response = await page.request.get(route+'partition-scope-output.txt');
  expect(response.ok()).toBeTruthy();
  expect(await response.text()).toContain('expected [12, 12], got [12, 9]');
  const tombstone = page.locator('section[aria-labelledby="lesson-7"]');
  await expect(tombstone.getByText(/cannot make the cleaner delete a B=4 record/)).toBeVisible();
  const reverse = page.locator('section[aria-labelledby="lesson-8"]');
  await reverse.getByText('Check your reasoning', {exact:true}).click();
  await expect(reverse.getByText(/both guarded publishers preserve A=23, B=4 at next 11/)).toBeVisible();
  expect(await reverse.getByRole('link',{name:'reverse-writer experiment'}).getAttribute('href')).toContain('rebuild.html#reverse-race');
  const program = await page.request.get(route+'LiveRebuild.java');
  expect(program.ok()).toBeTruthy();
  expect(await program.text()).toContain('serving.compareAndSet(prior,update)');
  await expect(page.locator('section[aria-labelledby="lesson-13"]').getByText(/inside one SQLite write transaction/)).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(await page.evaluate(() => innerWidth));
});

test('native Kafka guides open at their prediction on a narrow phone without JavaScript', async ({browser, baseURL}) => {
  const page = await browser.newPage({baseURL, javaScriptEnabled:false, viewport:{width:320,height:640}});
  try {
    for (const [url,section,summary,answer,back] of [
      ['rebuild.html#partition-scope','partition-scope','Inspect the partition-local result','12/12 and 12/9','#lesson-4'],
      ['rebuild.html#reverse-race','reverse-race','Inspect the reverse race result','Both guarded runs end at 11','#lesson-8'],
      ['handoff.html#claim-recovery','claim-recovery','Compare the four recovered rows','unsafe (A, 4, 2, 19)','#lesson-13'],
    ]) {
      await page.goto('/labs/kafka-replay/'+url);
      const guide = page.locator('section[aria-labelledby="'+section+'"]');
      await expect(guide.getByRole('heading',{level:2})).toBeVisible();
      await guide.getByText(summary,{exact:true}).click();
      await expect(guide.getByText(answer,{exact:false})).toBeVisible();
      expect(await guide.getByRole('link').last().getAttribute('href')).toContain(back);
      expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
    }
  } finally { await page.close(); }
});
