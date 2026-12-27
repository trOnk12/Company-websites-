'use strict';

const { test, expect } = require('./fixtures');
const lab = '/labs/still-green/';

async function expectUnanswered(page) {
  await expect(page.locator('#sg-fallback')).toBeHidden();
  await expect(page.locator('#sg-choices button[aria-pressed=false]:visible')).toHaveCount(3);
  await expect(page.locator('#sg-message')).toBeEmpty();
  await expect(page.locator('#sg-next')).toBeHidden();
  await expect(page.locator('#sg-share')).toBeHidden();
  await expect(page.locator('#sg-debrief')).toBeHidden();
  await expect(page.locator('#sg-link')).toBeHidden();
}

test('the homepage and Software testing section open Still Green', async ({ page }) => {
  for (const [path, section] of [['/', 'main'], ['/course/', '#foundations'], ['/course/', '#labs']]) {
    await page.goto(path);
    await page.locator(section).getByRole('link', { name: /still green/i }).click();
    await expect(page).toHaveURL(lab);
    await expect(page.locator('#sg-title')).toContainText(/one spot/i);
    await expect(page.locator('#sg-ada')).toBeVisible();
    await expect(page.locator('#sg-message')).toBeEmpty();
  }
  await page.goto('/course/');
  await page.getByRole('searchbox').fill('Still Green');
  await page.locator('.catalog-search a[href="../labs/still-green/"]').click();
  await expect(page).toHaveURL(lab);
  await expect(page.locator('#sg-owner')).toHaveText('Free');
  await expect(page.locator('#sg-moves')).toBeVisible();
});

test('Search and Mileage distinguish failed checks, uncertain outcomes, false alarms and missed bugs', async ({ page }) => {
  await page.goto(lab + '#search');
  const checks = page.locator('#sg-check1, #sg-check2');
  const builds = page.locator('#sg-builds');
  const message = page.locator('#sg-message');
  const next = page.locator('#sg-next');
  await expect(message).toHaveRole('status');

  // Try both distractors before solving each round. The first two builds are valid.
  const rounds = [
    { title: /search/i, attempts: [
      [/magnifying glass/i, [/fail/i, /pass/i], /icon|glass|screenshot|pixel/i],
      [/tap/i, [/pass/i, /fail/i], /tap|open/i],
      [/name|label/i, [/pass/i, /pass/i], /label|name/i],
    ] },
    { title: /name|label/i, review: true, attempts: [
      [/icon/i, [/allowed/i, /false alarm/i, /caught/i], /icon|button/i],
      [/button.s own/i, [/false alarm/i, /allowed/i, /caught/i], /icon|button/i],
      [/merges/i, [/allowed/i, /allowed/i, /caught/i], /merged|semantics/i],
    ] },
    { title: /7\s*km|trip|drive/i, trip: true, attempts: [
      [/7 km/i, [/pass/i, /pass/i], /accepts/i],
      [/14 km/i, [/pass/i, /pass/i], /skips/i],
      [/either/i, [/pass/i, /pass/i], /both totals/i],
    ] },
    { title: /km|trip|drive/i, review: true, attempts: [
      [/driver/i, [/allowed/i, /false alarm/i, /caught/i], /driver|second|two/i],
      [/reply|response/i, [/allowed/i, /allowed/i, /missed/i], /success|reply|response|200/i],
      [/trip ID/i, [/allowed/i, /allowed/i, /caught/i], /trip|drive|ID/i],
    ] },
  ];

  for (const { title, attempts, review = false, trip = false } of rounds) {
    await expect(page.locator('#sg-title')).toContainText(title);
    await expectUnanswered(page);
    await expect(builds).toBeVisible({ visible: review });
    await expect(checks.first()).toBeVisible({ visible: !review });
    await expect(page.locator('#sg-search')).toBeVisible({ visible: !review && !trip });
    await expect(page.locator('#sg-receipt')).toBeVisible({ visible: trip });
    for (const [i, [name, results, feedback]] of attempts.entries()) {
      const solved = i === attempts.length - 1;
      const button = page.locator('#sg-choices').getByRole('button', { name });
      await button.click();
      await expect(button).toHaveAttribute('aria-pressed', 'true');
      await expect(page.locator('#sg-choices button[aria-pressed=true]')).toHaveCount(1);
      await expect(review ? page.locator('#sg-builds > div') : checks).toContainText(results);
      if (trip) await expect(page.locator('#sg-proof')).toContainText(/14 km.*7 km/s);
      await expect(message).toContainText(feedback);
      await expect(message).toHaveAttribute('data-variant', solved ? 'success' : 'error');
      await expect(next).toBeVisible({ visible: solved });
      await expect(page.locator('#sg-share')).toBeVisible({ visible: solved });
      await expect(page.locator('#sg-debrief')).toBeVisible({ visible: solved && review });
    }
    await next.click();
    await expect(page.locator('#sg-title')).toBeFocused();
  }
  await expect(page).toHaveURL(lab + '#orders');
  await page.locator('#sg-jacket').click();
  await page.locator('#sg-shoes').click();
  await next.click();
  await page.locator('#sg-choices button').nth(2).click();
  await next.click();
  await expect(page.locator('#sg-title')).toContainText(/one spot/i);
  await expect(page.locator('#sg-message')).toBeEmpty();
  await expect(page.locator('#sg-next')).toBeHidden();
  await expect(page.locator('#sg-owner')).toHaveText('Free');
});

test('unknown fragments start at Search and keyboard users can retry and advance', async ({ page }) => {
  await page.goto(lab + '#review-unknown');
  await expect(page.locator('#sg-title')).toContainText(/search/i);
  const choices = page.locator('#sg-choices button');
  await choices.first().focus();
  await page.keyboard.press('Tab');
  await expect(choices.nth(1)).toBeFocused();
  await page.keyboard.press('Space');
  await expect(choices.nth(1)).toBeFocused();
  await expect(page.locator('#sg-next')).toBeVisible();
  await page.keyboard.press('Tab');
  await page.keyboard.press('Enter');
  await expect(choices.last()).toHaveAttribute('aria-pressed', 'true');
  await expect(page.locator('#sg-next')).toBeHidden();
  await expect(page.locator('#sg-share')).toBeHidden();
  await page.keyboard.press('Shift+Tab');
  await page.keyboard.press('Enter');
  await page.keyboard.press('Tab');
  await page.keyboard.press('Tab');
  await expect(page.locator('#sg-next')).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(page.locator('#sg-title')).toBeFocused();
  await expect(page.locator('#sg-builds')).toBeVisible();
  await expectUnanswered(page);
});

for (const [key, start, edit, symptom, answer] of [
  ['search', '#search', 1, /name|label/i, 2],
  ['trip', '#trip', 2, /km|trip|drive/i, 0],
]) {
  test('sharing ' + key + ' opens the unsolved review for another player', async ({ page, baseURL }) => {
    await page.addInitScript(() => {
      Object.defineProperty(navigator, 'clipboard', { value: {
        writeText: async text => { window.copied = text; },
      } });
    });
    await page.setViewportSize({ width: 375, height: 740 });
    await page.goto(lab + '?note=private' + start);
    await page.evaluate(() => document.fonts.ready);
    await page.locator('#sg-choices button').nth(edit).click();
    await expect(page.locator('#sg-share')).toBeInViewport({ ratio: 0.99 });
    await page.locator('#sg-share').click();
    await expect(page.locator('#sg-copied')).toBeInViewport({ ratio: 0.99 });
    const url = new URL(lab + '#review-' + key, baseURL).href;
    await expect(page.locator('#sg-copied')).toHaveAttribute('data-variant', 'success');
    expect(await page.evaluate(() => window.copied)).toBe(url);
    await expect(page.locator('#sg-link')).toBeHidden();

    await page.goto('about:blank');
    await page.goto(url);
    await expectUnanswered(page);
    await expect(page.locator('#sg-title')).toContainText(symptom);
    await expect(page.locator('.sg-intro')).not.toContainText(/merged|one row per trip ID/i);
    await expect(page.locator('#sg-builds')).toBeVisible();
    await expect(page.locator('#sg-builds > div')).toContainText([/should pass/i, /should pass/i, /should fail/i]);
    await page.locator('#sg-choices button').nth(answer).click();
    await expect(page.locator('#sg-next')).toBeVisible();
    await expect(page.locator('#sg-' + key + '-links')).toBeVisible();
  });
}

test('skipping the header preserves the review link and Back restores an unsolved review', async ({ page }) => {
  const review = lab + '#review-trip';
  await page.goto(review);
  await page.locator('.skip-link').press('Enter');
  await expect(page.locator('main')).toBeFocused();
  await expect(page).toHaveURL(review);
  await page.locator('#sg-choices button').first().click();
  await expect(page.locator('#sg-next')).toBeVisible();
  await page.locator('#sg-nav a[href="#search"]').click();
  await expect(page.locator('#sg-search')).toBeVisible();
  await expectUnanswered(page);
  await page.goBack();
  await expect(page).toHaveURL(review);
  await expect(page.locator('#sg-builds')).toBeVisible();
  await expect(page.locator('#sg-title')).toContainText(/km|trip|drive/i);
  await expectUnanswered(page);
});

test('retrying a denied copy replaces stale feedback and restart clears the link', async ({ page, baseURL }) => {
  await page.addInitScript(() => {
    Object.defineProperty(navigator, 'clipboard', { value: {
      writeText: async () => {
        if (!window.canCopy) throw new DOMException('Denied', 'NotAllowedError');
      },
    } });
  });
  await page.goto(lab + '#trip');
  await page.locator('#sg-choices button').nth(2).click();
  const share = page.locator('#sg-share');
  const status = page.locator('#sg-copied');
  const link = page.locator('#sg-link');
  for (const allowed of [false, true, false]) {
    await page.evaluate(value => { window.canCopy = value; }, allowed);
    await share.click();
    await expect(status).toHaveAttribute('data-variant', allowed ? 'success' : 'error');
    await expect(link).toBeVisible({ visible: !allowed });
    if (!allowed) {
      await expect(link).toBeFocused();
      await expect(link).toHaveJSProperty('readOnly', true);
      await expect(link).toHaveValue(new URL(lab + '#review-trip', baseURL).href);
    }
  }
  await page.locator('#sg-restart').click();
  await expectUnanswered(page);
  await expect(page.locator('#sg-receipt')).toBeVisible();
  await expect(page.locator('#sg-proof')).toBeHidden();
});

test('the choices and results fit a 320 px screen in every round', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 680 });
  await page.goto(lab + '#search');
  await page.evaluate(() => document.fonts.ready);
  for (const answer of [1, 2, 2, 0]) {
    await page.locator('#sg-choices button').nth(answer).click();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
    await page.locator('#sg-next').click();
  }
});

test.describe('without JavaScript', () => {
  test.use({ javaScriptEnabled: false });
  test('both examples remain readable and inactive controls stay hidden', async ({ page }) => {
    await page.goto(lab);
    const examples = page.locator('#sg-fallback details');
    await expect(examples).toBeVisible();
    await expect(examples).not.toHaveAttribute('open');
    await examples.locator('summary').click();
    await expect(examples).toContainText(/merged/i, { useInnerText: true });
    await expect(examples).toContainText(/14\s*km/i, { useInnerText: true });
    await expect(page.locator('#sg-game')).toBeHidden();
    await expect(page.locator('#sg-nav')).toBeHidden();
  });
});

test('only fixed milestones are counted once and visit preferences are respected', async ({ page, request }) => {
  const hits = [];
  const origin = 'https://pachulski.dev';
  await page.addInitScript(() => {
    Object.defineProperty(navigator, 'webdriver', { get: () => false });
    Object.defineProperty(navigator, 'doNotTrack', { get: () => location.search.includes('dnt=1') ? '1' : null });
    Object.defineProperty(navigator, 'globalPrivacyControl', { get: () => location.search.includes('gpc=1') });
    if (location.search.includes('local=off')) localStorage.setItem('pachulski:analytics', 'off');
    if (location.search.includes('blocked=1')) {
      Object.defineProperty(window, 'localStorage', { get() { throw new Error('Storage disabled'); } });
    }
    Object.defineProperty(navigator, 'clipboard', { value: { writeText: async () => {} } });
  });
  // Mirror the production origin locally and capture every pixel before it can leave the test.
  await page.route('**/*', async route => {
    const url = new URL(route.request().url());
    if (url.origin === origin) return route.fulfill({ response: await request.get(url.pathname) });
    if (url.origin !== 'https://tronk12.goatcounter.com') return route.abort();
    hits.push({ params: url.searchParams, ref: route.request().headers().referer });
    return route.fulfill({ status: 200, body: '' });
  });
  const choose = index => page.locator('#sg-choices button').nth(index).click();
  await page.goto(origin + lab + '?private=SECRET#trip');
  await choose(1);
  await choose(2);
  await page.locator('#sg-share').click();
  await page.locator('#sg-next').click();
  const counted = path => hits.filter(hit => hit.params.get('p') === 'still-green/' + path + '/trip').length;
  await expect.poll(() => counted('review-enter')).toBe(1);
  expect(counted('review-start')).toBe(0);
  await choose(0);
  await page.locator('#sg-cart summary').click();
  await page.locator('#sg-request').click();
  await expect.poll(() => counted('cart-start')).toBe(1);
  expect(counted('cart-solved')).toBe(0);
  await page.locator('#sg-tap').click();
  await page.locator('#sg-product').click();
  await page.locator('#sg-tap').click();
  await expect.poll(() => counted('cart-solved')).toBe(1);
  // A teammate opens the link in a fresh document. A fragment change alone stays on the page.
  await page.goto('about:blank');
  await page.goto(origin + lab + '?private=SECRET#review-search');
  await choose(2);
  for (const suffix of ['?analytics=off', '?dnt=1', '?gpc=1', '?blocked=1', '?local=off&private=SECRET']) {
    await page.goto(origin + lab + suffix + '#search');
    await choose(1);
    await page.locator('#sg-nav a[href="#trip"]').click();
    await choose(2);
    await page.locator('#sg-next').click();
    await choose(0);
    await page.locator('#sg-cart summary').click();
    await page.locator('#sg-tap').click();
    await expect(page.locator('#sg-cart-result')).toHaveAttribute('data-variant', 'success');
    await page.waitForLoadState('networkidle');
  }
  expect(hits.map(hit => hit.params.get('p')).sort()).toEqual([
    lab, lab, 'still-green/start/trip', 'still-green/break/trip', 'still-green/copy/trip',
    'still-green/review-enter/trip', 'still-green/review-start/trip', 'still-green/finish/trip',
    'still-green/cart-start/trip', 'still-green/cart-solved/trip', 'still-green/review-open/search',
    'still-green/review-start/search', 'still-green/finish/search',
  ].sort());
  for (const { params, ref } of hits) {
    expect(ref).toBeUndefined();
    expect(params.toString()).not.toMatch(/SECRET|private|choice/);
    expect([...params.keys()].sort()).toEqual(params.get('p') === lab ? ['p', 'rnd'] : ['e', 'p', 'rnd']);
  }
});

test('solved cases offer only their own review prompt and a fresh playable link', async ({page, baseURL}) => {
  await page.addInitScript(() => Object.defineProperty(navigator, 'clipboard', {
    value: { writeText: async value => {
      if (window.deny) throw new DOMException('Denied', 'NotAllowedError');
      window.copied = value;
    } }
  }));
  await page.setViewportSize({ width: 320, height: 640 });
  const sg = id => page.locator('#sg-' + id);
  const prompt = sg('takeaway').locator('details');
  for (const [key, correct, expected] of [
    ['race', 1, 'final owner'], ['search', 2, 'merged semantics'],
    ['trip', 0, 'timeout and a retry'], ['orders', 2, 'B then B'],
  ]) {
    await page.goto(lab + '?note=private#review-' + key);
    await expect(prompt).toBeHidden();
    await sg('choices').locator('button').nth(correct).click();
    await expect(prompt).toBeVisible();
    await expect(prompt).not.toHaveAttribute('open', '');
    await prompt.locator('summary').press('Enter');
    await expect(sg('review-text')).toContainText(expected);
    if (key === 'orders') {
      await page.evaluate(() => { window.deny = true; });
      await sg('copy-prompt').click();
      await expect(sg('prompt-status')).toHaveAttribute('data-variant', 'error');
      await page.evaluate(() => { window.deny = false; });
    }
    await sg('copy-prompt').press('Space');
    await expect(sg('prompt-status')).toHaveAttribute('data-variant', 'success');
    const text = await page.evaluate(() => window.copied);
    expect(text).toEqual(await sg('review-text').textContent());
    expect(text).not.toMatch(/private|https?:/);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
    await sg('share').click();
    await expect(sg('copied')).toHaveAttribute('data-variant', 'success');
    expect(await page.evaluate(() => window.copied)).toEqual(new URL(lab + '#' + key, baseURL).href);
  }
});
