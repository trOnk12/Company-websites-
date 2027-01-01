'use strict';

const { test, expect } = require('./fixtures');
const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');
const guide = '/labs/transport/quic-flow-control.html';
const chapter = '/course/transport/chapter-debug-a-connection-from-observable-evidence#lesson-1';

test('QUIC lab is in the catalogue and its five recorded cases match execution', async ({ page }) => {
  const root = path.resolve(__dirname, '..');
  const expected = fs.readFileSync(path.join(root, 'labs/transport/quic-flow-control-output.txt'), 'utf8');
  expect(execFileSync('python3', [path.join(root, 'labs/transport/quic-flow-control.py')], { encoding: 'utf8' })).toBe(expected);
  const [header, ...lines] = expected.trim().split('\n');
  expect(header).toBe('QUIC flow-control fixture: 5/5 cases passed');
  const rows = lines.map(line => JSON.parse(line));
  expect(rows.map(r => [r.first.stream, r.first.accepted, r.second.stream, r.second.accepted])).toEqual([
    ['A', 8192, 'B', 4096], ['A', 8192, 'B', 4096], ['A', 8192, 'B', 8192],
    ['B', 8192, 'A', 4096], ['A', 4096, 'B', 8192],
  ]);
  await page.goto('/course/#labs');
  await page.locator('#labs a[href="../labs/transport/quic-flow-control.html"]').click();
  await expect(page).toHaveURL(guide);
  await page.getByText('Compare the observed outcomes', { exact: true }).click();
  await expect(page.getByText(/B now sends 8 KiB and A sends 4 KiB/)).toBeVisible();
  await page.getByText('Check your reasoning', { exact: true }).click();
  await expect(page.getByText(/With A sending 4 KiB first, B can accept 8 KiB/)).toBeVisible();
  await page.getByRole('link', { name: 'Return to the flow-control lesson' }).click();
  await expect(page).toHaveURL(chapter);
});

test('QUIC lab can be opened directly with no JavaScript and no horizontal overflow', async ({ browser, baseURL }) => {
  const page = await browser.newPage({ baseURL, javaScriptEnabled: false, viewport: { width: 320, height: 680 } });
  try {
    await page.goto(guide);
    await expect(page.getByRole('heading', { name: 'Which QUIC limit stopped the stream?' })).toBeVisible();
    await page.getByText('Compare the observed outcomes', { exact: true }).click();
    await expect(page.getByText(/B now sends 8 KiB and A sends 4 KiB/)).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
    const raw = await page.request.get('/labs/transport/quic-flow-control-output.txt');
    expect(await raw.text()).toContain('5/5 cases passed');
  } finally { await page.close(); }
});
