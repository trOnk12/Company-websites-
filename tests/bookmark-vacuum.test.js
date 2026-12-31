'use strict';

const { test, expect } = require('./fixtures');
const base = '/course/backend-ops/chapter-reading-production-evidence';
const guide = '/labs/sql/bookmark-vacuum.html';

test('vacuum practice retains prior progress and links eight checked real runs', async ({page}) => {
  await page.emulateMedia({reducedMotion:'reduce'});
  await page.goto(base+'#lesson-6');
  const previous = page.locator('section[aria-labelledby="lesson-6"] input[data-practice-item]');
  await previous.check();
  await page.goto(base+'#lesson-7');
  const lesson = page.locator('section[aria-labelledby="lesson-7"]');
  const done = lesson.getByRole('checkbox');
  await expect(done).not.toBeChecked();
  await lesson.getByText('Hint 1',{exact:true}).click();
  await expect(lesson.getByText(/Removing revision 0 before A finishes/)).toBeVisible();
  await lesson.getByText('Compare your answer',{exact:true}).click();
  await expect(lesson.getByText(/A sees revision 0 for each of the 200 IDs/)).toBeVisible();
  await lesson.getByText('Check your reasoning',{exact:true}).click();
  await expect(lesson.getByText(/Read Committed would allow the pages/)).toBeVisible();
  await done.check();
  await lesson.getByRole('link',{name:'PostgreSQL vacuum lab'}).click();
  await expect(page).toHaveURL(guide);
  const link=page.getByRole('link',{name:'eight recorded PostgreSQL runs'});
  const response=await page.request.get(new URL(await link.getAttribute('href'),page.url()).href);
  expect(response.ok()).toBeTruthy();
  const lines=(await response.text()).split('\n');
  expect(lines.filter(line=>line.startsWith('PASS:'))).toHaveLength(8);
  const records=lines.filter(line=>line.startsWith('{')).map(line=>JSON.parse(line));
  expect(records).toHaveLength(24);
  const open=records.filter(row=>row.stage==='vacuum-while-reader-open');
  for(const row of open){
    const retained=row.activity.backend_xmin===null ? 0 : row.live_rows.count;
    expect(row.vacuum.dead_not_removable).toBe(retained);
    expect(row.live_rows.revision).toBe(1);
    expect(row.reader_rows.revision).toBe(retained===0 ? 1 : 0);
  }
  for(const row of records.filter(row=>row.stage==='vacuum-after-reader-commit')){
    expect(row.backend_xmin).toBeNull();
    expect(row.vacuum.dead_not_removable).toBe(0);
    expect(row.final_rows.revision).toBe(1);
  }
  await page.getByRole('link',{name:'Return to the row-version lesson'}).click();
  await expect(page).toHaveURL(base+'#lesson-7');
  await expect(previous).toBeChecked();
  await expect(done).toBeChecked();
});

test('vacuum lab works at 320px with JavaScript disabled',async ({browser,baseURL})=>{
  const page=await browser.newPage({baseURL,javaScriptEnabled:false,viewport:{width:320,height:680}});
  try {
    await page.goto(guide);
    await expect(page.getByRole('heading',{name:'Predict the two reads and the cleanup'})).toBeVisible();
    await page.getByText('Compare the observed outcomes',{exact:true}).click();
    await expect(page.getByText(/200 dead but not yet removable/)).toBeVisible();
    await page.getByText('Check what changed',{exact:true}).click();
    await expect(page.getByText(/A sees revision 1 on its second read/)).toBeVisible();
    expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  } finally { await page.close(); }
});
