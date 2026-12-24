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

test('mixed bookmark feed builds on prior practice and preserves progress', async ({page}) => {
  const title = 'When does a second index earn its keep?';
  await page.goto('/course/backend-ops/chapter-reading-production-evidence.html#lesson-4');
  const previous = page.locator('section[aria-labelledby="lesson-4"] input[data-practice-item]');
  await previous.check();
  await page.getByRole('link', {name:title, exact:true}).click();
  await expect(page).toHaveURL(/#lesson-5$/);
  const section = page.getByRole('region', {name:title});
  const done = section.getByRole('checkbox');
  await expect(done).not.toBeChecked();
  const link = section.getByRole('link', {name:'runnable experiment'});
  const guide = await page.request.get(await link.getAttribute('href'));
  expect(guide.ok()).toBeTruthy();
  expect(await guide.text()).toContain('missing-owner-index');
  const runner = await page.request.get('/labs/sql/bookmark-feed-mixed.py');
  expect(runner.ok()).toBeTruthy();
  expect(await runner.text()).toContain('ThreadPoolExecutor');
  await section.getByText('Hint 1', {exact:true}).click();
  await expect(section.getByText(/time-first index puts the new rows/)).toBeVisible();
  await section.getByText('Compare your answer', {exact:true}).click();
  await expect(section.getByText(/latest global ID is either/)).toBeVisible();
  await section.getByText('Check your reasoning', {exact:true}).click();
  await expect(section.getByText(/Evaluate owner-first only/)).toBeVisible();
  await done.check();
  await page.reload();
  await expect(previous).toBeChecked();
  await expect(done).toBeChecked();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true);
});

test('fenced billing follows the live rebuild without replacing previous practice progress', async ({page}) => {
  const title = 'Can an old consumer still write after losing its partition?';
  await page.goto('/course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-8');
  const previous = page.locator('section[aria-labelledby="lesson-8"] input[data-practice-item]');
  await previous.check();
  await page.getByRole('link', {name:title, exact:true}).click();
  await expect(page).toHaveURL(/#lesson-9$/);
  const section = page.getByRole('region', {name:title});
  const done = section.getByRole('checkbox');
  await expect(done).not.toBeChecked();
  const link = section.getByRole('link', {name:'fenced billing experiment'});
  const guide = await page.request.get(await link.getAttribute('href'));
  expect(guide.ok()).toBeTruthy();
  expect(await guide.text()).toContain('--mutate ignore-epoch');
  const program = await page.request.get('/labs/kafka-replay/fenced_bill.py');
  expect(program.ok()).toBeTruthy();
  expect(await program.text()).toContain('pg_blocking_pids');
  await section.getByText('Hint 1', {exact:true}).click();
  await expect(section.getByText(/When B commits, the row contains/)).toBeVisible();
  await section.getByText('Compare your answer', {exact:true}).click();
  await expect(section.getByText(/E7 records writer B and epoch 2/)).toBeVisible();
  await section.getByText('Check your reasoning', {exact:true}).click();
  await expect(section.getByText(/ownership update must wait for A/)).toBeVisible();
  await done.check();
  await page.reload();
  await expect(previous).toBeChecked();
  await expect(done).toBeChecked();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth)).toBe(true);
});
