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
    await page.goto(guide+'#'+id);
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
  await expect(page.locator('#practice-path a')).toHaveCount(7);
});

for (const [index,answer] of ['15 min','The input to the comparison','15 minutes','Accepted changes','Elapsed seconds','The visible fee is wrong','A fresh run on B'].entries()) {
  test('chapter '+(index+1)+' keeps the prediction, hint and self-check separate',async ({page}) => {
    await page.goto(guide+'#practice-path');
    await page.locator('#practice-path a').nth(index).click();
    const chapter = page.locator('[data-review-path]');
    await expect(chapter.locator('[data-coached]')).toHaveCount(4);
    await expect(chapter.locator('[data-coached]:visible')).toHaveCount(1);
    await expect(chapter.locator('.recall .retry')).toHaveCount(4);
    await expect(chapter.locator('.practice-return')).toBeHidden();
    const selectExercise = async n => {
      await chapter.locator('.exercise-header summary').click();
      await chapter.locator('.exercise-header a[href="#lesson-'+n+'"]').click();
      await expect(chapter.locator('#lesson-'+n)).toBeFocused();
      await expect(chapter.locator('[data-coached]:visible')).toHaveCount(1);
    };
    const diagramNumber = [1,2,2,3,1,2,3][index];
    if (diagramNumber !== 1) await selectExercise(diagramNumber);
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
    if (diagramNumber !== 1) await selectExercise(1);
    const checks = chapter.locator('[data-practice-item]');
    await expect(checks).toHaveCount(4);
    await expect(checks.first()).not.toBeChecked();
    await checks.first().check();
    await page.reload();
    await expect(checks.first()).toBeChecked();
    await expect(checks.nth(1)).not.toBeChecked();
    if (diagramNumber !== 1) await selectExercise(diagramNumber);
    await expect(fig.locator('.caps li').nth(2)).toBeVisible();
    await fits(page);
  });
}

test('one exercise at a time retains the active task through Back, reload and a direct visit', async ({page}) => {
  await page.setViewportSize({width:320,height:568});
  const path = '/course/llm/chapter-hand-off-unfinished-work';
  await page.goto(path);
  const chapter = page.locator('[data-review-path]');
  const current = chapter.locator('[data-coached]:visible');
  await expect(current.locator('h2')).toHaveId('lesson-1');
  await current.getByText('Get a hint',{exact:true}).click();
  await expect(current.locator('.recall p').first()).toBeHidden();
  await current.getByText('Compare your answer',{exact:true}).click();
  await expect(current.locator('.retry')).toContainText('R8');
  await current.locator('[data-practice-item]').check();
  await current.getByRole('link',{name:'Next exercise'}).press('Enter');
  await expect(current.locator('h2')).toHaveId('lesson-2');
  await expect(current.locator('h2')).toBeFocused();
  await page.goBack();
  await expect(current.locator('h2')).toHaveId('lesson-1');
  await expect(current.locator('[data-practice-item]')).toBeChecked();
  await page.goto(path+'#lesson-3');
  await expect(current.locator('h2')).toHaveId('lesson-3');
  await page.keyboard.press('End');
  await expect(current.locator('.exercise-nav')).toBeInViewport();
  await page.reload();
  await expect(current.locator('h2')).toHaveId('lesson-3');
  await page.goto('/course/llm/');
  await expect(page.locator('[data-resume="llm"]')).toHaveAttribute('href',/hand-off-unfinished-work#lesson-3$/);
  await page.goto(path);
  await expect(current.locator('h2')).toHaveId('lesson-3');
  await current.getByRole('link',{name:'Previous'}).click();
  await expect(current.locator('h2')).toHaveId('lesson-2');
  await fits(page);
});

test('a puzzle detour offers the return path to the originating lesson', async ({page})=>{
  await page.goto('/course/llm/');
  await page.getByText('More ways to practise').click();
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
    await expect(page.locator('[data-review-path] > [data-coached]:visible')).toHaveCount(4);
    const recall = page.locator('details.recall').first();
    await recall.locator('summary').click();
    await expect(recall.locator('p').first()).toBeVisible();
    await fits(page);
  });
});

const takeover = '/learning/agent-handoff';
test('the receiving engineer can reconsider a choice, keep the first score and restart',async ({page})=>{
  await page.setViewportSize({width:320,height:780});
  await page.goto(takeover);
  const scope = page.locator('[data-takeover]');
  const next = scope.locator('[data-advance] button');
  const first = scope.locator('[data-round]').first();
  const score = scope.locator('[data-final] h3');
  for (const withMiss of [true,false]) {
    await expect(first.getByRole('status')).toBeEmpty();
    for (const [i,answer] of [1,0,1,0].entries()) {
      const current = scope.locator('[data-round]').nth(i);
      await expect(scope.locator('[data-round]:visible')).toHaveCount(1);
      await expect(current).toBeVisible();
      if (i || !withMiss) await expect(current.locator('h3')).toBeFocused();
      const options = current.getByRole('button');
      if (withMiss && i===2) {
        await options.nth(1-answer).press('Space');
        await expect(current.getByRole('status')).toContainText('missing path');
        await expect(next).toBeHidden();
      }
      await options.nth(answer).press('Enter');
      await expect(current.getByRole('status')).toHaveText(await current.locator('[data-why]').textContent());
      await expect(options.first()).toBeDisabled();
      await fits(page);
      await next.click();
    }
    await expect(score).toBeFocused();
    await expect(score).toHaveText((withMiss?'3':'4')+' of 4 correct on the first try');
    await expect(scope.locator('[data-revisit]')).toContainText(withMiss?'test selection':'starting preview');
    await fits(page);
    await next.click();
  }
});

test('each of the nine guide rows points to a real exercise and a different Academy lesson',async ({page,request})=>{
  await page.goto(guide);
  const tables = page.locator('section[aria-labelledby=which-skill-do-you-need-today] table');
  const rows = tables.filter({hasText:'Check the tool'}).locator('tbody tr');
  await expect(tables.filter({hasText:'Stop case'}).locator('tbody tr')).toHaveCount(2);
  await expect(rows).toHaveCount(9);
  const academy = new Set();
  for (const row of await rows.all()) {
    const [practice,reference] = await row.locator('a').evaluateAll(as=>as.map(a=>a.href));
    expect(reference).toMatch(/^https:\/\/academy\.claude\.com\/courses\/claude-code-in-action\/[a-z-]+$/);
    academy.add(reference);
    const target = new URL(practice);
    expect(target.pathname).toMatch(/^\/course\/llm\/chapter-/);
    expect(target.hash).toMatch(/^#lesson-[1-4]$/);
    const response = await request.get(target.pathname);
    expect(response.ok()).toBeTruthy();
    expect(await response.text()).toContain('id="'+target.hash.slice(1)+'" data-practice-heading');
  }
  expect(academy.size).toBe(9);
  await fits(page);
});

test.describe('handoff evidence without a script',()=>{
  test.use({javaScriptEnabled:false});
  test('the written trace, local download and controls remain available',async ({page,request})=>{
    await page.goto(takeover);
    await expect(page.locator('[data-takeover]')).toBeHidden();
    await expect(page.locator('main')).toContainText('0 ran');
    await expect(page.locator('main')).toContainText('?? test_stop.py');
    const href = await page.locator('a[href$="handoff-proof.zip"]').first().getAttribute('href');
    const zip = await request.get(new URL(href,page.url()).pathname);
    expect((await zip.body()).subarray(0,4).toString('hex')).toBe('504b0304');
    await fits(page);
  });
});

test('revealing a step on a short phone keeps the diagram and new explanation in view',async ({page})=>{
  await page.setViewportSize({width:320,height:568});
  for (const chapter of ['hand-off-unfinished-work#lesson-2','steer-a-coding-session#lesson-1','automate-a-review-safely#lesson-3']) {
    await page.goto('/course/llm/chapter-'+chapter);
    const fig = page.locator('[data-review-path] figure.stepper');
    await fig.locator('.stepnav .next').first().click();
    await fig.locator('button[data-answer]').click();
    const show = fig.getByRole('button',{name:'Reveal next step'});
    await show.evaluate(el=>el.scrollIntoView({block:'center',behavior:'instant'}));
    await show.click();
    await expect(fig.locator('.stage')).toBeInViewport({ratio:0.99,timeout:1800});
    await expect(fig.locator('.caps li').nth(2)).toBeInViewport({ratio:0.99,timeout:1800});
  }
});

test.describe('a complete change from a new request to a rollout',()=>{
  test.use({javaScriptEnabled:false,reducedMotion:'reduce'});
  test('the seven decisions stay independent and the offline exercises are reachable',async ({page,request})=>{
    await page.setViewportSize({width:320,height:680});
    await page.goto('/course/llm/');
    await page.getByRole('link',{name:'Ship a feature with an agent'}).click();
    await expect(page).toHaveURL(/review-a-coding-agent#from-request-to-release$/);
    const section = page.locator('section[aria-labelledby=from-request-to-release]');
    await expect(section.locator('h3')).toHaveCount(7);
    const decisions = section.locator('details');
    await expect(decisions).toHaveCount(8);
    await expect(section.locator('details[open]')).toHaveCount(0);
    for(const [i,needle] of ['30 seconds','read-only','run.py P0','run.py P1','run.py P2','31 seconds','disable new writes','no upload'].entries()){
      const decision = decisions.nth(i);
      // Exercise the native, script-free keyboard path even on a short screen.
      const summary=decision.locator('summary');
      await summary.focus();
      await expect(summary).toBeFocused();
      await summary.press('Enter');
      await expect(decision.locator('p').first()).toBeVisible();
      await expect(decision).toContainText(needle);
      await fits(page);
    }
    for (const name of ['report-workshop','photo-feature']){
      const href = await page.locator('a[href$="'+name+'.zip"]').first().getAttribute('href');
      const zip = await request.get(new URL(href,page.url()).pathname);
      expect((await zip.body()).subarray(0,4).toString('hex')).toBe('504b0304');
    }
  });
});
