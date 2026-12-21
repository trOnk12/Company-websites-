'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { test, expect } = require('./fixtures');

test('a practice lesson can be found, attempted and followed to the final project', async ({ page }) => {
  const id = 'android';
  const root = '/course/' + id + '/';
  const chapters = JSON.parse(fs.readFileSync(path.join(__dirname, '..', '_course', id, 'topics.json'), 'utf8'));
  const first = chapters[0];
  const lesson = first.lessons[0];
  await page.goto('/course/');
  await page.getByRole('searchbox').fill(lesson.title);
  const result = page.getByRole('link', { name: lesson.title, exact: true }).and(page.locator(`a[href^="${id}/chapter-"]`));
  await result.first().click();
  await expect(page).toHaveURL(/#lesson-1$/);
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(first.title);
  const section = page.getByRole('region', { name: lesson.title, exact: true });
  const answer = section.locator('details');
  await expect(answer.locator('p').first()).toBeHidden();
  await section.getByText('Compare your answer', { exact: true }).click();
  await expect(answer.locator('p').first()).toBeVisible();
  await expect(section.getByRole('link', { name: lesson.sourceTitle })).toHaveAttribute('href', lesson.source);
  for (const next of chapters.slice(1)) {
    await page.getByRole('navigation', { name: 'Chapter navigation' }).getByRole('link', { name: next.title }).click();
    await expect(page.getByRole('heading', { level: 1 })).toHaveText(next.title);
  }
  await page.getByRole('link', { name: 'Start the final project' }).click();
  await expect(page).toHaveURL(root + 'final-project.html');
  await page.goto(root);
  await expect(page.getByRole('link', { name: first.title, exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Copy my tutor prompt' }).click();
  await expect(page.locator('.tutor-prompt')).toHaveValue(new RegExp('Practice chapters with worked examples'));
});

test('socket activation follows the earlier listener drill without replacing its progress', async ({page}) => {
  await page.goto('/course/android/chapter-read-linux-resource-evidence.html#lesson-7');
  const previous = page.locator('section[aria-labelledby="lesson-7"] input[data-practice-item]');
  await previous.check();
  const next = page.getByRole('link', {name:'Why is the port busy after the worker exits?'});
  await next.click();
  const section = page.locator('section[aria-labelledby="lesson-8"]');
  await expect(section.getByRole('checkbox')).not.toBeChecked();
  const file = section.getByRole('link', {name:'socket activation drill'});
  await expect(file).toHaveAttribute('href', '/labs/linux-open-file/activation.py');
  expect((await page.request.get(await file.getAttribute('href'))).ok()).toBeTruthy();
  await section.getByText('Hint 1', {exact:true}).click();
  await section.getByText('Compare your answer', {exact:true}).click();
  await expect(section.getByText(/A new worker answers/)).toBeVisible();
  await section.getByText('Check your reasoning', {exact:true}).click();
  await expect(section.getByText(/Compare the socket numbers of the open descriptors/)).toBeVisible();
  await section.getByRole('checkbox').check();
  await page.reload();
  await expect(previous).toBeChecked();
  await expect(section.getByRole('checkbox')).toBeChecked();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true);
});
