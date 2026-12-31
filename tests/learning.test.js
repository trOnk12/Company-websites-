'use strict';

const { test, expect } = require('./fixtures');
const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const STUDIES = fs.readdirSync(path.join(ROOT, 'measured')).filter(f => /^\d{3}-/.test(f)).sort();
const CARDS = fs.readdirSync(path.join(ROOT, '_learning'))
  .filter(f => f.endsWith('.md') && f !== 'README.md')
  .map(f => f.replace(/\.md$/, ''));

test.describe('Articles', () => {
  test('generated pages match the Markdown cards', () => {
    // Throws, and fails the test, when someone edited _learning/ without rebuilding.
    execFileSync('node', ['scripts/build-learning.js', '--check'], { cwd: ROOT, stdio: 'pipe' });
  });

  test('home page links to Articles from both primary navigation and footer', async ({ page }) => {
    await page.goto('/');
    for (const nav of ['.primary-links', 'nav[aria-label="Footer"]']) {
      await expect(page.locator(`${nav} a[href="learning/"]`)).toBeAttached();
    }
  });

  test('index lists every card and each link works', async ({ page, request }) => {
    await page.goto('/learning/');
    await expect(page.locator('h1')).toHaveCount(1);
    const hrefs = await page.locator('#articles .log-entry h3 a').evaluateAll(as => as.map(a => a.getAttribute('href')));
    expect(hrefs.sort()).toEqual([...CARDS].sort());
    for (const h of hrefs) expect((await request.get(`/learning/${h}`)).ok()).toBeTruthy();
  });

  test('search finds both MCP examples and restores the filtered results on return', async ({ page }) => {
    await page.goto('/learning/');
    const results = page.locator('.article-index li.log-entry:visible h3 a');
    const topic = page.getByRole('combobox', { name: 'Topic', exact: true });
    const format = page.getByRole('combobox', { name: 'Format', exact: true });
    const search = page.getByRole('searchbox');
    await search.fill('BLE');
    await expect(results).toHaveAttribute('href', 'ble-uuid-says-what-not-which');
    await search.fill('AI MCP');
    await expect(results).toHaveCount(2);
    await search.fill('MCP');
    await expect(search).toBeFocused();
    await expect(results).toHaveText(['Why did the bot say my shoes had shipped?', 'My MCP tool made a fixed button look broken']);
    await format.selectOption('article');
    await expect(results).toHaveCount(1);
    await results.first().click();
    await expect(page.locator('.article-lessons a[href*="/llm/"]')).toHaveAttribute('href', /#lesson-1$/);
    await page.goBack();
    await expect(search).toHaveValue('MCP');
    await expect(results).toHaveCount(1);
    await topic.selectOption('accessibility');
    await expect(page.locator('#article-status')).toContainText('No matches');
    await expect(results).toHaveCount(0);
    await format.selectOption('experiment');
    await expect(results).toHaveAttribute('href', '../measured/006-mcp-preview/');
    await page.getByRole('button', { name: 'Clear filters' }).click();
    await expect(search).toBeFocused();
    await expect(results).toHaveCount(CARDS.length + STUDIES.length);
    await expect(page.locator('#article-status')).toHaveText((CARDS.length + STUDIES.length) + ' results');
  });

  test('archive links to every numbered experiment and the lab directory', async ({page, request}) => {
    await page.goto('/learning/');
    const hrefs = await page.locator('#experiments .log-entry h3 a').evaluateAll(as => as.map(a => a.getAttribute('href')));
    expect(hrefs.sort()).toEqual(STUDIES.map(id => '../measured/' + id + '/'));
    for (const id of STUDIES) expect((await request.get('/measured/' + id + '/')).ok()).toBeTruthy();
    await expect(page.locator('.article-index a[href="../course/#labs"]')).toBeVisible();
  });

  test('each linked lesson has a direct route back to its article or experiment', () => {
    const { articles, experiments } = require('../scripts/content-map');
    for (const item of [...articles, ...experiments]) {
      for (const href of item.lessons) {
        const [route, fragment] = href.split('#');
        const html = fs.readFileSync(path.join(ROOT, route + '.html'), 'utf8');
        if (fragment) expect(html, href).toContain('id="' + fragment + '"');
        expect(html, href).toContain('href="../../' + item.href + '"');
      }
    }
  });

  test.describe('without JavaScript', () => {
    test.use({ javaScriptEnabled: false });
    test('articles, experiments, breadcrumbs and lessons stay reachable', async ({ page }) => {
      await page.goto('/learning/');
      await expect(page.locator('#article-filters')).toBeHidden();
      await expect(page.locator('#articles .log-entry:visible')).toHaveCount(CARDS.length);
      await page.locator('a[href="#experiments"]').click();
      await expect(page).toHaveURL(/#experiments$/);
      await expect(page.locator('#experiments a').first()).toBeInViewport();
      await page.locator('#articles a[href="android-talkback-selection"]').press('Enter');
      await expect(page.locator('.article-lessons a')).toHaveAttribute('href', /compose\/chapter-.+#lesson-3$/);
      await page.getByRole('navigation', { name: 'Breadcrumb' }).getByText('Articles').click();
      await expect(page).toHaveURL(/\/learning\/$/);
    });
  });

  for (const slug of CARDS) {
    test(`card "${slug}" keeps the playbook's promises`, async ({ page }) => {
      await page.goto(`/learning/${slug}.html`);
      await expect(page.locator('h1')).toHaveCount(1);
      await expect(page.locator('.primary-links [aria-current="page"]')).toHaveText('Articles');
      await expect(page.locator('.lesson-context a[href="./"]')).toHaveText('Articles');
      const lessons = await page.locator('.article-lessons a').evaluateAll(as => as.map(a => a.getAttribute('href')));
      const entry = require('../scripts/content-map').articles.find(item => item.href === 'learning/' + slug);
      expect(lessons).toEqual(entry.lessons.map(href => '../' + href));
      const opening = slug === 'ai-agent-mcp-queue'
        ? ['The line that never ran for the shoes', 'How the jacket’s status ended up on the shoes']
        : slug === 'agent-handoff' ? ['Would you follow the previous note?', 'Where did the two runs diverge?']
        : slug === 'the-901st-second' ? ['Would you accept this change?', 'Where did the second go?']
        : ['The gap', 'The click'];
      for (const h of [...opening, 'How I checked it', 'Check yourself', 'Sources']) {
        await expect(page.locator('h2', { hasText: h })).toHaveCount(1);
      }
      // Recall questions are hidden answers without JavaScript.
      if (slug === 'review-a-coding-agent') await page.goto('/learning/review-a-coding-agent#check-yourself');
      const recall = page.locator('details.recall');
      expect(await recall.count()).toBeGreaterThan(0);
      await expect(recall.first().locator('p')).toBeHidden();
      await recall.first().locator('summary').click();
      await expect(recall.first().locator('p')).toBeVisible();
      // Sources are real external links.
      const sources = await page.locator('#sources ~ ul a, #sources + ul a').evaluateAll(as => as.map(a => a.href));
      expect(sources.length).toBeGreaterThan(0);
      sources.forEach(s => expect(s).toMatch(/^https:\/\//));
      // Only cards with code fences may load the local copy control.
      await expect(page.locator('footer')).toContainText('Drafted with AI');
      const markdown = fs.readFileSync(path.join(ROOT, '_learning', slug + '.md'), 'utf8');
      const hasCode = /^```/m.test(markdown);
      const scripts = await page.locator('script').evaluateAll(nodes =>
        nodes.map(node => ({ src: node.getAttribute('src'), defer: node.defer, text: node.textContent })));
      const gate = '/count-views.js';
      expect(scripts.filter(s => s.src === gate)).toEqual([{ src: gate, defer: true, text: '' }]);
      const expectedScripts = hasCode ? [{src: '../snippets.js', defer: true, text: ''}] : [];
      if (slug === 'review-a-coding-agent') expectedScripts.unshift(
        {src:'../labs/agent-review/study.js',defer:true,text:''},
        {src:'../labs/agent-review/interview.js',defer:true,text:''}
      );
      if (slug === 'agent-handoff') expectedScripts.unshift({src:'../labs/agent-review/handoff.js',defer:true,text:''});
      if (slug === 'the-901st-second') {
        expectedScripts.unshift({src: '../labs/agent-review/clock.js', defer: true, text: ''});
      }
      if (slug === 'ai-agent-mcp-queue') {
        expectedScripts.push({src: '../labs/trip-receipts/cache.js?v=7', defer: true, text: ''});
      }
      expectedScripts.push({src: '/menu.js', defer: true, text: ''});
      expect(scripts.filter(s => s.src !== gate)).toEqual(expectedScripts);
      await expect(page.locator('img.gc')).toHaveCount(0);
      expect(await page.locator('noscript').textContent()).toContain('https://tronk12.goatcounter.com/count?p=' + encodeURIComponent('/learning/' + slug) + '"');
      const csp = await page.$eval('meta[http-equiv="Content-Security-Policy"]', el => el.content);
      const directives = csp.split(';').map(d => d.trim()).filter(d => d.startsWith('script-src'));
      expect(directives).toEqual(["script-src 'self'"]);
    });
  }

  test('cards stay readable on phones without sideways scrolling', async ({ page }) => {
    for (const p of ['/learning/', ...CARDS.map(c => `/learning/${c}.html`)]) {
      await page.goto(p);
      const [scroll, client] = await page.evaluate(() =>
        [document.documentElement.scrollWidth, document.documentElement.clientWidth]);
      expect(scroll, p).toBeLessThanOrEqual(client);
    }
  });

  test('every card has its own link-preview image', async ({ page, request }) => {
    for (const c of CARDS) {
      await page.goto(`/learning/${c}.html`);
      const img = await page.$eval('meta[property="og:image"]', el => el.content);
      expect(img).toBe(`https://pachulski.dev/learning/og/${c}.png`);
      const res = await request.get(`/learning/og/${c}.png`);
      expect(res.ok(), `learning/og/${c}.png is missing: run npm run og:learning`).toBeTruthy();
      expect(res.headers()['content-type']).toMatch(/image\/png/);
    }
  });

  test('Atom feed lists every card and is linked from the pages', async ({ page, request }) => {
    const xml = await (await request.get('/learning/feed.xml')).text();
    expect(xml).toContain('<feed xmlns="http://www.w3.org/2005/Atom">');
    for (const c of CARDS) expect(xml).toContain(`<id>https://pachulski.dev/learning/${c}</id>`);
    await page.goto('/learning/');
    const href = await page.$eval('link[rel="alternate"][type="application/atom+xml"]', el => el.href);
    expect(href).toMatch(/\/learning\/feed\.xml$/);
  });

  test('sitemap lists the learning pages', async ({ request }) => {
    const xml = await (await request.get('/sitemap.xml')).text();
    expect(xml).toContain('https://pachulski.dev/learning/');
    for (const c of CARDS) expect(xml).toContain(`https://pachulski.dev/learning/${c}`);
  });
});
