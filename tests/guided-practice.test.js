'use strict';

const { test, expect } = require('./fixtures');
const base = '/course/structures/';
const alarm = 'chapter-keep-a-live-parking-screen-correct#lesson-2';
const next = '03-fewest-turns';

async function afterFirstModule(page) {
  await page.goto(base + 'check-1');
  for (const id of await page.locator('input[data-ok]').evaluateAll(nodes => nodes.map(n => n.id))) {
    await page.locator('label[for="' + id + '"]').click();
  }
  await expect(page.locator('.check-result')).toContainText('All 3 right');
}

test('checking the stale alarm returns to puzzle 3 across all progress views', async ({page}) => {
  await afterFirstModule(page);
  await page.goto(base + alarm);
  await page.reload();
  await page.goto(base);
  await expect(page.locator('[data-resume]')).toHaveAttribute('href', alarm);
  await page.locator('[data-resume]').click();
  const section = page.locator('section[aria-labelledby="lesson-2"]');
  await section.locator('input[data-practice-item]').check();
  await page.goto(base);
  await expect(page.locator('[data-resume]')).toHaveAttribute('href', next);
  await page.goto('/course/');
  await expect(page.locator('[data-progress="structures"] [data-puzzles]')).toHaveAttribute('href', 'structures/' + next);
  await page.goto('/course/me');
  await expect(page.locator('.me-next a').first()).toHaveAttribute('href', 'structures/' + next);
});

test('the quiz, targeted exercise and next lesson form a round trip', async ({page}) => {
  await page.goto(base + '02-next-expiry');
  const launch = page.locator('.lesson-practice a').first();
  await expect(launch).toHaveAttribute('href', alarm);
  await launch.click();
  const back = page.locator('section[aria-labelledby="lesson-2"] .practice-return a.primary');
  await expect(back).toHaveAttribute('href', '02-next-expiry#check-yourself');
  await back.click();
  for (const id of await page.locator('fieldset.quiz input[data-ok]').evaluateAll(nodes => nodes.map(n => n.id))) {
    await page.locator('label[for="' + id + '"]').click();
  }
  const skip = page.locator('.pager .next-puzzle a');
  await expect(skip).toHaveAttribute('aria-disabled', 'false');
  await expect(skip).toHaveAttribute('data-variant', 'secondary');
  await expect(skip).toContainText('Skip practice');
  await expect(launch).toHaveAttribute('data-variant', 'primary');
  await launch.click();
  await expect(back).toHaveAttribute('href', next);
  await back.click();
  await expect(page).toHaveURL(base + next);
  await expect(page.locator('.lesson-practice')).toHaveCount(0);
  await page.goto(base + '04-fastest-route');
  await expect(launch).toHaveAttribute('href', alarm.replace('lesson-2', 'lesson-3'));
});

test('the JVM project belongs to module one and returns to bytecode', async ({page}) => {
  await page.goto('/course/jvm/');
  const first = page.locator('.course-module').first();
  await expect(first.locator('.module-test + ol')).toHaveCount(1);
  await page.evaluate(() => localStorage.setItem('course:jvm:done', JSON.stringify(window.COURSE_INDEX.cur.jvm.slice(0, 5))));
  await first.locator('a[href="final-project"]').click();
  await expect(page.locator('.eyebrow')).toContainText('Module 1 project');
  await page.locator('[data-practice-item]').check();
  await expect(page.locator('.practice-return a.primary')).toHaveAttribute('href','05-operand-stack');
  await page.goto('/course/jvm/');
  await expect(page.locator('[data-resume]')).toHaveAttribute('href','05-operand-stack');
});

test('no empty exercise counter in project-only courses', async ({page}) => {
  await page.goto('/course/testing/00-where-the-right-answer-comes-from');
  await page.goto('/course/testing/');
  await expect(page.locator('.mastery')).toContainText('project pending');
  await expect(page.locator('.mastery')).not.toContainText('0/0');
  await expect(page.locator('.module-body li[data-n="1"] a[href$="#search"]')).toBeVisible();
});

test('all seven Kotlin tasks follow their last prerequisite and module checks precede lessons', async ({page}) => {
  const fs = require('node:fs');
  const path = require('node:path');
  await page.goto(base);
  const index = await page.evaluate(() => window.COURSE_INDEX);
  const tasks = index.practice.structures.filter(task => task.id !== 'final-project');
  expect(tasks.map(item => item.after)).toEqual([1, 2, 4, 5, 6, 7, 8]);
  for (const task of tasks) {
    await expect(page.locator('.course-module li[data-n="' + task.after + '"] .outline-task a')).toHaveAttribute('href', task.href);
  }
  for (const id of Object.keys(index.cur)) {
    const source = path.join(__dirname, '..', '_course', id, 'course.json');
    const count = JSON.parse(fs.readFileSync(source)).modules.length;
    const html = fs.readFileSync(path.join(__dirname, '..', 'course', id, 'index.html'), 'utf8');
    const stats = await page.evaluate(markup => {
      const doc = new DOMParser().parseFromString(markup, 'text/html');
      return [...doc.querySelectorAll('.course-module')].map(module => module.querySelector('.module-test:has(a.module-check-link) + ol') !== null);
    }, html);
    expect(stats, id).toEqual(Array(count).fill(true));
  }
});
