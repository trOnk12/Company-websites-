'use strict';
const {test, expect} = require('./fixtures');
const url = '/learning/review-a-coding-agent#a-15-minute-practice-interview';

test('the optional 15-minute clock pauses, expires without hiding a question, and resets', async ({page}) => {
  await page.clock.install({time:new Date('2026-01-01T10:00:00Z')});
  await page.clock.pauseAt(new Date('2026-01-01T10:01:00Z'));
  await page.goto(url);
  const scope = page.locator('[data-mock-interview]');
  const timer = scope.getByRole('timer');
  const control = scope.locator('[data-countdown] button');
  await expect(timer).toHaveText('15:00');
  await control.press('Enter');
  await expect(control).toHaveText('Pause');
  await page.clock.fastForward(62750);
  await control.press('Space');
  await expect(control).toHaveText('Resume');
  const paused = await timer.innerText();
  expect(paused).toBe('13:58');
  await page.clock.fastForward(60000);
  await expect(timer).toHaveText(paused);
  await control.press('Space');
  await page.clock.fastForward(900000);
  await expect(timer).toHaveText('00:00');
  await expect(scope.getByRole('status')).toContainText('Time’s up');
  await expect(scope.locator('[data-question]').first()).toBeVisible();
  for (let i=0; i<4; i++) {
    await scope.getByRole('button',{name:'Compare my answer'}).click();
    await scope.getByRole('button',{name:'I covered this'}).click();
  }
  await expect(scope.locator('[data-retry]:visible')).toContainText('rejects B');
  await scope.getByRole('button',{name:'Start over'}).click();
  await expect(timer).toHaveText('15:00');
  await expect(control).toHaveText('Start timer');
  await expect(scope.getByRole('status')).toBeEmpty();
});

test('one question at a time leads to a counterexample for the first point the reader missed',async ({page})=>{
  await page.setViewportSize({width:320,height:568});
  await page.goto(url);
  const scope = page.locator('[data-mock-interview]');
  const fit = async () => {
    expect(await page.evaluate(()=>document.documentElement.scrollWidth <= innerWidth+1)).toBe(true);
  };
  for (const [i,needle] of ['Leave the code unchanged','If it’s B','The old build','missing write'].entries()) {
    await expect(scope.locator('[data-question]:visible')).toHaveCount(1);
    await expect(scope.locator('[data-question]').nth(i)).toBeVisible();
    await expect(scope.locator('[data-answer-key]:visible')).toHaveCount(0);
    if(i) await expect(scope.locator('[data-question]:visible h3')).toBeFocused();
    await fit();
    await scope.getByRole('button',{name:'Compare my answer'}).press('Enter');
    await expect(scope.locator('[data-answer-key]:visible h3')).toBeFocused();
    await expect(scope.locator('[data-answer-key]:visible')).toContainText(needle);
    await fit();
    await scope.getByRole('button',{name:i===1?'Review later':'I covered this'}).press('Enter');
  }
  await expect(scope.locator('[data-debrief] h3')).toBeFocused();
  await expect(scope.locator('[data-debrief] li:visible')).toHaveText(['Predict both results of a diagnostic check']);
  await expect(scope.locator('[data-retry]:visible')).toContainText('different account');
  await expect(scope.locator('[data-counterexample]:visible')).toHaveCount(0);
  await scope.getByRole('button',{name:'Check the changed case'}).click();
  await expect(scope.locator('[data-counterexample]:visible')).toContainText('Neither cause');
  await fit();
  await scope.getByRole('link',{name:'7 more interview questions'}).click();
  await expect(page.locator('section[aria-labelledby="interview"] details:visible')).toHaveCount(7);
});

test.describe('interview without JavaScript', () => {
  test.use({javaScriptEnabled:false,reducedMotion:'reduce'});
  test('the original script and answer still work',async ({page})=>{
    await page.goto(url);
    const section = page.locator('section[aria-labelledby="a-15-minute-practice-interview"]');
    await expect(section.locator('[data-mock-interview]')).toBeHidden();
    await expect(section.locator(':scope > h3:visible')).toHaveCount(4);
    await section.locator('summary').press('Enter');
    await expect(section.locator('details p').first()).toContainText('local preview');
  });
});
