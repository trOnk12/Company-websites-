'use strict';

const { test, expect } = require('./fixtures');
const chapter = '/course/system-design/chapter-follow-a-record-through-apache-kafka';
const lab = '/labs/kafka-replay/broker-outbox.html';

test('Kafka broker outage practice explains duplicate sends and keeps earlier progress', async ({page}) => {
  await page.emulateMedia({reducedMotion:'reduce'});
  await page.goto(chapter+'#lesson-13');
  const earlier = page.locator('section[aria-labelledby="lesson-13"]').getByRole('checkbox', {name:'I attempted the exercise and compared my answer'});
  await earlier.check();
  await page.goto(chapter+'#lesson-14');
  const lesson = page.locator('section[aria-labelledby="lesson-14"]');
  await expect(lesson.getByRole('checkbox', {name:'I attempted the exercise and compared my answer'})).not.toBeChecked();
  await lesson.getByText('Check your reasoning',{exact:true}).click();
  await expect(lesson.getByText(/Deduplicating by amount treats E8 as a duplicate/)).toBeVisible();
  await lesson.getByRole('checkbox', {name:'I attempted the exercise and compared my answer'}).check();
  await lesson.getByRole('link',{name:'broker restart lab'}).click();
  await expect(page).toHaveURL(lab);
  const evidence = await page.request.get('/labs/kafka-replay/broker-outbox-output.txt');
  expect(evidence.ok()).toBeTruthy();
  const lines = (await evidence.text()).split('\n');
  const records = lines.filter(line => line.startsWith('{')).map(line => JSON.parse(line));
  expect(records).toHaveLength(9);
  for (const row of records) {
    expect(row.attempt_while_down).toBe('_MSG_TIMED_OUT');
    expect(row.pending_after_outage).toEqual(['E7','E8']);
    expect(row.final_log.map(item => item[1])).toEqual(row.case === 'before-append' ? ['E7','E8'] : ['E7','E7','E8']);
    expect(row.total_cents).toBe(row.case === 'after-append-broken' ? 2100 : 1400);
  }
  expect(lines.filter(line => line.startsWith('FAIL:'))).toHaveLength(3);
  await page.getByRole('link',{name:'Return to the Kafka retry lesson'}).click();
  await expect(page).toHaveURL(chapter+'#lesson-14');
  await expect(earlier).toBeChecked();
  await expect(lesson.getByRole('checkbox', {name:'I attempted the exercise and compared my answer'})).toBeChecked();
});

test('broker outage lab reveals the actual bill at 320px without scripts', async ({browser, baseURL}) => {
  const page = await browser.newPage({baseURL, javaScriptEnabled:false, viewport:{width:320,height:680}});
  try {
    await page.goto(lab);
    await expect(page.getByRole('heading',{name:'Predict the log and the bill'})).toBeVisible();
    await page.getByText('Compare the three outcomes',{exact:true}).click();
    await expect(page.getByText(/2,100 cents even though both versions have two receipts/)).toBeVisible();
    await page.getByText('Check both receipt keys',{exact:true}).click();
    await expect(page.getByText(/Amount collapses E7 and E8 into one charge of 700/)).toBeVisible();
    expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  } finally { await page.close(); }
});
