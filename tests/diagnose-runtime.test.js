'use strict';

const { test, expect } = require('./fixtures');

async function openExercise(page, chapter, number) {
  await page.goto('/course/' + chapter + '.html#lesson-' + (number - 1));
  const lesson = n => page.locator(`section[aria-labelledby="lesson-${n}"]`);
  const previous = lesson(number - 1).locator('input[data-practice-item]');
  await previous.check();
  await page.locator(`a[href="#lesson-${number}"]`).first().click();
  await expect(page).toHaveURL(new RegExp('#lesson-' + number + '$'));
  const current = lesson(number);
  const done = current.locator('input[data-practice-item]');
  const sql = current.locator('[data-sql-exercise]');
  const edit = sql.getByRole('button', {name: 'Edit SQL'});
  const editor = sql.getByRole('textbox');
  async function check(rows, query) {
    if (query) await editor.fill(query);
    await sql.getByRole('button', {name: 'Run SQL'}).click();
    // Give the worker its full 15-second execution window before checking the result.
    await expect(sql.locator(':scope > [role="status"]')).toHaveText('Finished. Query results follow.', {timeout: 16000});
    await expect(sql.getByRole('table')).toHaveCount(1);
    await expect(sql.getByRole('cell')).toHaveText(rows.flat().map(String));
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(true);
    await expect(done).not.toBeChecked();
  }
  return {
    check,
    async start(rows) {
      await check(rows);
      await edit.click();
      return editor.inputValue();
    },
    async finish(rows) {
      await sql.getByRole('button', { name: 'Restore original SQL' }).click();
      await check(rows);
      await done.check();
      await page.reload();
      await expect(previous).toBeChecked();
      await expect(done).toBeChecked();
    },
  };
}

test('Linux distinguishes the listener from a connected socket even when both use fd 3', async ({page}) => {
  const lab = await openExercise(page, 'android/chapter-read-linux-resource-evidence', 9);
  const launcher = [10, 3, 128515], worker = [11, 3, 128529], helper = [18, 8, 128515];
  const original = await lab.start([launcher, worker]);
  const byFd = original.replace('ORDER BY', 'AND fd = 3\nORDER BY');
  await lab.check([launcher, worker], byFd);
  const fixed = byFd.replace('fd = 3', 'inode = 128515');
  await lab.check([launcher], fixed);
  const addHelper = s => s.replace('(40249, 9, 3, 128499)', '(45355, 18, 8, 128515)');
  await lab.check([launcher, helper], addHelper(fixed));
  await lab.check([launcher, worker], addHelper(byFd));
  await lab.finish([launcher, worker]);
});

test('Docker distinguishes a prior receipt from completion of the requested job', async ({page}) => {
  const lab = await openExercise(page, 'backend-ops/chapter-diagnose-a-running-docker-container', 5);
  const prior = [2, 41, 41], stale = [3, 42, 41];
  const original = await lab.start([prior, stale]);
  const fixed = original.replace('seen IS NOT NULL', 'seen = job');
  await lab.check([prior], fixed);
  await lab.check([prior, [3, 41, 41]], fixed.replace('42', '41'));
  await lab.check([prior, [4, 42, 42]], fixed.replace('(3, 1, 42, 41)', '(3, 1, 42, 41), (4, 8, 42, 42)'));
  await lab.finish([prior, stale]);
});

test('Docker writable layer links to the receipt exercise and explains the first copy', async ({page}) => {
  await page.goto('/course/docker/11-the-containers-own-layer.html');
  await expect(page.getByText(/Later writes use that copy/)).toBeAttached();
  const link = page.getByRole('link', {name:'receipt exercise'});
  await expect(link).toHaveAttribute('href', /\/course\/backend-ops\/chapter-diagnose-a-running-docker-container\.html#lesson-5$/);
  const target = new URL(await link.getAttribute('href'), page.url());
  await page.goto(target.pathname + target.hash);
  await expect(page.locator('#lesson-5')).toHaveText('Why is there a receipt if Docker killed the worker?');
});

test('Linux compares the service deadline with elapsed time and rejects the wrong clock', async ({page}) => {
  const lab = await openExercise(page, 'android/chapter-read-linux-resource-evidence', 10);
  const section = page.locator('section[aria-labelledby="lesson-10"]');
  const picker = section.getByRole('combobox', {name:'Query to try'});
  const waits = [[1,118.9], [2,108], [3,112]];
  const original = await lab.start(waits);
  expect(original).toContain('old_ms - new_ms');
  for (const [label, expected] of [
    ['Use elapsed time', [[1,4.1], [2,3.5], [3,4.2]]],
    ['Use thread CPU time', [[1,-114.7], [2,-104.5], [3,-107.8]]],
    ['If CPU cost stayed fixed', [[1,118.8], [2,108], [3,112]]],
    ['Repeat the stopwatch test', [[1,31.2], [2,51.7], [3,0.5]]]
  ]) {
    await picker.selectOption({label});
    await expect(section.getByRole('table')).toHaveCount(0);
    await lab.check(expected);
  }
  await picker.selectOption({label: 'Original report'});
  await lab.check([[1,-118.9], [2,-108], [3,-112]], original.replace('old_ms - new_ms', 'new_ms - old_ms'));
  await lab.finish(waits);
});

test('fixed CPU exercise leads to the six requests and then the two-service puzzle', async ({page}) => {
  const chapter = '/course/android/chapter-read-linux-resource-evidence.html';
  await page.goto(chapter + '#lesson-6');
  await expect(page.getByRole('link', {name:'Examine six service requests', includeHidden:true})).toHaveAttribute('href', 'https://pachulski.dev' + chapter + '#lesson-10');
  const link = page.getByRole('link', {name: 'Try a gateway and two map requests', includeHidden:true});
  await expect(link).toHaveAttribute('href', 'https://pachulski.dev/course/system-design/19-map-deadline.html');
  await page.goto(new URL(await link.getAttribute('href')).pathname);
  await expect(page.getByRole('slider', {name:/Dan arrives/})).toBeAttached();
});

test('the two stopwatch reports use all pairs from the recorded Linux worker, including the slowest improvement', async ({page}) => {
  const traces = require('node:fs');
  function captured(name) {
    const path = require('node:path').join(__dirname, '..', 'labs', 'linux-scheduling', name);
    const text = traces.readFileSync(path, 'utf8').split('exit=0')[0];
    const rows = [...text.matchAll(/worker_tid=(\d+) sampled_tid=(\d+) .*?sum=8000002000000\n  wall=([\d.]+) ms thread_cpu=([\d.]+) ms .*?ready_wait=([\d.]+) ms/g)];
    expect(rows).toHaveLength(6);
    expect(new Set(rows.flatMap(r => [r[1], r[2]])).size).toBe(1);
    return rows.map(r => r.slice(3).map(Number));
  }
  const main = captured('service-wait-output.txt');
  const repeat = captured('service-wait-repeat.txt');
  await page.setViewportSize({width: 320, height: 740});
  await page.goto('/course/android/chapter-read-linux-resource-evidence.html#lesson-10');
  const section = page.locator('section[aria-labelledby="lesson-10"]');
  const picker = section.getByRole('combobox', {name:'Query to try'});
  for (const [label, rows, before, after] of [
    ['Use elapsed time', main, 0, 0],
    ['Use thread CPU time', main, 1, 1],
    ['If CPU cost stayed fixed', main, 0, null],
    ['Repeat the stopwatch test', repeat, 0, 0],
    ['Original report', main, 2, 2]
  ]) {
    await picker.selectOption({label});
    const editor = section.getByRole('textbox');
    const values = (await editor.inputValue()).matchAll(/\((\d+), ([\d.]+), ([\d.]+)\)/g);
    const pairs = [0,2,4].map(i => [1 + i/2, rows[i][before], after === null ? rows[i][1] : rows[i+1][after]]);
    expect(Array.from(values, m => m.slice(1).map(Number)), label).toEqual(pairs);
    expect(await editor.evaluate(e => e.scrollWidth <= e.clientWidth + 1 && e.scrollHeight <= e.clientHeight + 1)).toBe(true);
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1)).toBe(true);
});

test('Docker receipt reports distinguish a retry from the next job, then expose a reused pair', async ({page}) => {
  const lab = await openExercise(page, 'backend-ops/chapter-diagnose-a-running-docker-container', 6);
  const section = page.locator('section[aria-labelledby="lesson-6"]');
  const picker = section.getByRole('combobox', {name:'Query to try'});
  const first = [1,41,1,41,1], last = [4,42,2,42,2];
  const jobs = [first, [2,41,2,41,1], last];
  const original = await lab.start(jobs);
  const traceFile = require('node:path').join(__dirname, '..', 'labs/docker-runtime/attempt-output.txt');
  const trace = require('node:fs').readFileSync(traceFile, 'utf8');
  function recorded(output) {
    return Array.from(output.matchAll(/^(\d+)\/(\d+) .*receipt=(\d+)\/(\d+)$/gm),
      (match, i) => [i+1, ...match.slice(1).map(Number)]);
  }
  function inputs(query) {
    return Array.from(query.matchAll(/\((\d+),(\d+),(\d+),(\d+),(\d+)\)/g), m => m.slice(1).map(Number));
  }
  const stops = recorded(trace.split('PASS.')[0]);
  const reused = recorded(trace.split('attempt.py --reuse')[1]);
  expect(stops).toHaveLength(4);
  expect(reused).toHaveLength(2);
  expect(inputs(original)).toEqual(stops);
  await page.setViewportSize({width:320,height:740});
  for (const [label, rows] of [
    ['Only the attempt', [first, [3,42,1,41,1], last]],
    ['Check both numbers', [first, last]],
    ['Reuse a number', [first, [2,41,1,41,1], last]]
  ]) {
    await picker.selectOption({label});
    await expect(section.getByRole('table')).toHaveCount(0);
    await lab.check(rows);
    expect(await section.getByRole('table').evaluate(e => e.scrollWidth <= e.clientWidth+1)).toBe(true);
    const input = section.getByRole('textbox');
    const expected = label === 'Reuse a number' ? [...reused, ...stops.slice(2)] : stops;
    expect(inputs(await input.inputValue())).toEqual(expected);
    expect(await input.evaluate(e => e.scrollWidth <= e.clientWidth+1 && e.scrollHeight <= e.clientHeight+1)).toBe(true);
  }
  await picker.selectOption({label: 'Original report'});
  await lab.check([first,last], original.replace('WHERE job = file_job', 'WHERE job = file_job AND n = file_n'));
  await lab.finish(jobs);
});

test('Linux reads placement from the two CPU numbers even when the experiment starts apart', async ({page}) => {
  function capture(filename) {
    const file = require('node:path').join(__dirname, '..', 'labs/linux-scheduling', filename);
    const text = require('node:fs').readFileSync(file, 'utf8').split('exit=0')[0];
    const rows = [...text.matchAll(/worker_tid=(\d+) sampled_tid=(\d+) worker_cpu=(\d+) competitor_cpu=(\d+) sum=8000002000000\n  wall=([\d.]+) ms thread_cpu=([\d.]+) ms .*?ready_wait=([\d.]+) ms/g)];
    expect(rows).toHaveLength(6);
    expect(new Set(rows.flatMap(r => [r[1], r[2]]))).toHaveProperty('size', 1);
    return [0,2,4].map(i => {
      const first = rows[i], second = rows[i+1];
      expect(first[3]).toBe(second[3]);
      expect(first[3] === first[4]).not.toBe(second[3] === second[4]);
      return [first[3] === first[4] ? 'S' : 'A', first.slice(5).map(Number), second.slice(5).map(Number)];
    });
  }
  const pairs = [capture('service-wait-output.txt')[0], ...capture('service-wait-reversed.txt')];
  expect(pairs.map(r => r[0])).toEqual(['S','A','A','A']);
  await page.setViewportSize({width:320, height:740});
  const lab = await openExercise(page, 'android/chapter-read-linux-resource-evidence', 11);
  const section = page.locator('section[aria-labelledby="lesson-11"]');
  const picker = section.getByRole('combobox', {name:'Query to try'});
  const editor = section.getByRole('textbox');
  const original = [[1,4.1],[2,-3.2],[3,-9],[4,8.9]];
  const fixed = [[1,4.1],[2,3.2],[3,9],[4,-8.9]];
  const initial = await lab.start(original);
  function verifyRows(sql,clock,lost=false) {
    const rows = [...sql.matchAll(/\((\d+),'([AS?])',([\d.]+),([\d.]+)\)/g)];
    expect(rows.map(([,id,p,a,b]) => [+id,p,+a,+b])).toEqual(
      pairs.map(([p,a,b],i) => [i+1, lost && i===3 ? '?' : p, a[clock], b[clock]]));
  }
  verifyRows(initial,0);
  for (const [label,clock,expected] of [
    ['Flip every pair',0,[[1,-4.1],[2,3.2],[3,9],[4,-8.9]]],
    ['Read the labels',0,fixed],
    ['Compare ready wait',2,[[1,118.9],[2,108],[3,109.5],[4,112.6]]],
    ['Compare CPU time',1,[[1,-114.7],[2,-104.9],[3,-100.6],[4,-121.4]]],
    ['Lose the last label',0,[...fixed.slice(0,3),[4,'NULL']]]
  ]) {
    await picker.selectOption({label});
    await expect(section.getByRole('table')).toHaveCount(0);
    verifyRows(await editor.inputValue(),clock,label === 'Lose the last label');
    expect(await editor.evaluate(e => e.scrollWidth <= e.clientWidth+1 && e.scrollHeight <= e.clientHeight+1)).toBe(true);
    await lab.check(expected);
  }
  await lab.check(fixed, (await editor.inputValue()).replace("'?'", "'A'"));
  await picker.selectOption({label:'Original report'});
  await lab.check(original,initial);
  await lab.finish(original);
});
