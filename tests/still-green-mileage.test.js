'use strict';

const { test, expect } = require('./fixtures');
const { evidence, weak, strict } = require('../_learning/experiments/mobile-retry/observed.json');
const runs = Object.fromEntries(evidence.map(run => [run.label, run]));
const total = run => new RegExp('\\b' + run.rows.reduce((sum, row) => sum + row.km, 0) + '\\s*km\\b', 'i');
const play = '/labs/still-green/#trip';
const sg = (page, id) => page.locator('#sg-' + id);
const choices = page => sg(page, 'choices').locator('button');

async function fresh(page) {
  await expect(page).toHaveURL(play);
  await expect(sg(page, 'receipt')).toBeVisible();
  await expect(sg(page, 'message')).toBeEmpty();
  for (const id of ['proof', 'next', 'share']) await expect(sg(page, id)).toBeHidden();
  await expect(choices(page)).toHaveText([/only 7\s*km/i, /only 14\s*km/i, /either/i]);
}

test('Mileage shows identical phone logs before revealing different SQLite totals', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 568 });
  await page.goto('/learning/one-tap-two-trips');
  await page.locator('a[href$="still-green/#trip"]').first().press('Enter');
  await fresh(page);
  expect(runs.lake.requests).toEqual(runs.port.requests);
  const log = await sg(page, 'receipt').innerText();
  expect(log.match(/trip-\d+/g)).toEqual(runs.port.requests.map(([, key]) => key));
  expect(log.match(/504|200/g)).toEqual(runs.port.requests.map(([status]) => String(status)));
  await expect(page.locator('#sg-check1, #sg-check2')).toContainText([/pass/i, /pass/i]);
  for (const index of [0, 1, 2]) {
    await choices(page).nth(index).press('Enter');
    await expect(sg(page, 'proof')).toBeVisible();
    for (const run of [runs.lake, runs.port]) {
      const card = sg(page, run.label);
      await expect(card).toBeVisible();
      const saved = evidence.findIndex(e=>e.label === run.label);
      expect(weak[saved]).toBe('passed');
      await expect(card.locator('th strong')).toHaveText(strict[saved] === 'passed' ? 'PASS' : 'FAIL');
      await expect(card.locator('td').last()).toHaveText(total(run));
      await expect(card.locator('td span')).toHaveText(run.rows.map(row => row.op));
    }
    for (const id of ['next', 'share']) await expect(sg(page, id)).toBeVisible({ visible: index === 2 });
  }
  const decision = sg(page, 'decision');
  const initial = await decision.textContent();
  for (const [button, run] of [['change', runs.hill], ['keep', runs.port], ['change', runs.hill]]) {
    await sg(page, button).press('Space');
    await expect(decision).toBeVisible();
    await expect(decision).toContainText(run.requests[1][1]);
    await expect(decision).toContainText(run.rows.map(row => row.op + ' (' + row.km + ' km)').join(' + '));
    await expect(decision).toContainText(total(run));
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  }
  await sg(page, 'restart').press('Enter');
  await fresh(page);
  await choices(page).last().press('Enter');
  await expect(decision).toHaveText(initial);
});

test('Mileage review shares the original prediction without keys, results or query parameters', async ({ page, baseURL }) => {
  await page.addInitScript(() => Object.defineProperty(navigator, 'clipboard', {
    value: { writeText: async link => { window.copied = link; } },
  }));
  await page.goto('/labs/still-green/?note=private#trip');
  await choices(page).last().click();
  const initial = await sg(page, 'decision').textContent();
  await sg(page, 'change').click();
  await sg(page, 'next').click();
  await expect(page).toHaveURL(/#review-trip$/);
  await expect(sg(page, 'proof')).toBeHidden();
  const saved = sg(page, 'builds').locator('.sg-source');
  expect(await saved.nth(1).innerText()).toBe(await saved.last().innerText());
  await choices(page).first().click();
  await expect(sg(page, 'builds').locator('strong')).toHaveText(['Allowed', 'Allowed', 'Caught']);
  await sg(page, 'share').click();
  await expect(sg(page, 'copied')).toHaveAttribute('data-variant', 'success');
  const link = await page.evaluate(() => window.copied);
  expect(link).toBe(new URL(play, baseURL).href);
  await page.goBack();
  await expect(sg(page, 'receipt')).toBeVisible();
  await choices(page).last().click();
  await expect(sg(page, 'decision')).toHaveText(initial);
  await page.goto('about:blank');
  await page.goto(link);
  await fresh(page);
});

test('Mileage identifies the optional retry and lets a reader go straight to round two', async ({page})=>{
  await page.setViewportSize({width:360,height:720});
  await page.goto('/labs/still-green/?analytics=off#trip');
  await page.evaluate(()=>document.fonts.ready);
  await choices(page).last().press('Enter');
  const next=sg(page,'next');
  await expect(next).toHaveAccessibleName(/Round 2 of 2.*test/i);
  await expect(sg(page,'try-retry')).toContainText('Optional');
  await expect(sg(page,'decision')).toBeEmpty();
  await expect(next).toBeInViewport({ratio:0.99});
  await expect(sg(page,'message')).toBeInViewport({ratio:0.99});
  await next.click();
  await expect(page).toHaveURL(/\?analytics=off#review-trip$/);
  await expect(sg(page,'phase')).toContainText('Round 2 of 2');
  await expect(sg(page,'builds')).toBeVisible();
  await expect(sg(page,'message')).toBeEmpty();
});

test('After Mileage, a cart rule must allow two taps and suppress a retry', async ({page})=>{
  await page.setViewportSize({width:320,height:568});
  await page.goto('/labs/still-green/?analytics=off#trip');
  const cart=sg(page,'cart');
  const toggle=cart.locator('summary');
  const feedback=sg(page,'cart-result');
  await choices(page).last().press('Enter');
  await expect(cart).toBeHidden();
  await sg(page,'next').press('Enter');
  await choices(page).nth(1).press('Enter');
  await expect(cart).toBeHidden();
  await choices(page).first().press('Enter');
  await expect(toggle).toBeInViewport({ratio:0.99});
  await toggle.press('Enter');
  await expect(sg(page,'cart-runs')).toBeHidden();
  await expect(feedback).toBeEmpty();
  const buttons=cart.getByRole('button');
  await expect(buttons).toHaveText([/product/i,/tap/i,/request/i]);
  const cells=sg(page,'cart-runs').locator('tbody td');
  for(const [index, expected, explanation] of [
    [0,['M +1','M +0','1','1','M +1','M +0','1','2'],/second tap/i],
    [2,['A +1','B +1','2','1','A +1','B +1','2','2'],/retry/i],
    [1,['A +1','A +0','1','1','A +1','B +1','2','2'],/retry/i],
    [0,['M +1','M +0','1','1','M +1','M +0','1','2'],/second tap/i]
  ]){
    await buttons.nth(index).press('Space');
    await expect(buttons.nth(index)).toBeFocused();
    await expect(cart.locator('button[aria-pressed=true]')).toHaveCount(1);
    await expect(buttons.nth(index)).toHaveAttribute('aria-pressed','true');
    await expect(cells).toHaveText(expected);
    await expect(feedback).toHaveAttribute('data-variant',index===1?'success':'error');
    await expect(feedback).toContainText(explanation);
    await expect(feedback).toBeInViewport({ratio:0.99});
    expect(await page.evaluate(()=>document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  }
  await sg(page,'next').click();
  await expect(page).toHaveURL(/analytics=off#orders$/);
  await expect(cart).toBeHidden();
  await page.goBack();
  await expect(cart).toBeHidden();
  await choices(page).first().click();
  await expect(toggle).toBeVisible();
  await expect(cart.locator('details')).not.toHaveAttribute('open','');
  await toggle.click();
  await expect(feedback).toBeEmpty();
  await expect(sg(page,'cart-runs')).toBeHidden();
  await expect(cart.locator('button[aria-pressed=true]')).toHaveCount(0);
});

test('Mileage keeps keyboard focus visible on short screens and with larger text', async ({page})=>{
  for (const [width, height, size] of [[740,320,100], [320,568,125]]) {
    await page.setViewportSize({width,height});
    await page.goto('/labs/still-green/?analytics=off#review-trip');
    await page.evaluate(percent=>{document.documentElement.style.fontSize=percent+'%';},size);
    await page.evaluate(()=>document.fonts.ready);
    const answer=choices(page).first();
    await answer.press('Enter');
    await expect(answer).toBeFocused();
    await expect(answer).toBeInViewport({ratio:0.99,timeout:1400});
    await expect(sg(page,'message')).toBeInViewport();
    await sg(page,'cart').locator('summary').press('Enter');
    for (const rule of ['request','tap']) {
      const button=sg(page,rule);
      await button.press('Enter');
      await expect(button).toBeFocused();
      await expect(button).toBeInViewport({ratio:0.99,timeout:1400});
      await expect(sg(page,'cart-result')).toBeInViewport();
    }
    await page.goto('about:blank');
  }
});
