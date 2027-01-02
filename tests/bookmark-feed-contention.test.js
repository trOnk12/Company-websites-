'use strict';

const { test, expect } = require('./fixtures');
const base = '/course/backend-ops/chapter-reading-production-evidence';
const guide = '/labs/sql/bookmark-feed-contention.html';

test('contention practice appends to progress and links actual PostgreSQL evidence', async ({page}) => {
  await page.goto(base+'#lesson-7');
  const previous = page.locator('section[aria-labelledby="lesson-7"] input[data-practice-item]');
  await previous.check();
  await page.goto(base+'#lesson-8');
  const lesson = page.locator('section[aria-labelledby="lesson-8"]');
  const done = lesson.getByRole('checkbox');
  await expect(done).not.toBeChecked();
  await lesson.getByText('Hint 1',{exact:true}).click();
  await expect(lesson.getByText(/An index changes the work/)).toBeVisible();
  await lesson.getByText('Compare your answer',{exact:true}).click();
  await expect(lesson.getByText(/2 \+ 240 = 242/)).toBeVisible();
  await lesson.getByText('Check your reasoning',{exact:true}).click();
  await expect(lesson.getByText(/The 20 IDs and revision 242 remain unchanged/)).toBeVisible();
  await done.check();
  await lesson.getByRole('link',{name:'PostgreSQL contention lab'}).click();
  await expect(page).toHaveURL(guide);
  await page.getByText('Compare the observed outcomes',{exact:true}).click();
  await expect(page.getByRole('cell',{name:'2,025',exact:true})).toBeVisible();
  const response = await page.request.get('/labs/sql/bookmark-feed-contention-evidence.json');
  expect(response.ok()).toBeTruthy();
  const {runs} = await response.json();
  expect(runs.map(r=>[r.layout,r.checkpoint_midway,r.exit_code,r.page_budget_pass])).toEqual([
    ['time-only',false,2,false],['both',false,0,true],['both',true,0,true]
  ]);
  expect(runs.map(r=>r.after_plans.rare.shared_visits)).toEqual([2025,4,4]);
  expect(runs.map(r=>r.after_plans.global.shared_visits)).toEqual([5,5,5]);
  for(const r of runs){
    expect(r.verified_page_reads).toBe(360);
    expect(r.verified_committed_updates).toBe(240);
    expect(r.final_rows_verified).toBe(200000);
    expect(r.final_revision_before_probe).toBe(242);
    expect(r.observed_lock.B_blocked_by_A).toBe(true);
    expect(r.observed_lock.visible_revision_while_A_uncommitted).toBe(0);
    expect(r.observed_lock.revision_after_both_commits).toBe(2);
    expect(r.elapsed_seconds).toBeGreaterThan(59);
  }
  await page.getByRole('link',{name:'Return to the feed contention lesson'}).click();
  await expect(page).toHaveURL(base+'#lesson-8');
  await expect(previous).toBeChecked();
  await expect(done).toBeChecked();
});

test('the first three production-evidence lessons now support independent transfer', async ({page})=>{
  await page.goto(base);
  const expected=[
    /The next rows are \(T, 31\) and then \(T-1, 50\)/,
    /About 400 rows were returned by the inner node/,
    /Readiness should become false/
  ];
  for(let i=0;i<expected.length;i++){
    const section=page.locator(`section[aria-labelledby="lesson-${i+1}"]`);
    await section.getByText('Hint 1',{exact:true}).click();
    await section.getByText('Check your reasoning',{exact:true}).click();
    await expect(section.getByText(expected[i])).toBeVisible();
    await section.getByRole('checkbox').check();
  }
  await page.reload();
  for(let i=1;i<=3;i++)await expect(page.locator(`section[aria-labelledby="lesson-${i}"] input[data-practice-item]`)).toBeChecked();
});

test('contention lab reveals the actual outcome at 320px with JavaScript off', async ({browser,baseURL})=>{
  const page=await browser.newPage({baseURL,javaScriptEnabled:false,viewport:{width:320,height:680}});
  try{
    await page.goto(guide);
    await expect(page.getByRole('heading',{name:'Predict the rows before measuring speed'})).toBeVisible();
    await page.getByText('Check the lookup prediction',{exact:true}).click();
    await expect(page.getByText(/Both layouts must return IDs 2,000 down to 1,981/)).toBeVisible();
    await page.getByText('Check the write prediction',{exact:true}).click();
    await expect(page.getByText(/The final row is revision 2/)).toBeVisible();
    await page.getByText('Compare the observed outcomes',{exact:true}).click();
    await expect(page.getByRole('cell',{name:'2,025',exact:true})).toBeVisible();
    await page.getByText('Check your reasoning',{exact:true}).click();
    await expect(page.getByText(/The exact IDs and revision 242 must still hold/)).toBeVisible();
    expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  }finally{await page.close();}
});
