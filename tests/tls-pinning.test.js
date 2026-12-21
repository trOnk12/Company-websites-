'use strict';

const { test, expect } = require('./fixtures');
const lessonURL = '/course/security/chapter-keys-and-protected-data-on-a-phone.html#lesson-3';
const lab = '/labs/tls-pinning/';

test('TLS prediction distinguishes all eight cases and preserves existing checkpoint', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.goto(lessonURL);
  const section = page.locator('section[aria-labelledby="lesson-3"]');
  const checkpoint = section.getByRole('checkbox');
  await checkpoint.check();
  await section.getByRole('link',{name:'eight real TLS checks'}).click();
  await expect(page).toHaveURL(lab);
  const scenarios = [
    ['original','accepted',1], ['renewed','accepted',1],
    ['old','pin-rejected',0], ['backup','accepted',1],
    ['normal','accepted',1], ['pinned','pin-rejected',0],
    ['name','name-rejected',0], ['chain','chain-rejected',0],
  ];
  for (const [scenario, answer, count] of scenarios) {
    await page.getByRole('combobox',{name:'Scenario',exact:true}).selectOption(scenario);
    await expect(page.getByRole('combobox',{name:'What happens?',exact:true})).toHaveValue('');
    await page.getByRole('combobox',{name:'What happens?',exact:true}).selectOption(answer === 'accepted' ? 'pin-rejected' : 'accepted');
    await page.getByRole('button',{name:'Check prediction'}).click();
    await expect(page.getByRole('status')).toContainText('Not quite.');
    await page.getByRole('combobox',{name:'What happens?',exact:true}).selectOption(answer);
    await page.getByRole('button',{name:'Check prediction'}).click();
    await expect(page.getByRole('status')).toContainText('Correct.');
    await expect(page.getByRole('status')).toContainText('HTTP requests: '+count+'.');
  }
  await page.getByText('Compare all eight observed results').click();
  await expect(page.getByRole('table').getByRole('row')).toHaveCount(9);
  const href = await page.getByRole('link',{name:'rotation.py',exact:true}).getAttribute('href');
  expect(await (await page.request.get(new URL(href,page.url()).href)).text()).toContain('client.check_hostname');
  await page.getByRole('link',{name:'Return to the pinning lesson'}).click();
  await expect(page).toHaveURL(lessonURL);
  await page.reload();
  await expect(checkpoint).toBeChecked();
});

test('TLS fixture has a narrow no-script prediction and answer', async ({ browser, baseURL }) => {
  const page = await browser.newPage({ baseURL, javaScriptEnabled:false, viewport:{width:320,height:640}, reducedMotion:'reduce' });
  try {
    await page.goto(lab);
    await expect(page.locator('#prediction-controls')).toBeHidden();
    await expect(page.getByText('Renewed certificate with A, pin A.')).toBeVisible();
    await page.getByText('Compare all eight observed results').press('Enter');
    await expect(page.getByRole('table')).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
  } finally { await page.close(); }
});

test('TLS prediction controls fit the 320px viewport', async ({page}) => {
  await page.setViewportSize({width:320,height:640});
  await page.goto(lab);
  await page.getByRole('combobox',{name:'Scenario',exact:true}).selectOption('chain');
  await page.getByRole('combobox',{name:'What happens?',exact:true}).selectOption('chain-rejected');
  await page.getByRole('button',{name:'Check prediction'}).click();
  await expect(page.getByRole('status')).toContainText('Correct.');
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
});
