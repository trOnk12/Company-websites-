'use strict';

const { test, expect } = require('./fixtures');
const { orders } = require('../_learning/experiments/order-cache/observed.json');
const lab = '/labs/still-green/';
const play = lab + '#orders', review = lab + '#review-orders';
const sg = (page, id) => page.locator('#sg-' + id);
const choices = page => sg(page, 'choices').locator('button');
const item = { '41': 'jacket', '42': 'shoes' };
const answer = record => new RegExp(item[record.id] + '.*' + record.value, 'is');

async function fits(page) {
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
}

// Keep the final request fixed and change only the first one. Compare the reply
// to the recorded handoff, which can carry the status of a different order.
for (const mode of ['forward', 'reverse', 'repeat_forward', 'repeat_reverse']) {
  test('Orders replays both lookups and their source · ' + mode, async ({ page }) => {
    const [first, second] = orders[mode + '_shared'];
    const repaired = orders[mode + '_separate'][1];
    const exposed = second.checked === null;
    await page.setViewportSize({ width: 320, height: 568 });
    await page.goto(play);
    await page.evaluate(() => document.fonts.ready);
    await expect(sg(page, 'nav').locator('a[href="#orders"]')).toHaveAttribute('aria-current', 'true');
    await fits(page);
    await sg(page, item[first.asked]).click();
    await expect(sg(page, 'shop-answer')).toContainText(answer(first.sent));
    await expect(sg(page, 'next')).toBeHidden();
    await expect(sg(page, 'share')).toBeHidden();
    await sg(page, item[second.asked]).click();
    await expect(sg(page, 'shop-answer')).toContainText(answer(second.sent));
    await expect(sg(page, 'shop-reason')).toContainText(/sav|reus|cop|repeat|remember|earlier/i);
    await expect(page.locator('#sg-check1, #sg-check2')).toContainText([/pass/i, /pass/i]);
    await expect(sg(page, 'message')).toHaveAttribute('data-variant', exposed ? 'success' : 'error');
    await expect(sg(page, 'alternate')).toBeVisible({ visible: exposed });
    for (const id of ['next', 'share']) await expect(sg(page, id)).toBeVisible({ visible: exposed });
    await fits(page);
    if (!exposed) {
      await sg(page, 'retry-button').click();
      await expect(sg(page, 'message')).toBeEmpty();
      await sg(page, item[second.asked === '41' ? '42' : '41']).click();
      await sg(page, item[second.asked]).click();
      await expect(sg(page, 'message')).toHaveAttribute('data-variant', 'success');
      await sg(page, 'restart').click();
      await expect(sg(page, 'next')).toBeHidden();
      await expect(sg(page, 'message')).toBeEmpty();
      return;
    }
    // Keep the last question and account-only rule. Only the first item changes.
    const control = orders['repeat_' + mode + '_shared'][1];
    expect(control.asked).toBe(second.asked);
    await sg(page, 'alternate').locator('summary').press('Enter');
    await expect(sg(page, 'pairs')).toBeHidden();
    await sg(page, second.sent.value.toLowerCase()).press('Space');
    await expect(sg(page, 'alternate-reason')).toHaveAttribute('data-variant', 'error');
    await sg(page, control.sent.value.toLowerCase()).press('Enter');
    await expect(sg(page, 'alternate-reason')).toHaveAttribute('data-variant', 'success');
    const pair = sg(page, 'pairs').locator('tbody tr');
    await expect(pair.locator('td:nth-child(2)')).toHaveText([new RegExp(item[second.asked], 'i'), new RegExp(item[control.asked], 'i')]);
    await expect(pair.locator('td:nth-child(3)')).toHaveText([second.sent.value, control.sent.value]);
    await fits(page);
    await sg(page, 'next').click();
    await expect(page).toHaveURL(review);
    await expect(sg(page, 'alternate')).toBeHidden();
    const rows = page.locator('#sg-builds > div');
    await expect(rows).toContainText([/should pass/i, /should pass/i, /should fail/i]);
    await expect(sg(page, 'shop-fix')).toBeHidden();
    await fits(page);
    for (const index of [0, 1, 2]) {
      await choices(page).nth(index).click();
      const solved = index === 2;
      if (index === 0) await expect(rows).toContainText([/allowed/i, /allowed/i, /missed/i]);
      if (index === 1) {
        await expect(rows.filter({ hasText: /false alarm/i })).toHaveCount(1);
        await expect(rows.last()).toContainText(/caught/i);
      }
      if (solved) await expect(rows).toContainText([/allowed/i, /allowed/i, /caught/i]);
      await expect(sg(page, 'message')).toHaveAttribute('data-variant', solved ? 'success' : 'error');
      await expect(sg(page, 'shop-fix')).toBeVisible({ visible: solved });
      await expect(sg(page, 'next')).toBeVisible({ visible: solved });
      await fits(page);
    }
    await expect(sg(page, 'shop-fix')).toContainText(answer(repaired.sent));
    await sg(page, 'shop-fix').locator('summary').click();
    await expect(sg(page, 'shop-test')).toContainText(JSON.stringify([first.asked, second.asked]));
    await fits(page);
    await sg(page, 'next').click();
    await expect(page).toHaveURL(lab + '#race');
    await expect(sg(page, 'shop-fix')).toBeHidden();
    await page.goBack();
    await expect(page).toHaveURL(review);
    await expect(sg(page, 'message')).toBeEmpty();
    await choices(page).last().click();
    await expect(sg(page, 'shop-fix')).toContainText(answer(repaired.sent));
    await sg(page, 'restart').click();
    await expect(page).toHaveURL(play);
    await expect(sg(page, 'shop-fix')).toBeHidden();
    await expect(sg(page, 'message')).toBeEmpty();
  });
}

test('the course search opens the specific challenge directly', async ({ page }) => {
  await page.goto('/course/');
  await page.getByRole('searchbox').fill('jacket');
  await page.locator('.catalog-search a[href="../labs/still-green/#orders"]').click();
  await expect(page).toHaveURL(play);
  await expect(sg(page, 'jacket')).toBeVisible();
});

test('the article opens Orders and the keyboard can share a fresh review without the sequence', async ({page, baseURL}) => {
  await page.addInitScript(() => Object.defineProperty(navigator, 'clipboard', {
    value: { writeText: async text => { window.copied = text; } },
  }));
  await page.goto('/learning/ai-agent-mcp-queue');
  await page.locator('a[href$="still-green/#orders"]').first().click();
  await expect(page).toHaveURL(play);
  await page.goto(lab + '?note=private#orders');
  await sg(page, 'shoes').press('Enter');
  await sg(page, 'jacket').press('Space');
  await sg(page, 'share').press('Enter');
  await expect(sg(page, 'copied')).toHaveAttribute('data-variant', 'success');
  const link = await page.evaluate(() => window.copied);
  expect(link).toBe(new URL(review, baseURL).href);
  await page.goto('about:blank');
  await page.goto(link);
  await expect(sg(page, 'message')).toBeEmpty();
  await expect(sg(page, 'shop-fix')).toBeHidden();
  await expect(sg(page, 'choices').locator('button:visible')).toHaveCount(3);
  await choices(page).last().press('Enter');
  await expect(sg(page, 'shop-fix')).toContainText(answer(orders.forward_separate[1].sent));
  await choices(page).first().press('Space');
  await expect(sg(page, 'shop-fix')).toBeHidden();
  await expect(sg(page, 'next')).toBeHidden();
});

test.describe('Orders without JavaScript', () => {
  test.use({ javaScriptEnabled: false });
  test('the worked example remains readable on a direct link', async ({ page }) => {
    await page.goto(play);
    await expect(sg(page, 'game')).toBeHidden();
    const example = sg(page, 'fallback').locator('details');
    await example.locator('summary').click();
    for (const word of [/jacket/i, /shoes/i, /shipped/i, /pack/i]) {
      await expect(example).toContainText(word, { useInnerText: true });
    }
  });
});
