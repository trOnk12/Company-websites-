'use strict';

const {test, expect} = require('./fixtures');
const chapter = '/course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html#lesson-6';
const url = '**/labs/sql/worker.js?ready=1';

async function open(page) {
  await page.clock.install();
  await page.goto(chapter);
  const exercise = page.locator('section[aria-labelledby="lesson-6"] [data-sql-exercise]');
  await exercise.getByRole('button', {name:'Edit SQL'}).click();
  const button = exercise.locator('[data-run]');
  const status = exercise.locator(':scope > [role=status]');
  const editor = exercise.getByRole('textbox');
  const picker = exercise.getByRole('combobox');
  await picker.selectOption({label:'Save together'});
  return {exercise, button, status, editor, picker};
}

test('a slow first download leaves the full query budget available', async ({page}) => {
  const {exercise, button, status, picker} = await open(page);
  const blocked = new Promise(resolve => page.route(url, route => resolve(route), {times:1}));
  await button.click();
  const request = await blocked;
  await page.clock.fastForward(20000);
  await expect(status).toContainText('Loading SQLite');
  await expect(picker).toBeDisabled();
  await request.continue();
  await expect(exercise.getByRole('cell')).toHaveText(['2','9,8']);
  await expect(button).toHaveText('Run SQL');
  await expect(picker).toBeEnabled();
});

test('stop with the keyboard, time out startup and retry the same draft', async ({page}) => {
  const {exercise, button, status, editor, picker} = await open(page);
  const draft = 'SELECT 42 AS saved_file';
  await editor.fill(draft);
  // A worker that never finishes starting, even when the page clock advances.
  await page.route(url, route => route.fulfill({contentType:'text/javascript',body:'self.onmessage = () => {}'}));
  await button.focus();
  await page.keyboard.press('Enter');
  await expect(button).toBeFocused();
  await expect(button).toHaveText('Stop');
  await page.keyboard.press('Enter');
  await expect(button).toBeFocused();
  await expect(status).toContainText('Stopped.');
  await expect(editor).toBeEditable();
  await expect(picker).toBeEnabled();
  await page.clock.fastForward(30000);
  await button.click();
  await page.clock.fastForward(35000);
  await expect(status).toContainText('Loading SQLite');
  await page.clock.fastForward(26000);
  await expect(status).toContainText('SQLite did not load within 60 seconds');
  await expect(editor).toHaveValue(draft);
  await page.unroute(url);
  await button.click();
  await expect(exercise.getByRole('cell')).toHaveText(['42']);
});

for (const cancel of [true, false]) {
  test((cancel ? 'stop a running query' : 'time out only execution') + ' and ignore stale results', async ({page}) => {
    await page.addInitScript(() => {
      const Native = window.Worker;
      window.Worker = class {
        constructor(url) {
          if (window.firstRun) return new Native(url);
          window.firstRun = this;
        }
        postMessage() { this.onmessage({data:{ready:true}}); }
        terminate() { this.terminated = true; }
      };
    });
    const {exercise, button, status} = await open(page);
    await button.click();
    await expect(status).toContainText('Running in a fresh SQLite database');
    if (cancel) {
      await button.click();
      await expect(status).toContainText('Stopped. Your SQL is still here.');
    } else {
      await page.clock.fastForward(16000);
      await expect(status).toContainText('Stopped after 15 seconds');
    }
    expect(await page.evaluate(() => window.firstRun.terminated)).toBe(true);
    await button.click();
    await expect(exercise.getByRole('cell')).toHaveText(['2','9,8']);
    await page.evaluate(() => {
      window.firstRun.onmessage({data:{results:[{columns:['late'],rows:[[99]]}]}});
      window.firstRun.onerror();
    });
    await expect(status).toHaveText('Finished. Query results follow.');
    await expect(exercise.getByRole('cell')).toHaveText(['2','9,8']);
  });
}

test('the original worker URL still returns results as its first message', async ({page}) => {
  await page.goto(chapter);
  const reply = await page.evaluate(() => new Promise((resolve,reject) => {
    const worker = new Worker('/labs/sql/worker.js');
    worker.onmessage = ({data}) => { worker.terminate(); resolve(data); };
    worker.onerror = () => reject(new Error('Worker failed'));
    worker.postMessage('SELECT 7 AS id');
  }));
  expect(reply.results[0].rows).toEqual([['7']]);
});
