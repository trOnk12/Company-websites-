'use strict';

const { test, expect } = require('./fixtures');
const chapter = '/course/system-design/chapter-design-a-search-across-independent-shards';
const lab = '/labs/read-path/top-three.html';

test('late-shard exercise and lab preserve earlier practice and offer exact evidence', async ({page}) => {
  await page.emulateMedia({reducedMotion:'reduce'});
  await page.goto(chapter+'#lesson-2');
  const earlier = page.locator('section[aria-labelledby="lesson-2"]').getByRole('checkbox');
  await earlier.check();
  await page.goto(chapter+'#lesson-3');
  const lesson = page.locator('section[aria-labelledby="lesson-3"]');
  await expect(lesson.getByRole('checkbox')).not.toBeChecked();
  await lesson.getByText('Check your reasoning',{exact:true}).click();
  await expect(lesson.getByText(/yew at 92 still ranks after willow/)).toBeVisible();
  await lesson.getByRole('checkbox').check();
  await lesson.getByRole('link',{name:'HTTP ranking lab'}).click();
  await expect(page).toHaveURL(lab);
  const evidence = await page.request.get('/labs/read-path/top-three-output.txt');
  expect(evidence.ok()).toBeTruthy();
  const lines = (await evidence.text()).split('\n');
  expect(lines.filter(line => line.startsWith('FAIL:'))).toHaveLength(10);
  const cases = lines.filter(line => line.startsWith('{')).map(line => JSON.parse(line));
  const below = cases.filter(row => row.case === 'below');
  expect(below).toHaveLength(5);
  for (const row of below) {
    expect(row.missing_shards).toEqual(['North']);
    expect(row.exact_top_three).toBe(true);
    expect(row.ids).toEqual(row.full_ids);
  }
  await page.getByRole('link',{name:'Return to the search lesson'}).click();
  await expect(page).toHaveURL(chapter+'#lesson-3');
  await expect(earlier).toBeChecked();
  await expect(lesson.getByRole('checkbox')).toBeChecked();
});

test('direct ranking lab reveals the cutoff reasoning without scripts at 320px', async ({browser, baseURL}) => {
  const page = await browser.newPage({baseURL, javaScriptEnabled:false, viewport:{width:320,height:680}});
  try {
    await page.goto(lab);
    await expect(page.getByRole('heading',{name:'Predict the ranking and coverage'})).toBeVisible();
    await page.getByText('Compare the four ranking promises',{exact:true}).click();
    await expect(page.getByText(/North stays on the missing list because no reply arrived/)).toBeVisible();
    await page.getByText('Check the stronger bound',{exact:true}).click();
    await expect(page.getByText(/yew ranks below willow/)).toBeVisible();
    expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  } finally { await page.close(); }
});
