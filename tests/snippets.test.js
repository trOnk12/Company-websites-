'use strict';

const { test, expect } = require('@playwright/test');
const { renderSnippet } = require('../scripts/code-snippet');

test('renderer escapes code, highlights known fences, and does not guess unknown fences', () => {
  const malicious = '<script>alert("x")</script> & <tag>';
  const plain = renderSnippet(malicious, 'not-a-language');
  expect(plain).toContain('&lt;script&gt;');
  expect(plain).not.toContain('<script>');
  expect(plain).toContain('language-plaintext');
  expect(renderSnippet('fun main() = 42', 'kotlin')).toContain('hljs-keyword');
});

const course = '/course/compose/00-what-composable-really-does.html';
const learning = '/learning/appfunctions-are-bound-services.html';

for (const url of [course, learning]) {
  test(url + ' has static syntax, local scroll and exact clipboard text', async ({ page }) => {
    await page.addInitScript(() => {
      Object.defineProperty(navigator, 'clipboard', { configurable: true, value: {
        writeText: async text => { window.copiedSnippet = text; }
      } });
    });
    await page.goto(url);
    const snippet = page.locator('[data-code-snippet]:visible').filter({ has: page.locator('.hljs-keyword') }).first();
    await expect(snippet).toBeVisible();
    await expect(snippet.locator('.snippet-language')).not.toBeEmpty();
    const code = snippet.locator('pre > code');
    const original = await code.textContent();
    await snippet.getByRole('button', { name: 'Copy code' }).click();
    await expect(snippet.getByRole('status')).toHaveText('Code copied to clipboard.');
    expect(await page.evaluate(() => window.copiedSnippet)).toBe(original);
    const fits = await snippet.evaluate(el => el.getBoundingClientRect().right <= document.documentElement.clientWidth + 1);
    expect(fits).toBe(true);
    const wrap = snippet.getByRole('checkbox', { name: 'Wrap lines' });
    await expect(wrap).toBeChecked();
    await expect(code).toHaveCSS('white-space', 'pre-wrap');
    await wrap.uncheck();
    await expect(code).toHaveCSS('white-space', 'pre');
    await wrap.check();
    await expect(code).toHaveCSS('white-space', 'pre-wrap');
    expect(await code.textContent()).toBe(original);
  });
}

test('copy errors are announced and do not claim success', async ({ page }) => {
  await page.addInitScript(() => {
    Object.defineProperty(navigator, 'clipboard', { configurable: true, value: {
      writeText: async () => { throw Error('denied'); }
    } });
  });
  await page.goto(course);
  const snippet = page.locator('[data-code-snippet]:visible').first();
  await snippet.getByRole('button', { name: 'Copy code' }).click();
  await expect(snippet.getByRole('status')).toContainText('Could not copy');
  await expect(snippet.getByRole('button', { name: 'Copy code' })).toBeVisible();
});

test('code stays readable without JavaScript and copy control is hidden', async ({ page }) => {
  await page.route('**/*.js', route => route.abort());
  await page.goto(course);
  const snippet = page.locator('[data-code-snippet]:visible').first();
  await expect(snippet.locator('pre code')).toBeVisible();
  expect(await snippet.locator('pre code').textContent()).not.toBe('');
  await expect(snippet.getByRole('button', { name: 'Copy code' })).toHaveCount(0);
});
