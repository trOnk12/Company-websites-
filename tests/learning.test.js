'use strict';

const { test, expect } = require('./fixtures');
const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const CARDS = fs.readdirSync(path.join(ROOT, '_learning'))
  .filter(f => f.endsWith('.md') && f !== 'README.md')
  .map(f => f.replace(/\.md$/, ''));

test.describe('Articles', () => {
  test('generated pages match the Markdown cards', () => {
    // Throws, and fails the test, when someone edited _learning/ without rebuilding.
    execFileSync('node', ['scripts/build-learning.js', '--check'], { cwd: ROOT, stdio: 'pipe' });
  });

  test('Articles is a visible destination from the header and footer', async ({ page }) => {
    await page.goto('/');
    for (const name of ['Sections', 'Footer']) {
      const link = page.getByRole('navigation', { name, exact: true })
        .getByRole('link', { name: 'Articles', exact: true });
      await expect(link).toBeVisible();
      await expect(link).toHaveAttribute('href', 'learning/');
    }
  });

  test('readers can reach the MCP article in two steps and return to its topic', async ({ page }) => {
    await page.goto('/');
    const header = page.getByRole('navigation', { name: 'Sections', exact: true });
    await header.getByRole('link', { name: 'Articles', exact: true }).press('Enter');
    await expect(page).toHaveURL(/\/learning\/$/);
    const topics = page.getByRole('navigation', { name: 'Article topics' }).getByRole('link');
    const jumps = await topics.evaluateAll(as => as.map(a => a.hash));
    expect(jumps[0]).toBe('#ai-mcp');
    expect(new Set(jumps).size).toBe(jumps.length);
    expect(jumps.length).toBeGreaterThanOrEqual(3);
    for (const jump of jumps) await expect(page.locator(jump)).toBeVisible();

    const title = 'A valid MCP result for the wrong trip';
    const topic = page.getByRole('region', { name: 'AI & MCP', exact: true });
    const entry = topic.getByRole('link', { name: title, exact: true });
    await expect(entry).toBeVisible();
    await entry.press('Enter');
    await expect(page).toHaveURL(/\/learning\/mcp-wrong-trip\.html$/);
    await expect(page.locator('h1')).toHaveText(title);
    const results = page.getByRole('region', { name: /Trip ID, Saved/ });
    await results.focus();
    await expect(results).toBeFocused();
    expect(await results.evaluate(el => el.scrollWidth <= el.clientWidth + 1)).toBe(true);
    await page.getByRole('navigation', { name: 'Breadcrumb' }).getByRole('link', { name: 'AI & MCP' }).press('Enter');
    await expect(page).toHaveURL(/\/learning\/#ai-mcp$/);
    await expect(topic.getByRole('heading', { level: 2 })).toBeInViewport();
  });

  test('the shop, the experiments and the regression instructions all point to the right trip', async ({ page }) => {
    for (const path of ['/learning/ai-agent-mcp-queue.html', '/measured/', '/measured/findings/']) {
      await page.goto(path);
      if (path.startsWith('/learning/')) await expect(page.locator('h1')).toContainText('shoes');
      const jump = path === '/measured/findings/' ? '#try-it-without-an-ai-account' : '';
      const link = page.locator(`main a[href$="mcp-wrong-trip.html${jump}"]`).first();
      await expect(link, path).toBeVisible();
      await link.click();
      await expect(page).toHaveURL('/learning/mcp-wrong-trip.html' + jump);
      await expect(page.locator('h1')).toHaveText('A valid MCP result for the wrong trip');
      if (jump) await expect(page.locator(jump)).toBeInViewport();
    }
  });

  test('index lists every card and each link works', async ({ page, request }) => {
    await page.goto('/learning/');
    await expect(page.locator('h1')).toHaveCount(1);
    const hrefs = await page.locator('.log-entry h3 a').evaluateAll(as => as.map(a => a.getAttribute('href')));
    expect(hrefs.sort()).toEqual(CARDS.map(c => `${c}.html`).sort());
    for (const h of hrefs) expect((await request.get(`/learning/${h}`)).ok()).toBeTruthy();
  });

  for (const slug of CARDS) {
    test(`card "${slug}" keeps the playbook's promises`, async ({ page }) => {
      await page.goto(`/learning/${slug}.html`);
      await expect(page.locator('h1')).toHaveCount(1);
      const opening = slug === 'ai-agent-mcp-queue'
        ? ['The line that never ran for the shoes', 'How the jacket’s status ended up on the shoes']
        : ['The gap', 'The click'];
      for (const h of [...opening, 'How I checked it', 'Check yourself', 'Sources']) {
        await expect(page.locator('h2', { hasText: h })).toHaveCount(1);
      }
      // Recall questions are hidden answers without JavaScript.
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
      if (slug === 'ai-agent-mcp-queue') {
        expectedScripts.push({src: '../labs/trip-receipts/cache.js?v=5', defer: true, text: ''});
      }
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
