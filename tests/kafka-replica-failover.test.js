'use strict';

const {test, expect} = require('./fixtures');
const chapter = '/course/system-design/chapter-follow-a-record-through-apache-kafka';
const lab = '/labs/kafka-replay/replica-failover.html';
const completed = 'I attempted the exercise and compared my answer';

test('replica failover lesson links exact evidence and preserves earlier practice', async ({page}) => {
  await page.emulateMedia({reducedMotion:'reduce'});
  await page.goto(chapter+'#lesson-14');
  const earlier = page.locator('section[aria-labelledby="lesson-14"]').getByRole('checkbox', {name:completed});
  await earlier.check();
  await page.goto(chapter+'#lesson-15');
  const lesson = page.locator('section[aria-labelledby="lesson-15"]');
  const progress = lesson.getByRole('checkbox',{name:completed});
  await expect(progress).not.toBeChecked();
  await lesson.getByText('Check your reasoning',{exact:true}).click();
  await expect(lesson.getByText(/D can be acknowledged by the leader/)).toBeVisible();
  await progress.check();
  await lesson.getByRole('link',{name:'replica failover lab'}).click();
  await expect(page).toHaveURL(lab);
  const response = await page.request.get('/labs/kafka-replay/replica-failover-output.txt');
  expect(response.ok()).toBeTruthy();
  const lines = (await response.text()).split('\n');
  expect(lines.filter(line => line.startsWith('PASS:'))).toHaveLength(2);
  expect(lines.filter(line => line.startsWith('FAIL:'))).toHaveLength(2);
  const rows = lines.filter(line => line.startsWith('{')).map(line => JSON.parse(line));
  const refused = rows.filter(row => row.stage === 'below-minimum');
  expect(refused).toHaveLength(4);
  for (const row of refused) {
    expect(row.isr).toEqual([row.leader]);
    expect(row.delivery.error).toBe('NOT_ENOUGH_REPLICAS');
    expect(row.readable_log).toEqual([[0,'A'],[1,'B']]);
  }
  expect(rows.filter(row => row.stage === 'weakened-policy').map(row => row.delivery.offset)).toEqual([2,2]);
  await page.getByRole('link',{name:'Return to the replica failover lesson'}).click();
  await expect(page).toHaveURL(chapter+'#lesson-15');
  await expect(earlier).toBeChecked();
  await expect(progress).toBeChecked();
});

test('direct replica failover lab explains refusal at 320px without scripts', async ({browser,baseURL}) => {
  const page = await browser.newPage({baseURL,javaScriptEnabled:false,viewport:{width:320,height:680}});
  try {
    await page.goto(lab);
    await expect(page.getByRole('heading',{name:'Predict each reply'})).toBeVisible();
    await page.getByText('Compare the four outcomes',{exact:true}).click();
    await expect(page.getByText(/can still serve A and B but returns NotEnoughReplicas for C/)).toBeVisible();
    await page.getByText('Check what acks=1 proves',{exact:true}).click();
    await expect(page.getByText(/accepts D at offset 2/)).toBeVisible();
    expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  } finally { await page.close(); }
});
