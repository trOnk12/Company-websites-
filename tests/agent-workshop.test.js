'use strict';
const {test, expect} = require('./fixtures');
const url='/learning/review-a-coding-agent';
const current='[data-challenge]:visible';

async function fits(page) {
  expect(await page.evaluate(()=>document.documentElement.scrollWidth <= innerWidth+1)).toBe(true);
}

test('the first screen gives a choice, an explanation and a way to challenge it',async ({page})=>{
  test.setTimeout(80000);
  await page.setViewportSize({width:390,height:844});
  await page.goto(url);
  const challenge=page.locator(current);
  const choices=challenge.locator('.choices button');
  const reaction=challenge.locator('.reaction');
  await expect(page.getByRole('button',{name:'Menu',exact:true})).toBeVisible();
  await expect(choices.last()).toBeInViewport({ratio:.99});
  await expect(page.locator('.site-header')).toBeInViewport({ratio:.99});
  await expect(challenge.locator('[data-solution]')).toBeHidden();
  await choices.first().press('Enter');
  await expect(reaction).toContainText('local preview');
  await expect(challenge.locator('[data-solution]')).toBeHidden();
  await page.reload();
  await expect(challenge.locator('[data-result]')).toHaveText('Try again');
  const reasons=['owner','schema','symptom','write','receiver','exits 1','60 s','fake','owner','upload'];
  for (const [i,n] of [1,0,2,1,0,2,1,0,2,1].entries()) {
    await expect(challenge).toHaveCount(1);
    await expect(challenge.locator('progress')).toHaveAttribute('value',String(i+1));
    if(i) await expect(reaction).toBeHidden();
    await choices.nth(n).click();
    await expect(challenge.locator('[data-explain]')).toContainText(reasons[i]);
    await expect(choices.first()).toBeDisabled();
    if (i===6) {
      const lab=challenge.locator('[data-delay-lab]');
      for (const t of [30,59,60]) {
        await lab.getByRole('button',{name:t+' s',exact:true}).click();
        await expect(lab.getByRole('status').first()).toContainText('P1 shows '+(t===60?'C':'B')+' · P2 shows B');
      }
    }
    await fits(page);
    await challenge.locator('.continue .primary').click();
    if (i===2) {
      await page.goBack();
      await expect(challenge).toHaveAttribute('data-challenge','expected-failure');
      await expect(challenge.locator('[data-result]')).toHaveText('Why this works');
      await page.goForward();
    }
  }
  await expect(page.locator('[data-summary]')).toContainText('9 correct on the first try out of 10 attempted');
  await page.locator('[data-summary] ol a').click();
  await challenge.getByRole('button',{name:'Try this decision again'}).click();
  await expect(reaction).toBeHidden();
  await choices.nth(1).click();
  await page.goto(url+'#my-run');
  await expect(page.locator('[data-summary]')).toContainText('9 correct on the first try');
  await page.getByText('All 10 decisions',{exact:true}).click();
  await page.getByRole('button',{name:'Reset this exercise'}).click();
  await expect(choices.last()).toBeEnabled();
  await expect(reaction).toBeHidden();
  await expect(page.locator('[data-round-list] span').filter({hasText:'Done'})).toHaveCount(0);
});

test('direct links, resume, replay and the article controls work at phone width',async({page})=>{
  await page.setViewportSize({width:320,height:568});
  await page.goto(url+'#delayed-write');
  const q=page.locator(current);
  await expect(q).toHaveAttribute('data-challenge','delayed-write');
  await expect(q.locator('h2')).toBeInViewport({ratio:1});
  await q.locator('.choices button').nth(1).press('Space');
  await page.goto(url);
  await expect(q).toHaveAttribute('data-challenge','delayed-write');
  await expect(q.locator('.lab-output')).toContainText('P1 shows B');
  await page.getByRole('link',{name:'Guide',exact:true}).click();
  await expect(page.getByRole('heading',{name:'The gap'})).toBeVisible();
  await page.locator('[data-guide-nav] summary').click();
  await page.locator('[data-guide-nav]').getByText('Two agents, one account').click();
  await expect(page.locator('section[aria-labelledby=two-agents-one-account]')).toBeVisible();
  await expect(page.locator('section[aria-labelledby=the-gap]')).toBeHidden();
  await page.locator('[data-reading-steps] .primary:visible').click();
  await expect(page.locator('#which-skill-do-you-need-today')).toBeVisible();
  await page.getByRole('link',{name:'Practice',exact:true}).click();
  await expect(q).toHaveAttribute('data-challenge','delayed-write');
  await page.getByRole('link',{name:'Code and setup'}).click();
  await expect(page.locator('#photo-files a[href$="photo-feature.zip"]')).toBeVisible();
  await fits(page);
});

test('the exercise is usable when the browser cannot write local storage', async({page})=>{
  await page.addInitScript(()=>Object.defineProperty(window,'localStorage',{get(){throw new Error('disabled');}}));
  await page.goto(url+'#from-request-to-release');
  await page.locator(current+' .choices button').nth(1).click();
  await page.locator(current+' .continue .primary').click();
  await expect(page.locator(current+' h2')).toContainText('alone');
  await page.getByText('All 10 decisions',{exact:true}).click();
  await expect(page.locator('[data-saving]')).toContainText('until you reload');
});


test('reading controls keep the current activity and fit a short screen',async({page})=>{
  await page.setViewportSize({width:320,height:568});
  await page.goto(url);
  await expect(page.locator(current+' .choices button').last()).toBeInViewport({ratio:.99});
  await page.goto(url+'#delayed-write');
  await page.goto(url+'#a-15-minute-practice-interview');
  await page.locator('.skip-link').press('Enter');
  await expect(page.locator('[data-mock-interview]')).toBeVisible();
  await page.getByRole('link',{name:'Practice',exact:true}).click();
  await expect(page.locator(current)).toHaveAttribute('data-challenge','delayed-write');
  await page.goto('/course/llm/chapter-brief-a-coding-agent');
  await page.evaluate(()=>document.documentElement.style.fontSize='200%');
  const picker=page.locator('.exercise-header summary');
  expect(await picker.evaluate(el=>el.clientWidth>=el.scrollWidth-1)).toBe(true);
  await picker.press('Enter');
  await page.locator('.exercise-header a[href="#lesson-2"]').click();
  await expect(page.locator('#lesson-2')).toBeVisible();
  await fits(page);
});
