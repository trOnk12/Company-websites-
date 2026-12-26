'use strict';

const { test, expect } = require('./fixtures');
const meta = require('../_course/structures/course.json');
const predictions = require('../_course/structures/predictions.json');
const chapters = require('../_course/structures/topics.json');
const root = '/course/structures/';

test('catalog opens the live course and links to the starter pack', async ({ page }) => {
  await page.goto('/course/');
  await page.locator('[data-progress="structures"] h3 a').click();
  await expect(page).toHaveURL(new RegExp(root + '$'));
  await expect(page.getByRole('link', { name: /starter code and tests/ })).toHaveAttribute('href', meta.lab);
  await page.locator('[data-resume="structures"]').click();
  await expect(page).toHaveURL(new RegExp(Object.keys(predictions)[0] + '.html$'));
});

for (const [slug, prediction] of Object.entries(predictions)) {
  test('structures changes the prediction and restores the result for ' + slug, async ({ page }) => {
    await page.goto(root + slug + '.html');
    const fig = page.locator('.stepper');
    const select = fig.locator('.diagram-choice select');
    const next = fig.locator('.stepnav .next:visible');
    await next.click();
    await next.click();
    const question = fig.locator('.diagram-prediction');
    const buttons = question.getByRole('button');
    for (const [state, expected] of [['original', prediction], ['changed', prediction.changed]]) {
      if (state === 'changed') await select.selectOption(state);
      await expect(question).toBeVisible();
      await buttons.nth(1 - expected.answer).click();
      await expect(question.getByRole('status')).toHaveText(expected.hint);
      await buttons.nth(expected.answer).click();
      await expect(question.getByRole('status')).toHaveText(expected.why);
      await fig.getByRole('button', { name: 'Reveal next step' }).click();
      await expect(fig.locator('.caps li').last().locator('.' + state + '-outcome')).toBeVisible();
    }
    await page.reload();
    await expect(select).toHaveValue('changed');
    await expect(fig.locator('.caps li').last()).toBeVisible();
    await expect(page.locator('fieldset.quiz')).toHaveCount(3);
    await page.setViewportSize({ width: 320, height: 700 });
    await page.evaluate(() => document.fonts.ready);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  });
}

for (const chapter of chapters) {
  test('Kotlin stays behind the answer until requested in ' + chapter.title, async ({ page }) => {
    await page.goto(root + 'chapter-' + chapter.title.toLowerCase().replaceAll(' ', '-') + '.html');
    const answers = page.locator('details.recall').filter({ has: page.locator('[data-code-snippet]') });
    await expect(answers).toHaveCount(chapter.lessons.length);
    for (const [i, lesson] of chapter.lessons.entries()) {
      const answer = answers.nth(i);
      await expect(answer.locator('code')).toBeHidden();
      await answer.locator('summary').click();
      expect(await answer.locator('code').textContent()).toEqual(lesson.kotlin);
      await expect(answer.getByRole('button', { name: /copy/i })).toBeVisible();
    }
  });
}

test('solve all nine puzzles and keep the result after reopening the course', async ({ page }) => {
  test.setTimeout(90000);
  for (const slug of Object.keys(predictions)) {
    await page.goto(root + slug + '.html');
    for (const correct of await page.locator('fieldset.quiz input[data-ok]').all()) {
      const id = await correct.getAttribute('id');
      await page.locator(`label[for="${id}"]`).click();
    }
    await expect(page.locator('.progress a[aria-current="page"]')).toHaveClass(/done/);
  }
  await page.goto(root);
  await expect(page.locator('.modules li[data-state="done"]')).toHaveCount(9);
});
