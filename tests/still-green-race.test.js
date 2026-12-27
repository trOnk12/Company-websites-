'use strict';

const { test, expect } = require('./fixtures');
const lab = '/labs/still-green/';
const sg = (page, id) => page.locator('#sg-' + id);
const choices = page => sg(page, 'choices').locator('button');
const driver = { A: 'ada', B: 'ben' };

async function play(page, order) {
  for (const turn of order) await sg(page, driver[turn]).click();
}

async function expectReplies(page, prefix, ada, ben) {
  await expect(sg(page, prefix + '-a')).toContainText(ada);
  await expect(sg(page, prefix + '-b')).toContainText(ben);
}

async function fits(page) {
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
}

// Each driver checks once and then attempts to book. These are all six legal orders.
for (const [order, owner, exposed] of [
  ['AABB', 'Ada', false], ['BBAA', 'Ben', false],
  ['ABAB', 'Ada', true],  ['ABBA', 'Ben', true],
  ['BAAB', 'Ada', true],  ['BABA', 'Ben', true],
]) {
  test(order + ' keeps the first successful booking and checks both phone replies', async ({ page }) => {
    await page.goto(lab);
    await expect(sg(page, 'owner')).toContainText(/free/i);
    await play(page, order);
    await expect(sg(page, 'owner')).toContainText(owner);
    const ada = owner === 'Ada' ? 'Booked' : 'Full';
    const ben = owner === 'Ben' ? 'Booked' : 'Full';
    await expectReplies(page, 'phone', exposed ? 'Booked' : ada, exposed ? 'Booked' : ben);
    for (const check of ['check1', 'check2']) await expect(sg(page, check)).toContainText(/pass/i);
    await expect(sg(page, 'message')).toHaveAttribute('data-variant', exposed ? 'success' : 'error');
    for (const id of ['next', 'share']) await expect(sg(page, id)).toBeVisible({ visible: exposed });
    if (!exposed) return;

    await sg(page, 'next').click();
    await expect(page).toHaveURL(lab + '#review-race');
    await expect(sg(page, 'replay')).toBeHidden();
    await choices(page).nth(1).click();
    await expect(sg(page, 'replay')).toBeVisible();
    await expectReplies(page, 'fixed', ada, ben);
  });
}

test('undo rewinds the booking and each distinct winning order counts once across visits', async ({ page }) => {
  await page.goto(lab + '#race');
  await play(page, 'ABAB');
  await sg(page, 'undo').click();
  await expect(sg(page, 'owner')).toContainText('Ada');
  await expect(sg(page, 'share')).toBeHidden();
  await expect(sg(page, 'next')).toBeHidden();
  await sg(page, 'undo').click();
  await expect(sg(page, 'owner')).toContainText(/free/i);
  await play(page, 'BA');
  await expect(sg(page, 'owner')).toContainText('Ben');
  await expect(sg(page, 'found')).toContainText('2 of 4');
  await page.reload();
  for (const [order, total] of [['ABBA', 2], ['BBAA', 2], ['BABA', 3], ['BAAB', 4]]) {
    await sg(page, 'restart').click();
    await play(page, order);
    await expect(sg(page, 'found')).toContainText(total + ' of 4');
  }
});

test('Back restores the original review after solving a different order', async ({ page }) => {
  await page.goto(lab + '#race');
  for (const order of ['BABA', 'BAAB']) {
    await play(page, order);
    await sg(page, 'next').click();
    await choices(page).nth(1).click();
    if (order === 'BABA') await sg(page, 'again').click();
  }
  await expectReplies(page, 'fixed', 'Booked', 'Full');
  await page.goBack();
  await expect(page).toHaveURL(lab + '#race');
  await page.goBack();
  await expect(page).toHaveURL(lab + '#review-race');
  await choices(page).nth(1).click();
  await expect(sg(page, 'replay-moves')).toHaveText('Ben → Ada → Ben → Ada');
  await expectReplies(page, 'fixed', 'Full', 'Booked');
});

test('clearing orders in a second tab removes them from the open game', async ({ page, context }) => {
  await page.goto(lab);
  await play(page, 'ABBA');
  await expect(sg(page, 'found')).toContainText('1 of 4');
  const other = await context.newPage();
  await other.goto(lab);
  await sg(other, 'history').locator('summary').click();
  await sg(other, 'clear').click();
  await expect(sg(page, 'found')).toContainText('0 of 4');
  await expect(sg(page, 'history')).toBeHidden();
  await other.close();
  await sg(page, 'restart').click();
  await play(page, 'BAAB');
  await expect(sg(page, 'found')).toContainText('1 of 4');
});

test('both sharing directions omit private queries and moves, and open fresh rounds', async ({ page, baseURL }) => {
  await page.addInitScript(() => Object.defineProperty(navigator, 'clipboard', {
    value: { writeText: async text => { window.copied = text; } },
  }));
  await page.setViewportSize({ width: 320, height: 640 });
  await page.goto(lab + '?note=private#race');
  await page.evaluate(() => document.fonts.ready);
  await fits(page);
  await play(page, 'ABBA');
  await fits(page);
  await sg(page, 'share').click();
  await expect(sg(page, 'copied')).toHaveAttribute('data-variant', 'success');
  const url = new URL(lab + '#review-race', baseURL).href;
  expect(await page.evaluate(() => window.copied)).toBe(url);
  await sg(page, 'next').click();
  await choices(page).nth(1).click();
  await sg(page, 'share').click();
  await expect(sg(page, 'copied')).toHaveAttribute('data-variant', 'success');
  const challenge = await page.evaluate(() => window.copied);
  expect(challenge).toBe(new URL(lab + '#race', baseURL).href);
  await page.goto(challenge);
  await expect(sg(page, 'owner')).toContainText(/free/i);
  await expect(sg(page, 'order').locator('[data-driver]')).toHaveCount(0);
  await expect(sg(page, 'next')).toBeHidden();
  await page.goto('about:blank');
  await page.goto(url);
  await expect(sg(page, 'message')).toBeEmpty();
  await expect(sg(page, 'ada')).toBeHidden();
  await expect(sg(page, 'builds')).toBeVisible();
  for (const index of [0, 2]) {
    await choices(page).nth(index).click();
    await expect(sg(page, 'message')).toHaveAttribute('data-variant', 'error');
    await expect(sg(page, 'next')).toBeHidden();
    await expect(sg(page, 'replay')).toBeHidden();
  }
  await choices(page).nth(1).click();
  await expectReplies(page, 'fixed', 'Booked', 'Full');
  await fits(page);
  await sg(page, 'next').click();
  await expect(page).toHaveURL(lab + '#search');
  await expect(sg(page, 'replay')).toBeHidden();
  await expect(sg(page, 'search')).toBeVisible();
});

test('keyboard play ignores an extra turn and works with browser storage blocked', async ({ page }) => {
  await page.addInitScript(() => Object.defineProperty(window, 'localStorage', {
    get() { throw new DOMException('Denied', 'SecurityError'); },
  }));
  await page.goto(lab);
  const ada = sg(page, 'ada');
  const ben = sg(page, 'ben');
  await expect(ada).toHaveAccessibleName(/Ada/i);
  await expect(ben).toHaveAccessibleName(/Ben/i);
  await ada.press('Enter');
  await ben.press('Space');
  await ada.press('Enter');
  await expect(ada).toHaveAttribute('aria-disabled', 'true');
  await ada.press('Space');
  await expect(sg(page, 'next')).toBeHidden();
  await ben.press('Enter');
  await expect(sg(page, 'message')).toHaveRole('status');
  await expect(sg(page, 'found')).toContainText('1 of 4');
  await sg(page, 'next').press('Enter');
  await expect(sg(page, 'title')).toBeFocused();
  await choices(page).nth(1).press('Space');
  await expect(sg(page, 'replay')).toBeVisible();
});

test('the phones themselves are playable at 320px and undo restores the exact previous action', async ({page}) => {
  await page.setViewportSize({ width: 320, height: 568 });
  await page.goto(lab);
  const ada = sg(page, 'handset-a');
  const ben = sg(page, 'handset-b');
  await expect(ada).toBeInViewport({ratio: 0.99});
  await expect(ada).toHaveAccessibleName(/Ada.*Ready.*Check/);
  await ada.click();
  await expect(ada).toHaveAccessibleName(/Ada.*Saw free.*Book/);
  await ben.click();
  await ben.click();
  await expect(sg(page, 'owner')).toHaveText('Ben');
  await sg(page, 'undo').click();
  await expect(sg(page, 'owner')).toHaveText('Free');
  await expect(sg(page, 'ben')).toBeFocused();
  await ada.click();
  await ben.click();
  await expect(sg(page, 'owner')).toHaveText('Ada');
  await expect(sg(page, 'message')).toHaveAttribute('data-variant','success');
  await expect(sg(page, 'share')).toBeInViewport({ratio:0.99});
});

test('the explanation follows each decision, undo and restart', async ({page}) => {
  await page.goto(lab);
  const story = sg(page, 'story');
  await expect(story).toContainText('last parking spot');
  await play(page, 'B');
  await expect(story).toContainText('Ben saw a free spot');
  await play(page, 'A');
  await expect(story).toContainText('spot is still empty');
  await play(page, 'A');
  await expect(story).toContainText('Ada got the spot. Ben still sees');
  await sg(page, 'undo').click();
  await expect(story).toContainText('spot is still empty');
  await play(page, 'BA');
  await expect(story).toContainText('one name on it, Ben');
  await expect(sg(page, 'message')).toContainText('couldn’t add Ada');
  await sg(page, 'restart').click();
  await expect(story).toContainText('last parking spot');
  await play(page, 'AA');
  await expect(story).toContainText('Ben hasn’t checked yet');
  await play(page, 'B');
  await expect(story).toContainText('Ben checked after the booking');
});

test('switching phones keeps the next tap in the same place', async ({page}) => {
  for (const width of [320, 375, 1280]) {
    await page.setViewportSize({width, height:800});
    await page.goto(lab);
    await page.evaluate(() => document.fonts.ready);
    const phone = sg(page, 'handset-a');
    const before = await phone.boundingBox();
    for (const id of ['a','b','b']) {
      await sg(page, 'handset-' + id).click();
      const after = await phone.boundingBox();
      expect(Math.abs(after.y - before.y)).toBeLessThan(1);
    }
  }
});
