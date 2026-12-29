'use strict';

const { test, expect } = require('./fixtures');
test.use({ viewport: { width: 360, height: 800 }, contextOptions: { reducedMotion: 'reduce' } });

test('the phone shows the Binder limit beside the photo size at the prediction step', async ({page}) => {
  await page.goto('/course/android/19-how-big-can-a-binder-call-be#see-it');
  const drawing = page.locator('.stage .phone-figure');
  await expect(drawing).toBeVisible();
  const next = page.locator('.stepnav button.next:visible');
  await next.click();
  const fits = text => drawing.getByText(text, { exact: true }).evaluate(node => {
    const rect = node.getBoundingClientRect();
    const frame = node.ownerSVGElement.getBoundingClientRect();
    return getComputedStyle(node.closest('.step')).opacity === '1' &&
      rect.left >= frame.left && rect.right <= frame.right &&
      rect.top >= frame.top && rect.bottom <= frame.bottom;
  });
  await expect.poll(() => fits('3 MB photo')).toBe(true);
  await expect.poll(() => fits('About 1 MB in total')).toBe(true);
  await page.getByRole('button', {name: 'No, it cannot fit'}).click();
  await page.getByRole('button', {name: 'Reveal next step'}).click();
  await expect.poll(() => fits('Call rejected')).toBe(true);
  await next.click();
  await expect.poll(() => fits('File name · a few bytes')).toBe(true);
  await expect.poll(() => fits('3 MB photo')).toBe(false);
});

test('arrow keys pan an enlarged diagram without advancing the lesson', async ({page}) => {
  await page.goto('/course/android/01-the-kernel-is-in-charge#see-it');
  const stage = page.locator('.stage');
  const zoom = page.locator('.diagram-zoom');
  const active = page.locator('.stepper > input:checked');
  const first = await active.getAttribute('id');
  expect(await stage.evaluate(n => n.scrollWidth <= n.clientWidth)).toBe(true);
  await zoom.press('Enter');
  await expect(stage).toBeFocused();
  await page.keyboard.press('ArrowRight');
  await expect.poll(() => stage.evaluate(n => n.scrollLeft)).toBeGreaterThan(0);
  await expect(active).toHaveAttribute('id', first);
  await page.keyboard.press('Escape');
  await expect(zoom).toBeFocused();
  await expect.poll(() => stage.evaluate(n => n.scrollWidth <= n.clientWidth)).toBe(true);
  await page.locator('.stepnav button.next:visible').press('Space');
  await expect(page.locator('.caps li').nth(1)).toBeFocused();
  await expect(active).not.toHaveAttribute('id', first);
});

test('the conditional update fits at 320px with its predicate intact', async ({page}) => {
  await page.setViewportSize({width: 320, height: 720});
  await page.goto('/course/system-design/03-conditional-write#the-building-block');
  const sql = page.locator('pre.code').filter({ hasText: 'INSERT INTO parking_session' }).first();
  await expect(sql).toContainText('AND free > 0');
  expect(await sql.evaluate(n => n.scrollWidth <= n.clientWidth)).toBe(true);
});

test('the header and chapter counts reflow when a narrow phone doubles text size', async ({page}) => {
  await page.setViewportSize({width: 320, height: 720});
  await page.goto('/course/android/');
  await page.evaluate(async () => {
    document.documentElement.style.fontSize = '200%';
    await document.fonts.ready;
  });
  const brand = await page.locator('.brand').boundingBox();
  const menu = await page.locator('.home-menu-trigger').boundingBox();
  expect(brand.y + brand.height).toBeLessThanOrEqual(menu.y + 1);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  await expect(page.locator('#practice-chapters + ol a').first()).toHaveAccessibleName(/Screens, windows and ownership.*self-checked/);
});
