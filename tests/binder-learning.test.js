'use strict';

const {test, expect} = require('./fixtures');
const slug = 'how-big-can-a-binder-call-be';
const lesson = '/course/android/19-' + slug;
const reviewKey = 'course:android:binder-review';
const grades = page => page.evaluate(() => JSON.parse(localStorage.getItem('course:android:done') || '[]'));

test.use({ contextOptions: {reducedMotion: 'reduce'} });

test('the diagram waits for a decision, offers a hint and remembers the reveal', async ({page}) => {
  await page.goto(lesson);
  await page.locator('.stepnav button.next:visible').press('Enter');
  const panel = page.locator('.diagram-prediction');
  const reveal = page.getByRole('button', {name:'Reveal next step'});
  await expect(panel).toBeVisible();
  await expect(page.locator('.stage svg:visible')).toHaveAccessibleName(/^Your app sends (an Intent to system_server through Binder[.] Step captions explain each change[.]|a Binder call to the shared buffer in system_server)$/);
  await expect(reveal).toBeHidden();
  await panel.getByRole('button', {name:/Yes/}).press('Enter');
  await expect(panel.getByRole('status')).toContainText('Compare its total size');
  await expect(reveal).toBeHidden();
  await panel.getByRole('button', {name:/No,/}).press('Enter');
  await expect(reveal).toBeVisible();
  await page.reload();
  await reveal.press('Enter');
  await expect(page.locator('#st-buffer-3')).toBeChecked();
  expect(await grades(page)).not.toContain(slug);
});

test('changing occupancy clears stale answers and respects the exact boundary', async ({page}) => {
  await page.goto(lesson + '#try-it');
  const model = page.locator('[data-binder-trial]');
  const slider = model.getByRole('slider',{name:'Other calls occupy',exact:true});
  const fits = model.getByRole('button',{name:'Fits',exact:true});
  const no = model.getByRole('button',{name:'Does not fit'});
  const result = model.getByRole('status');
  await expect(slider).toHaveAttribute('aria-valuetext','500 kB');
  await no.click();
  await expect(result).toContainText('Not quite.');
  await fits.click();
  await expect(result).toContainText('100 kB to spare');
  await model.getByRole('button',{name:/Set other/}).click();
  await expect(fits).toHaveAttribute('aria-pressed','false');
  await no.click();
  await expect(result).toContainText('needs another 150 kB');
  await model.getByRole('button',{name:/Reset/}).click();
  await slider.press('ArrowRight');
  await slider.press('ArrowRight');
  await expect(result).toBeEmpty();
  await fits.press('Enter');
  await expect(result).toContainText('fits exactly');
  await slider.press('ArrowRight');
  await expect(fits).toHaveAttribute('aria-pressed','false');
  await no.press('Enter');
  await expect(result).toContainText('another 50 kB');
  expect(await grades(page)).not.toContain(slug);
});

test('a wrong answer points to the experiment and the quiz leads to the photo task and puzzle 20', async ({page}) => {
  await page.goto(lesson);
  await page.locator('.quiz label').filter({hasText:'Each call'}).click();
  await expect(page.locator('.fb.no:visible a')).toHaveAttribute('href','#try-it');
  for (const label of await page.locator('.quiz input[data-ok] + label').all()) await label.click();
  await expect.poll(() => grades(page)).toContain(slug);
  await page.locator('.lesson-practice a').first().click();
  await expect(page).toHaveURL(/chapter-screens-windows-and-ownership#lesson-2$/);
  const task = page.locator('section[aria-labelledby="lesson-2"]');
  await expect(task.locator('summary').filter({hasText:/^Hint /})).toHaveCount(2);
  await expect(task.locator('details[open]')).toHaveCount(0);
  await task.getByText('Hint 1',{exact:true}).click();
  await expect(task.locator('details.recall p').first()).toBeHidden();
  await expect(task).toContainText('cropped version');
  await task.locator('details.recall summary').first().click();
  await task.locator('[data-practice-item]').check();
  await task.locator('.practice-return a.primary').click();
  await expect(page).toHaveURL(/android\/20-/);
});

test('the optional review appears on an open tab, hides its answer on retry and clears on completion', async ({page}) => {
  await page.clock.install({time: new Date('2026-12-29T12:00:00Z')});
  await page.goto(lesson);
  const toggle = page.locator('[data-review-toggle] button');
  await toggle.click();
  await expect(toggle).toHaveText('Cancel review');
  await toggle.click();
  expect(await page.evaluate(k => localStorage.getItem(k),reviewKey)).toBeNull();
  await toggle.click();
  await page.goto('/course/me');
  const recall = page.locator('[data-binder-review=recall]');
  await expect(recall).toBeHidden();
  const day = 86400000;
  await page.clock.fastForward(day);
  await expect(recall).toBeHidden();
  await page.clock.fastForward(day + 5000);
  await expect(recall).toBeVisible();
  await recall.locator('summary').click();
  await expect(recall.locator('details p')).toContainText('another 100 kB');
  await recall.locator('[data-repeat] button').press('Enter');
  await expect(recall).toBeHidden();
  await expect(page.locator('#next-heading')).toBeFocused();
  await page.clock.fastForward(2 * day + 5000);
  await expect(recall).toBeVisible();
  await expect(recall.locator('details p')).toBeHidden();
  await expect(page.locator('[data-review-confirmation]')).toBeEmpty();
  await recall.locator('summary').click();
  await recall.locator('[data-reviewed] button').press('Enter');
  await expect(page.locator('#next-heading')).toBeFocused();
  await expect(recall).toBeHidden();
  expect(await page.evaluate(k => localStorage.getItem(k),reviewKey)).toBeNull();
  expect(await grades(page)).not.toContain(slug);
});

test.describe('reading offline', () => {
  test.use({javaScriptEnabled:false});
  test('native controls keep the diagram and both calculations available', async ({page}) => {
    await page.goto(lesson);
    await expect(page.locator('[data-binder-trial]')).toBeHidden();
    await expect(page.locator('[data-binder-review]')).toBeHidden();
    await page.locator('.stepnav label.next:visible').click();
    await page.locator('.stepnav label.next:visible').click();
    await expect(page.locator('#st-buffer-3')).toBeChecked();
    const solution = page.locator('#compare-your-result');
    await solution.locator('summary').click();
    await expect(solution).toContainText('100 kB to spare');
    await expect(solution).toContainText('150 kB too large');
  });
});
