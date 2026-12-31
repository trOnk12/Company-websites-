'use strict';
const {test, expect} = require('./fixtures');
const lab = '/learning/the-901st-second';
const guide = '/learning/review-a-coding-agent';

async function fits(page) {
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(true);
}

test('the clock separates the required fee from both proposed comparisons', async ({page}) => {
  await page.goto(lab);
  const scope = page.locator('[data-clock-lab]');
  await expect(scope.locator('[data-runs]')).toBeHidden();
  await scope.getByRole('button',{name:'Fee', exact:true}).press('Enter');
  await expect(scope.locator('#clock-feedback')).toContainText('what the driver owes');
  await scope.getByRole('button',{name:'Free', exact:true}).press('Space');
  await expect(scope.locator('#clock-feedback')).toContainText('predicted the code correctly');
  const rows = [
    [899,'14:59','Free','Free','Free',''],
    [900,'15:00','Fee','Free','Free','Original'],
    [901,'15:01','Fee','Free','Fee','Patch'],
    [959,'15:59','Fee','Free','Fee','Patch'],
    [960,'16:00','Fee','Fee','Fee','']
  ];
  for (const [seconds,clock,original,patch,actual,wrong] of rows) {
    const button = scope.getByRole('button', {name:seconds + ' s'});
    await button.click();
    await expect(button).toHaveAttribute('aria-pressed','true');
    await expect(scope.locator('[data-time]')).toHaveText(clock);
    const m = Number(clock.split(':')[0]);
    await expect(scope.locator('dd')).toHaveText([m+' < 15 → '+original,m+' ≤ 15 → '+patch,seconds+' ≤ 900 → '+actual]);
    await expect(scope.locator('.clock-wrong dt')).toHaveText(wrong ? [wrong] : []);
    await expect(scope.locator('[data-observation]')).toContainText('rule says “'+actual+'”');
    await fits(page);
  }
  await page.reload();
  await expect(scope.locator('[data-runs]')).toBeHidden();
});

test('review material is usable on a narrow phone and copies just the selected prompt',async ({page}) => {
  await page.setViewportSize({width:320,height:780});
  await page.addInitScript(()=>Object.defineProperty(navigator,'clipboard',{value:{writeText: async t=>{window.lastPrompt=t;}}}));
  await page.goto(guide);
  await page.getByRole('link',{name:'15-minute interview'}).click();
  const example = page.locator('section[aria-labelledby=a-15-minute-practice-interview] details');
  await expect(example.locator('p').first()).toBeHidden();
  await example.locator('summary').click();
  await expect(example.locator('p').first()).toContainText('local preview');
  for (const [id,count] of [['reference',9],['prompts',12],['interview',7]]) {
    const cards = page.locator('section[aria-labelledby="'+id+'"] details');
    await expect(cards).toHaveCount(count);
    await cards.first().locator('summary').click();
    await expect(cards.first().locator('p').first()).toBeVisible();
    if (id === 'prompts') {
      const first = cards.first();
      await first.getByRole('button',{name:'Copy prompt'}).click();
      await expect(first.getByRole('status')).toContainText('Prompt copied');
      expect(await page.evaluate(()=>window.lastPrompt)).toBe(await first.locator('pre code').textContent());
    }
    await fits(page);
  }
  await expect(page.locator('#practice-path a')).toHaveCount(4);
});

for (const [index,answer] of ['15 min','The input to the comparison','15 minutes','Accepted changes'].entries()) {
  test('chapter '+(index+1)+' keeps the prediction, hint and self-check separate',async ({page}) => {
    await page.goto(guide);
    await page.locator('#practice-path a').nth(index).click();
    const chapter = page.locator('[data-review-path]');
    await expect(chapter.locator('[data-coached]')).toHaveCount(4);
    await expect(chapter.locator('.practice-return')).toBeHidden();
    const fig = chapter.locator('figure.stepper');
    await fig.locator('.dots label').last().click();
    const gate = fig.locator('.diagram-prediction');
    await expect(gate).toBeVisible();
    await fig.press('ArrowRight');
    await expect(gate).toBeVisible();
    await gate.locator('button:not([data-answer])').click();
    await expect(gate.getByRole('status')).toHaveText(await gate.getAttribute('data-hint'));
    const reveal = fig.getByRole('button',{name:'Reveal next step'});
    await expect(reveal).toBeHidden();
    await gate.getByRole('button',{name:answer,exact:true}).click();
    await expect(gate.getByRole('status')).toHaveText(await gate.getAttribute('data-reason'));
    await reveal.click();
    await expect(fig.locator('.caps li').nth(2)).toBeVisible();
    const checks = chapter.locator('[data-practice-item]');
    await expect(checks).toHaveCount(4);
    await expect(checks.first()).not.toBeChecked();
    await checks.first().check();
    await page.reload();
    await expect(checks.first()).toBeChecked();
    await expect(checks.nth(1)).not.toBeChecked();
    await expect(fig.locator('.caps li').nth(2)).toBeVisible();
    await fits(page);
  });
}

test('a puzzle detour offers the return path to the originating lesson', async ({page})=>{
  await page.goto('/course/llm/');
  await page.getByRole('link',{name:'Try the AI code review'}).click();
  await expect(page.locator('[data-clock-lab]')).toBeVisible();
  await page.goto('/course/llm/04-it-remembers-nothing');
  await page.locator('.lesson-practice a[href^="chapter-brief-a-coding-agent"]').click();
  await expect(page.locator('.practice-return a.primary')).toHaveAttribute('href','04-it-remembers-nothing#check-yourself');
});

test.describe('reading without a script',()=>{
  test.use({javaScriptEnabled:false});
  test('the fee evidence, prompt text and exercises work without JavaScript',async ({page})=>{
    await page.goto(lab);
    await expect(page.locator('[data-clock-lab]')).toBeHidden();
    await expect(page.locator('main')).toContainText('901 s');
    await page.goto(guide);
    const card = page.locator('section[aria-labelledby="prompts"] details').first();
    await card.locator('summary').click();
    await expect(card.locator('pre')).toBeVisible();
    await page.locator('#practice-path a').first().click();
    const recall = page.locator('details.recall').first();
    await recall.locator('summary').click();
    await expect(recall.locator('p').first()).toBeVisible();
    await fits(page);
  });
});
