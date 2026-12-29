'use strict';

const { test, expect } = require('./fixtures');
const alarm = '/course/structures/02-next-expiry';

test('a keyboard user can revisit a diagram and resume the same unanswered question', async ({page}) => {
  await page.emulateMedia({ reducedMotion: 'reduce', forcedColors: 'active' });
  await page.goto(alarm);
  const review = page.getByRole('button', { name: 'Go to question 1' });
  await review.focus();
  await page.keyboard.press('Enter');
  const first = page.locator('.quiz').first();
  await expect(first.locator('input').first()).toBeFocused();
  const wrong = first.locator('input').nth(1);
  await page.keyboard.press('ArrowDown');
  await expect(wrong).toBeChecked();
  await page.keyboard.press('Tab');
  const show = first.getByRole('button', { name: /Show me step 3/ });
  await expect(show).toBeFocused();
  const width = label => label.evaluate(el => parseFloat(getComputedStyle(el, '::before').borderLeftWidth));
  expect(await width(first.locator('label').nth(1))).toBeGreaterThan(await width(first.locator('label').first()));
  await page.keyboard.press('Space');
  const step = page.locator('#st-next-expiry-3');
  await expect(step).toBeChecked();
  await expect(step).toBeFocused();
  const dots = page.locator('.stepper .dots label');
  expect(await width(dots.nth(2))).toBeGreaterThan(await width(dots.first()));
  await page.keyboard.press('Tab');
  await expect(page.getByRole('button', { name: /Back to question 1/ })).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(wrong).toBeFocused();
  await expect(first.locator('label').nth(1)).toBeInViewport();
  await page.keyboard.press('ArrowUp');
  await expect(page.locator('.review-question')).toContainText('Go to question 2');
});

test('returning after a self-check promotes the next puzzle', async ({page}) => {
  await page.goto(alarm);
  for (const correct of await page.locator('.quiz input[data-ok] + label').all()) await correct.click();
  const next = page.locator('.next-puzzle a');
  await expect(next).toHaveAttribute('data-variant', 'secondary');
  await page.locator('.lesson-practice a').first().click();
  await page.locator('section[aria-labelledby="lesson-2"] input[data-practice-item]').check();
  await page.locator('section[aria-labelledby="lesson-2"] .practice-return a.text-action').click();
  await expect(next).toHaveAttribute('data-variant', 'primary');
  await expect(next).toHaveAttribute('href', '03-fewest-turns');
  await expect(next).not.toContainText('Skip');
  await expect(page.locator('.lesson-practice [data-self-check]').first()).toHaveText('Self-checked');
});

test.describe('without scripts', () => {
  test.use({ javaScriptEnabled: false, reducedMotion: 'reduce' });
  test('review labels select the right radio and the next link works', async ({page}) => {
    await page.goto(alarm);
    const first = page.locator('.quiz').first();
    await first.locator('label').nth(1).click();
    await first.locator('.show-me:visible').click();
    await expect(page.locator('#st-next-expiry-3')).toBeChecked();
    await page.locator('.next-puzzle a').focus();
    await page.keyboard.press('Enter');
    await expect(page).toHaveURL(/03-fewest-turns$/);
  });
});
