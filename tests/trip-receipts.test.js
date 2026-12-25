'use strict';

const {test, expect} = require('./fixtures');
const article = '/learning/ai-agent-mcp-queue.html';
const lab = '/labs/trip-receipts/';

test('both direct links show the conflicting report and the lost day before asking for input', async ({page})=>{
  for (const route of [article, lab]) {
    await page.goto(route);
    const report = page.locator('.mileage');
    await expect(report.locator('.paper strong')).toHaveText(['7 km','7 km','14 km']);
    await expect(report.locator('.says')).toContainText('one entry for Monday');
    await expect(page.locator('.trace-story dd')).toHaveText(['Monday','Tuesday · 1 entry','Monday · 1 entry']);
    await expect(page.locator('.trace-story')).toBeVisible();
    await expect(page.locator('h1')).toHaveCount(1);
    expect(await page.evaluate(()=>document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  }
});

test('accept the Tuesday result for Tuesday, reject it for Monday and distinguish missing from zero', async ({page})=>{
  await page.goto(article);
  await page.locator('a[href$="#practice"]').click();
  await expect(page).toHaveURL(/trip-receipts\/#practice$/);
  for (const [day,result,expected] of [
    ['Tuesday','1 entry',true],['Wednesday','0 entries',true],
    ['Monday','1 entry',false],['Thursday','Count missing',false],
    ['Friday','2 entries',true],['Saturday','No answer',false]
  ]) {
    await expect(page.locator('#asked')).toHaveText(day);
    await expect(page.locator('#copies')).toHaveText(result);
    if(day==='Monday' || day==='Tuesday') await expect(page.locator('#returned')).toHaveText('Tuesday');
    await page.getByRole('button',{name:expected?'Use the count':'Check again',exact:true}).click();
    await expect(page.locator('#answer')).toHaveAttribute('data-variant','success');
    if(day==='Saturday') {
      await expect(page.locator('#answer')).toContainText('failed');
      await expect(page.locator('#actual')).toContainText('0 entries');
    }
    await page.locator('#advance button').click();
  }
  await expect(page.locator('#result')).toHaveText('6 of 6 correct');
  await page.locator('#again button').click();
  await expect(page.locator('#round')).toHaveText('Trip 1 of 6');
  await page.getByRole('button',{name:'Check again',exact:true}).press('Enter');
  await expect(page.locator('#answer')).toHaveAttribute('data-variant','error');
  await page.locator('.article-link a').click();
  await expect(page).toHaveURL(/ai-agent-mcp-queue\.html#the-gap$/);
});

test('a later write changes only the log until the answer is refreshed', async ({page})=>{
  await page.goto(lab+'#twist-title');
  const pair=page.locator('.versions b');
  const one='Monday · 1 entry', two='Monday · 2 entries';
  await expect(pair).toHaveText([one,one]);
  for(const state of [[one,two],[two,two],[one,one]]){
    await page.locator('#change button').click();
    await expect(pair).toHaveText(state);
  }
});

test('the preview stays uncounted between the walkthrough and practice', async ({page})=>{
  await page.goto(article+'?analytics=off');
  await page.locator('a[href$="#practice"]').click();
  await expect(page).toHaveURL(/trip-receipts\/\?analytics=off#practice$/);
  await page.locator('.article-link a').click();
  await expect(page).toHaveURL(/ai-agent-mcp-queue\.html\?analytics=off#the-gap$/);
  for(const block of await page.locator('.code-snippet pre.code').all()){
    expect(await block.evaluate(el=>el.scrollWidth <= el.clientWidth+1)).toBe(true);
  }
});
