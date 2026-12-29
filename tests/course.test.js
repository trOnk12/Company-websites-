'use strict';

const { test, expect } = require('./fixtures');
const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const COURSE = JSON.parse(fs.readFileSync(path.join(ROOT, '_course/android/course.json'), 'utf8'));
const PUZZLES = COURSE.modules.flatMap(m => m.puzzles).map(f => f.replace(/\.md$/, ''));
// Every live course, for the tests that every puzzle must pass.
const COURSES = fs.readdirSync(path.join(ROOT, '_course')).filter(d => fs.existsSync(path.join(ROOT, '_course', d, 'course.json')))
  .map(id => {
    const { modules } = JSON.parse(fs.readFileSync(path.join(ROOT, '_course', id, 'course.json'), 'utf8'));
    const groups = modules.map(m => m.puzzles.map(f => f.replace(/\.md$/, '')));
    return { id, groups, puzzles: groups.flat() };
  });

test.describe('Course', () => {
  test('generated pages match the sources', () => {
    execFileSync('node', ['scripts/build-course.js', '--check'], { cwd: ROOT, stdio: 'pipe' });
  });

  test('home page links to the course from both navs', async ({ page }) => {
    await page.goto('/');
    for (const nav of ['nav[aria-label="Sections"] .primary-links', 'nav[aria-label="Footer"]']) {
      await expect(page.locator(`${nav} a[href="course/"]`)).toBeAttached();
    }
  });

  test('home keeps the catalog visible and opens the menu by keyboard', async ({ page }) => {
    await page.goto('/');
    const header = page.getByRole('navigation', { name: 'Sections', exact: true });
    const courses = header.getByRole('link', { name: 'Courses', exact: true });
    const trigger = header.getByRole('button', { name: 'Menu' });
    const menu = header.locator('#home-menu');
    await expect(courses).toBeInViewport();
    await expect(header.getByRole('link', {name:'Articles', exact:true})).toBeInViewport();
    if (page.viewportSize().width < 832) {
      await expect(menu).toBeHidden();
      await trigger.press('Enter');
      await expect(menu.getByRole('link')).toHaveText(['Experience', 'Services', 'Courses', 'Articles', 'Contact']);
      await page.keyboard.press('Tab');
      await expect(menu.getByRole('link', { name: 'Experience' })).toBeFocused();
      await page.keyboard.press('Escape');
      await expect(menu).toBeHidden();
      await expect(trigger).toBeFocused();
    } else {
      await expect(trigger).toBeHidden();
      await expect(header.getByRole('link')).toHaveText(['Experience', 'Services', 'Courses', 'Articles', 'Contact']);
    }

    const paths = page.getByRole('navigation', { name: 'Course paths' });
    const homePaths = await paths.getByRole('link').evaluateAll(as => as.map(a => [a.hash, a.querySelector('strong').textContent]));
    expect(homePaths).toHaveLength(5);
    await paths.getByRole('link', { name: /Backend & system design/ }).click();
    await expect(page).toHaveURL(/\/course\/#backend$/);
    await expect(page.getByRole('heading', { name: 'Backend & system design', level: 2 })).toBeVisible();
    const catalogPaths = await paths.getByRole('link').evaluateAll(as => as.map(a => [a.hash, a.textContent]));
    expect(catalogPaths).toEqual(homePaths);
  });

  test('the catalog links every live course', async ({ page }) => {
    await page.goto('/course/');
    await expect(page.locator('h1')).toHaveCount(1);
    const allCards = page.locator('.course-card h3 a');
    await expect(allCards.first()).toBeVisible();
    const links = await allCards.evaluateAll(as => as.map(a => a.getAttribute('href')).sort());
    expect(links).toEqual(COURSES.map(c => c.id + '/').sort());
    const inPath = id => page.locator(`#${id} .course-card`).evaluateAll(cards => cards.map(c => c.dataset.progress));
    expect(await inPath('mobile')).toEqual(['android', 'ios', 'kmp', 'compose', 'perf', 'ble']);
    expect(await inPath('backend')).toEqual(['backend-ops', 'docker', 'system-design']);
    expect(await inPath('networks')).toEqual(['security', 'sysdesign', 'transport']);
    expect(await inPath('ai-mobile')).toEqual(['llm']);
    expect(await inPath('foundations')).toEqual(['structures', 'jvm', 'testing']);
    await expect(page.locator('#device a[href="ble/"]')).toBeVisible();
    await expect(page.locator('#group-4 a[href="testing/"]')).toBeVisible();
    await expect(page.locator('#backend .reservation-preview')).toBeVisible();
    await expect(page.locator('#backend a[href="structures/"]')).toBeVisible();
    await expect(page.locator('#backend a[href="jvm/"]')).toBeVisible();
    await expect(page.locator('#ai-mobile a[href="../learning/word-matching-vs-embeddings"]')).toBeVisible();
    await expect(page.locator('#ai-mobile a[href="../measured/006-mcp-preview/"]')).toBeVisible();
    await expect(page.locator('[data-progress="sysdesign"] a[href="security/"]')).toBeVisible();
    await expect(page.locator('[data-progress="transport"] a[href="sysdesign/"]')).toBeVisible();
    await expect(page.locator('.catalog-tools a[href="me"]')).toHaveText('My progress');
    await page.locator('.catalog-tools a[href="#labs"]').click();
    await expect(page.locator('#labs h2')).toBeInViewport();
    const labLinks = await page.locator('#labs a').evaluateAll(as => as.map(a => a.getAttribute('href')).sort());
    expect(labLinks).toEqual(require('../scripts/content-map').labs.map(lab => '../' + lab.href).sort());
  });

  test('catalog search ranks course aliases and respects word boundaries', async ({ page }) => {
    await page.goto('/course/');
    const field = page.getByRole('searchbox');
    const hits = page.locator('.catalog-search a');
    for (const [term, target] of [['kMp', 'kmp/'], ['Kotlin Multiplatform', 'kmp/'], ['BLE', 'ble/']]) {
      await field.fill(term);
      await expect(hits.first()).toHaveAttribute('href', target);
      await expect(field).toBeFocused();
    }
    const more = page.locator('.catalog-search details');
    await expect(more).not.toHaveAttribute('open');
    await more.locator('summary').press('Enter');
    await expect(more.locator('a').first()).toBeVisible();
    await expect(page.locator('.catalog-search a[href^="compose/"]')).toHaveCount(0);
    await expect(page.locator('.catalog-search a[href^="ble/chapter-"]').first()).toBeVisible();
    await field.fill('KMP Swift');
    await expect(page.locator('.catalog-search a[href^="kmp/05-"]').first()).toBeVisible();
    await field.fill('xyznohits');
    await expect(page.locator('.catalog-search [role="status"]')).toContainText('No results');
    await expect(more).toBeHidden();
    await field.clear();
    await expect(page.locator('.catalog-search [role="status"]')).toBeEmpty();
    await expect(hits).toHaveCount(0);
  });

  test('catalog search separates MCP articles, experiments and labs and finds TalkBack', async ({ page }) => {
    await page.goto('/course/');
    const search = page.locator('.catalog-search');
    await search.getByRole('searchbox').fill('MCP');
    for (const [kind, href] of [
      ['Article', '../learning/ai-agent-mcp-queue'],
      ['Experiment', '../measured/006-mcp-preview/'],
      ['Lab', '../labs/trip-receipts/'],
    ]) {
      const row = search.locator('li').filter({ has: page.locator(`a[href="${href}"]`) });
      await expect(row).toBeVisible();
      await expect(row.locator('.small')).toHaveText(kind);
    }
    await search.getByRole('searchbox').fill('TalkBack');
    await expect(search.locator('a[href="../learning/android-talkback-selection"]')).toBeVisible();
    await expect(search.locator('a[href="../measured/005-compose-accessibility/"]')).toBeVisible();
    await expect(search.locator('a[href="../learning/ai-agent-mcp-queue"]')).toHaveCount(0);
  });

  test('the catalog demo reads the saved reservation after either arrival order', async ({ page }) => {
    await page.goto('/course/');
    const preview = page.getByRole('region', { name: 'Two requests. One space.' });
    const result = preview.getByRole('status');
    const ada = preview.getByRole('button', { name: 'Ada first' });
    await ada.press('Enter');
    await expect(result).toHaveText(/Ada: confirmed\s+Ben: lot full\s+Saved booking: Ada · 0 spaces free/);
    await expect(ada).toBeFocused();
    await preview.getByRole('button', { name: 'Ben first' }).click();
    await expect(result).toHaveText(/Ben: confirmed\s+Ada: lot full\s+Saved booking: Ben · 0 spaces free/);
  });

  test('the phone catalog opens with search and course choices', async ({ page }) => {
    await page.setViewportSize({ width: 393, height: 760 });
    await page.goto('/course/');
    await expect(page.getByRole('searchbox', { name: 'Search courses, articles and labs' })).toBeInViewport();
    await expect(page.locator('.course-card h3 a').first()).toBeInViewport();
    await expect(page.getByRole('region', { name: 'Two requests. One space.' })).not.toBeInViewport();
  });

  test('overview starts at the first puzzle and lists every puzzle', async ({ page }) => {
    await page.goto('/course/android/');
    await expect(page.locator('h1')).toHaveCount(1);
    await expect(page.locator('[data-resume="android"]')).toHaveAttribute('href', `${PUZZLES[0]}`);
    for (const p of PUZZLES) await expect(page.locator(`.modules a[href="${p}"]`)).toHaveCount(1);
  });

  // Check all three kinds of links on one visit. A module remains small as the catalog grows.
  for (const c of COURSES) c.groups.forEach((group, index) => {
    test(`${c.id}: puzzles chain in module ${index + 1} with next, back and prerequisite links`, async ({ page }) => {
      test.setTimeout(90000);
      const P = c.puzzles;
      for (const slug of group) {
        const i = P.indexOf(slug);
        await page.goto(`/course/${c.id}/${P[i]}.html`);
        await expect(page.locator('.progress a[aria-current="page"]')).toHaveText(String(i));
        if (i < P.length - 1) await expect(page.locator('.pager .next-puzzle a')).toHaveAttribute('href', `${P[i + 1]}`);
        if (i > 0) {
          await expect(page.locator('.pager a').first()).toHaveAttribute('href', `${P[i - 1]}`);
          await expect(page.locator('.builds-on:not(.from-other)')).toHaveCount(1);
        }
        const links = await page.locator('.builds-on li a').evaluateAll(as => as.map(a => ({
          href: a.getAttribute('href'), external: Boolean(a.closest('.from-other'))
        })));
        for (const { href, external } of links) {
          if (external) {
            const other = COURSES.find(o => href.startsWith('../' + o.id + '/'));
            expect(other, href).toBeDefined();
            expect(other.puzzles.map(slug => `../${other.id}/${slug}`)).toContain(href);
          } else {
            // A missing destination has index -1, which also passes a bare less-than check.
            expect(P.slice(0, i), P[i]).toContain(href);
          }
        }
      }
    });
  });

  for (const { id, slug } of COURSES.flatMap(c => c.puzzles.map(slug => ({ id: c.id, slug })))) {
    test(`${id}: puzzle "${slug}" steps through its diagram without JavaScript`, async ({ page }) => {
      // Leave browser automation running while withholding all site JavaScript.
      await page.route('**/*.js', route => route.abort());
      await page.goto(`/course/${id}/${slug}.html`);
      await expect(page.locator('html')).not.toHaveClass(/\bjs\b/);
      const expectedScripts = ['../progress-index.js', '../course.js'];
      if (await page.locator('[data-sql-exercise]').count()) expectedScripts.push('../../labs/sql/lesson.js');
      if (await page.locator('[data-read-path]').count()) expectedScripts.push('../../labs/read-path/experiments.js', '../../labs/read-path/lesson.js');
      if (await page.locator('[data-code-snippet]').count()) expectedScripts.push('../../snippets.js');
      expectedScripts.push('/menu.js');
      expect(await page.locator('script').evaluateAll(tags => tags.map(tag => tag.getAttribute('src'))))
        .toEqual(expectedScripts);
      // One main diagram. Extra diagrams live inside optional explanations.
      await expect(page.locator('.stepper:not(.depth-puzzle .stepper)')).toHaveCount(1);
      for (const stepper of await page.locator('.stepper').all()) {
        const panel = stepper.locator('xpath=ancestor::details[1]');
        if (await panel.count()) await panel.locator(':scope > summary').click();
        const steps = await stepper.locator('> input').count();
        expect(steps).toBeGreaterThan(1);
        const caps = stepper.locator('.caps > li');
        await expect(caps.nth(0)).toBeVisible();
        await expect(caps.nth(1)).toBeHidden();
        for (let k = 1; k < steps; k++) {
          await caps.nth(k - 1).locator('label.next').click();
          await expect(caps.nth(k)).toBeVisible();
          await expect(caps.nth(k - 1)).toBeHidden();
        }
      }
      // Every check is a question with exactly one right answer.
      const quizzes = page.locator('fieldset.quiz');
      expect(await quizzes.count()).toBeGreaterThan(0);
      for (const q of await quizzes.all()) expect(await q.locator('input[data-ok]').count()).toBe(1);
      for (const a of await page.locator('#sources ul a').evaluateAll(as => as.map(a => a.href))) expect(a).toMatch(/^https:\/\//);
    });
  }

  test('every page counts visits with GoatCounter and nothing else external', async ({ page }) => {
    const pages = ['/', '/learning/', '/course/', '/course/android/', ...PUZZLES.map(s => `/course/android/${s}.html`)];
    for (const p of pages) {
      const hosts = new Set();
      page.on('request', req => { const u = new URL(req.url()); if (!['localhost', '127.0.0.1'].includes(u.hostname)) hosts.add(u.hostname); });
      await page.goto(p);
      const html = await page.content();
      expect(html, p).toContain('tronk12.goatcounter.com/count?p=');
      for (const h of hosts) expect(h, p).toBe('tronk12.goatcounter.com');
      page.removeAllListeners('request');
    }
  });

  test('a puzzle unlocks the next one only when every answer is right', async ({ page }) => {
    await page.goto(`/course/android/${PUZZLES[0]}.html`);
    const next = page.locator('.pager .next-puzzle a');
    await expect(next).toHaveAttribute('aria-disabled', 'true');
    const quizzes = page.locator('fieldset.quiz');
    const n = await quizzes.count();
    // A wrong answer shows its own "Not quite" explanation (only that one) and keeps the lock.
    await quizzes.nth(0).locator('input:not([data-ok]) + label').first().click();
    await expect(quizzes.nth(0).locator('.fb.no:visible')).toHaveCount(1);
    await expect(next).toHaveAttribute('aria-disabled', 'true');
    for (let i = 0; i < n; i++) await quizzes.nth(i).locator('input[data-ok] + label').click();
    await expect(quizzes.nth(0).locator('.fb.ok')).toBeVisible();
    await expect(next).toHaveAttribute('aria-disabled', 'false');
    // Progress is remembered: the overview now shows puzzle 0 done and offers to continue.
    await page.goto('/course/android/');
    await expect(page.locator(`.modules li[data-n="0"]`)).toHaveAttribute('data-state', 'done');
    await expect(page.locator('[data-resume]')).toContainText('Continue: The kernel is in charge');
  });

  test('a module check marks the puzzles you answered right, and points to the first one you missed', async ({ page }) => {
    await page.goto('/course/ble/check-1.html');
    const qs = page.locator('fieldset.quiz');
    const n = await qs.count();
    for (let i = 0; i < n; i++) await qs.nth(i).locator(i === 1 ? 'input:not([data-ok]) + label' : 'input[data-ok] + label').first().click();
    await expect(page.locator('.check-result')).toContainText('Start with puzzle 1');
    await page.goto('/course/ble/');
    await expect(page.locator('.modules li[data-n="0"]')).toHaveAttribute('data-state', 'done');
    await expect(page.locator('.modules li[data-n="1"]')).toHaveAttribute('data-state', 'next');
  });

  test('the clarity lint is clean', () => {
    execFileSync('node', ['scripts/lint-course.js'], { cwd: ROOT, stdio: 'pipe' });
  });

  test('a wrong answer names the mismatch and "Show me" jumps to the step that fixes it', async ({ page }) => {
    await page.goto(`/course/android/${PUZZLES[0]}.html`);
    const q = page.locator('fieldset.quiz').first();
    const wrong = q.locator('input:not([data-ok])').first();
    await page.locator(`label[for="${await wrong.getAttribute('id')}"]`).click();
    const fb = q.locator('.fb.no:visible');
    await expect(fb).toContainText('Not quite.');
    const show = fb.locator('.show-me');
    const target = await show.getAttribute('data-step');
    await show.click();
    await expect(page.locator(`#${target}`)).toBeChecked();
    const step = Number(target.split('-').pop());
    await expect(page.locator('.stepper .caps > li').nth(step - 1)).toBeVisible();
  });

  test('opening a puzzle early points back to the one it builds on', async ({ page }) => {
    await page.goto(`/course/android/${PUZZLES[3]}.html`);
    const review = page.locator('.builds-on > details');
    await expect(review.locator('summary').first()).toContainText('Building blocks to review');
    await review.locator('summary').first().click();
    const prerequisite = review.locator('li details[open] a');
    await expect(prerequisite).toBeVisible();
    await expect(prerequisite).toHaveAttribute('href', new RegExp(`${PUZZLES[2]}$`));
  });

  test('every course offers an Obsidian vault that is a real zip with a note per puzzle', async ({ page, request }) => {
    for (const c of COURSES) {
      await page.goto(`/course/${c.id}/`);
      const link = page.locator(`a[href="${c.id}-obsidian.zip"][download]`);
      await expect(link).toBeVisible();
      const res = await request.get(`/course/${c.id}/${c.id}-obsidian.zip`);
      expect(res.status()).toBe(200);
      const body = await res.body();
      expect(body.subarray(0, 2).toString()).toBe('PK');
      // The zip's central directory lists one "NN Title.md" note per puzzle.
      const names = [];
      for (let i = body.indexOf('PK\x01\x02', 0, 'latin1'); i !== -1; i = body.indexOf('PK\x01\x02', i + 4, 'latin1')) names.push(body.toString('utf8', i + 46, i + 46 + body.readUInt16LE(i + 28)));
      expect(names.filter(n => /\/\d\d [^/]+\.md$/.test(n)).length, c.id).toBe(c.puzzles.length);
    }
  });

  test('Continue with Claude writes a tutor prompt from your progress and weak spots', async ({ page }) => {
    await page.goto(`/course/kmp/`);
    await page.evaluate(() => {
      localStorage.setItem('course:kmp:done', JSON.stringify(['one-kotlin-many-machines', 'what-every-target-has']));
      localStorage.setItem('course:kmp:missed', JSON.stringify([{ s: 'what-every-target-has', q: 'A weak spot question?' }]));
    });
    await page.reload();
    await page.locator('[data-tutor="kmp"]').click();
    const prompt = page.locator('.tutor-prompt');
    await expect(prompt).toBeVisible();
    const text = await prompt.inputValue();
    expect(text).toContain('Kotlin Multiplatform');
    expect(text).toMatch(/✓ 0\. /);
    expect(text).toMatch(/· 2\. /);
    expect(text).toContain('Puzzle 1: A weak spot question?');
    expect(text).toContain('next is puzzle 2');
    await expect(page.locator('.tutor-status')).not.toBeEmpty();
  });

  test('KMP can resume from the catalog and optional depth has its own reveal', async ({ page }) => {
    const [first, next] = COURSES.find(c => c.id === 'kmp').puzzles;
    await page.goto(`/course/kmp/${first}.html#go-deeper-how-does-a-processor-add-two-numbers`);
    const depth = page.locator('.depth-puzzle').first();
    await expect(depth).toHaveAttribute('open', '');
    await expect(depth.locator('.recall p')).toBeHidden();
    await depth.locator('.recall summary').click();
    await expect(depth.locator('.recall p')).toContainText('the second gets 5');
    await expect(depth.getByRole('link', { name: 'Back to the main puzzle' })).toHaveAttribute('href', '#the-building-block');

    await page.evaluate(() => localStorage.setItem('course:kmp:done', JSON.stringify(['one-kotlin-many-machines'])));
    await page.goto('/course/');
    const card = page.locator('.course-card[data-progress="kmp"]');
    await expect(card.locator('progress')).toHaveAttribute('value', '1');
    await expect(card.getByRole('link', { name: 'Continue learning' })).toHaveAttribute('href', `kmp/${next}`);
  });

  test('a wrong answer is remembered as a weak spot', async ({ page }) => {
    await page.goto(`/course/kmp/${COURSES.find(c => c.id === 'kmp').puzzles[0]}.html`);
    await page.locator('fieldset.quiz').first().locator('input:not([data-ok]) + label').first().click();
    const missed = await page.evaluate(() => JSON.parse(localStorage.getItem('course:kmp:missed') || '[]'));
    expect(missed.length).toBe(1);
    expect(missed[0].s).toBe('one-kotlin-many-machines');
  });

  test('Your learning shows progress, what to learn next, and weak spots', async ({ page }) => {
    await page.goto('/course/me.html');
    await expect(page.locator('.me-next li')).not.toHaveCount(0);
    await page.evaluate(() => {
      localStorage.setItem('course:kmp:done', JSON.stringify(['one-kotlin-many-machines', 'what-every-target-has']));
      localStorage.setItem('course:kmp:missed', JSON.stringify([{ s: 'what-every-target-has', q: 'A weak spot?' }]));
    });
    await page.reload();
    await expect(page.locator('.me-next li').first()).toContainText(/./);
    await expect(page.locator('.me-next a').first()).toHaveAttribute('href', /^kmp\/02-/);
    await expect(page.locator('.me-weak')).toContainText('A weak spot?');
    await expect(page.locator('.me-courses progress').first()).toBeAttached();
  });

  test('the diagram player plays on its own and can be paused', async ({ page }) => {
    await page.goto(`/course/android/${PUZZLES[0]}.html`);
    const play = page.locator('.player .play');
    await play.scrollIntoViewIfNeeded();
    await expect(play).toHaveAttribute('aria-pressed', 'true', { timeout: 5000 });
    await expect(page.locator('.stepper .caps > li').nth(1)).toBeVisible({ timeout: 12000 });
    await play.click();
    await expect(play).toHaveAttribute('aria-pressed', 'false');
  });

  test('code names open the real source, pinned to a commit', async ({ page }) => {
    await page.goto(`/course/android/16-the-main-threads-queue.html`);
    const ref = page.locator('.ref', { has: page.locator(':scope > code', { hasText: /^Looper\.loop\(\)$/ }) }).first();
    await expect(ref.locator('.pop')).toBeHidden();
    await ref.hover();
    await expect(ref.locator('.pop')).toBeVisible();
    await expect(ref.locator('.pop-code')).toContainText('for (;;)');
    expect(await ref.locator('.pop a').getAttribute('href')).toMatch(/github\.com\/aosp-mirror\/platform_frameworks_base\/blob\/[0-9a-f]{40}\/.+#L\d+$/);
  });

  test('course pages fit a phone screen', async ({ page }) => {
    for (const p of ['/course/', '/course/android/', ...PUZZLES.map(s => `/course/android/${s}.html`)]) {
      await page.goto(p);
      const [scroll, client] = await page.evaluate(() => [document.documentElement.scrollWidth, document.documentElement.clientWidth]);
      expect(scroll, p).toBeLessThanOrEqual(client);
    }
  });

  test('progress is saved by puzzle name and survives renumbering (old saves migrate)', async ({ page }) => {
    await page.goto('/course/perf/');
    await page.evaluate(() => { localStorage.clear(); localStorage.setItem('course:perf:mastered', '[0,1]'); });
    await page.reload();
    // Before the perf course grew, puzzles 0 and 1 were "A photo or a diary" and "Reading the flames".
    await expect(page.locator('.modules li[data-n="2"]')).toHaveAttribute('data-state', 'done');
    await expect(page.locator('.modules li[data-n="3"]')).toHaveAttribute('data-state', 'done');
    await expect(page.locator('.modules li[data-n="0"]')).toHaveAttribute('data-state', 'next');
    expect(JSON.parse(await page.evaluate(() => localStorage.getItem('course:perf:done')))).toEqual(['a-photo-or-a-diary', 'reading-the-flames']);
  });
});

test('an unfinished visit appears in Your learning before the first pass', async ({ page }) => {
  await page.goto('/course/compose/10-pixels-and-voiceover.html');
  await expect(page.locator('.gate-msg')).toContainText('mark this puzzle as passed');
  await page.goto('/course/me.html');
  await expect(page.locator('.me-next a[href="compose/10-pixels-and-voiceover"]')).toBeVisible();
  await expect(page.locator('.me-course').filter({ has: page.locator('a[href="compose/"]') })).toContainText('0 passed');
});
