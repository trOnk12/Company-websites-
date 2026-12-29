'use strict';

const {test, expect} = require('./fixtures');

test.use({viewport: {width: 320, height: 640}});

test('the initial and changed conditions fit on a narrow phone', async ({page}) => {
  async function checkText(field) {
    if (await field.evaluate(el => getComputedStyle(el).appearance === 'base-select')) {
      expect(await field.evaluate(el => el.clientHeight > 50 && el.scrollWidth <= el.clientWidth)).toBe(true);
    } else {
      const copy = field.locator(':scope + .lab-choice-text');
      await expect(copy).toHaveText(await field.locator('option:checked').textContent());
      await expect(copy).toBeVisible();
    }
  }
  for (const [path, initial, changed, choice] of [
    ['parking-design/#delivery', '#dispatch [name=protocol]', '#dispatch [name=cut]', 'ack'],
    ['jvm-workbench/', '#experiment', '#variant', '1'],
  ]) {
    await page.goto('/labs/' + path);
    await page.evaluate(() => document.fonts.ready);
    await checkText(page.locator(initial));
    const field = page.locator(changed);
    await field.selectOption(choice);
    await checkText(field);
  }
});

test('finishing a reservation keeps keyboard focus on the initiating button', async ({page}) => {
  await page.goto('/labs/parking-design/');
  for (const [id, output, text] of [
    ['parking', 'race-output', 'Committed state'],
    ['replay', 'retry-output', 'Retry:'],
    ['dispatch', 'delivery-output', 'Grants:'],
  ]) {
    const run = page.locator('#' + id + ' button');
    await run.press('Enter');
    await expect(page.locator('#' + output)).toContainText(text);
    await expect(run).toBeEnabled();
    await expect(run).toBeFocused();
  }
});

test('a keyboard prediction stays in view alongside the start of the mileage explanation', async ({page}) => {
  await page.goto('/labs/still-green/#trip');
  await page.evaluate(() => document.fonts.ready);
  const choice = page.getByRole('button', {name: 'Either is possible'});
  await choice.press('Enter');
  await expect(choice).toBeFocused();
  await expect(choice).toBeInViewport({ratio: 0.99});
  await expect(page.locator('#sg-message')).toBeInViewport();
});
