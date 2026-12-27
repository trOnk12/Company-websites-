'use strict';

const { test, expect } = require('@playwright/test');

// Use only local site files. Collect the outgoing pixel before any traffic can leave the test.
async function mirror(page,request) {
  const hits=[];
  await page.addInitScript(()=>{
    Object.defineProperty(navigator,'webdriver',{get:()=>false});
    Object.defineProperty(navigator,'doNotTrack',{get:()=>location.search.includes('dnt=1')?'1':null});
    document.addEventListener('click',e=>{
      if(e.target.closest('a[href^="mailto:"]'))e.preventDefault();
    },true);
  });
  await page.route('**/*',async r=>{
    const url=new URL(r.request().url());
    if(url.origin==='https://pachulski.dev'){
      return r.fulfill({response:await request.get(url.pathname)});
    }
    if(url.origin==='https://tronk12.goatcounter.com'){
      hits.push({params:url.searchParams,ref:r.request().headers().referer});
      return r.fulfill({status:200,body:''});
    }
    return r.abort();
  });
  return hits;
}

async function expectCampaign(hits, code, events) {
  const expected = events.map(name => `b2b/${name}/${code}`).sort();
  await expect.poll(() => hits.map(h => h.params.get('p')).sort()).toEqual(expected);
  for (const { params, ref } of hits) {
    expect(ref).toBeUndefined();
    expect(params.get('r')).toBe('linkedin');
    expect(new URLSearchParams(params.get('q')).get('utm_campaign')).toBe('b2b-' + code);
    expect(Number(params.get('s'))).toBeGreaterThan(0);
    expect(decodeURIComponent(params.toString())).not.toMatch(/SECRET|gmail|@|mailto|subject/);
  }
}

test('the review counts the demo, report, successful copy and repeat contact until opted out', async ({ page, request }) => {
  const hits = await mirror(page, request);
  await page.addInitScript(() => {
    // Exercise both clipboard outcomes without touching the actual clipboard or opening a PDF viewer.
    Object.defineProperty(navigator, 'clipboard', { value: {
      async writeText(text) {
        if (!window.canCopy) throw new DOMException('Denied', 'NotAllowedError');
        window.copiedAddress = text;
      },
    } });
    document.addEventListener('click', event => {
      if (event.target.closest('a[href="przeglad-rezerwacji.pdf"]')) event.preventDefault();
    }, true);
  });
  await page.goto('https://pachulski.dev/automatyzacja/?utm_content=f71&utm_source=LinkedIn&note=SECRET');
  await page.locator('a[href="#przyklad"]:visible').first().click();
  await page.locator('#book-test').click();
  await page.locator('#book-fix').click();
  await page.locator('a[href="przeglad-rezerwacji.pdf"]').first().click();
  await page.locator('a[href="#kontakt"]:visible').first().click();
  const copy = page.locator('#copy-address');
  const mail = page.locator('#kontakt a[href^="mailto:"]').first();
  await copy.click();
  await mail.click();
  const events = ['visit-offer', 'jump-example', 'booking-test', 'booking-fix', 'open-report',
    'jump-contact-offer', 'contact-intent', 'contact-email'];
  await expectCampaign(hits, 'F71', events);

  await page.evaluate(() => { window.canCopy = true; });
  await copy.click();
  expect(await page.evaluate(() => window.copiedAddress)).toBe(new URL(await mail.getAttribute('href')).pathname);
  await mail.click();
  events.push('contact-copy', 'contact-repeat', 'contact-email');
  await expectCampaign(hits, 'F71', events);

  await page.locator('#statystyki summary').click();
  await page.locator('#services-optout').click();
  await page.reload();
  await expect(page.locator('#services-optout')).toContainText('Włącz');
  await mail.click();
  await page.locator('#book-test').click();
  await page.locator('#book-fix').click();
  expect(hits).toHaveLength(events.length);
});

test('a direct workshop visit keeps the campaign on return to the review', async ({ page, request }) => {
  const hits = await mirror(page, request);
  await page.goto('https://pachulski.dev/automatyzacja/case-study/warsztat/?utm_content=f07&utm_source=LinkedIn&note=SECRET');
  await page.locator('#workshop-form button[type=submit]').click();
  await page.locator('video').evaluate(video => {
    for (const name of ['playing', 'playing', 'ended']) video.dispatchEvent(new Event(name));
  });
  await page.locator('#kontakt a').click();
  await expect(page).toHaveURL(/\/automatyzacja\/\?utm_content=F07&utm_source=linkedin#kontakt$/);
  // The new URL can appear before the deferred event listener is registered.
  // Wait for this page's visit pixel before testing its two contact clicks.
  await expect.poll(() => hits.some(hit => hit.params.get('p') === 'b2b/visit-offer/F07')).toBe(true);
  const mail = page.locator('#kontakt a[href^="mailto:"]').first();
  await mail.click();
  await mail.click();
  await expectCampaign(hits, 'F07', ['visit-workshop', 'workshop-preview', 'workshop-video-start',
    'workshop-video-end', 'workshop-contact', 'visit-offer', 'contact-intent', 'contact-email',
    'contact-repeat', 'contact-email']);
});

test('course traffic is grouped by source, with no arbitrary attributes or raw referral links',async({page,request})=>{
  const hits=await mirror(page,request);
  await page.goto('https://pachulski.dev/course/?utm_source=SECRET&name=SECRET',{referer:'https://www.linkedin.com/in/SECRET'});
  await expect.poll(()=>hits.length).toBe(1);
  expect(hits[0].params.get('p')).toBe('/course/');
  expect(hits[0].params.get('r')).toBe('linkedin');
  expect(hits[0].params.toString()).not.toContain('SECRET');
  expect(hits[0].ref).toBeUndefined();
  for(const path of ['/course/','/automatyzacja/','/automatyzacja/nl/','/automatyzacja/case-study/']){
    await page.goto('https://pachulski.dev'+path+'?dnt=1');
    await page.goto('https://pachulski.dev'+path+'?analytics=off');
  }
  expect(hits).toHaveLength(1);
});

test('static pages count their canonical path once and honour a persistent opt-out', async ({ page, request }) => {
  const hits = await mirror(page, request);
  const domain = 'https://pachulski.dev';
  const pagePaths = [
    '/', '/course/how-its-made.html', '/design-system/', '/learning/',
    ...require('node:fs').readdirSync(require('node:path').join(__dirname, '../learning'))
      .filter(f => f.endsWith('.html') && f !== 'index.html').map(f => '/learning/' + f),
    '/measured/', '/measured/findings/', '/measured/001-caveman/', '/measured/004-ai-written-tests/',
    '/measured/004-ai-written-tests/trace-spec.html', '/measured/004-ai-written-tests/trace-mutation.html',
    '/measured/005-compose-accessibility/', '/measured/006-mcp-preview/', '/measured/007-rollback/',
  ];
  for (const path of pagePaths) {
    await page.goto(domain + path + '?note=SECRET');
    const href = await page.locator('link[rel=canonical]').getAttribute('href');
    const canonical = new URL(href);
    expect(canonical.origin, path).toBe(domain);
    expect(hits.map(hit => hit.params.get('p')), path).toEqual([canonical.pathname]);
    expect(hits[0].params.toString(), path).not.toContain('SECRET');
    expect(hits[0].ref, path).toBeUndefined();
    hits.length = 0;
  }
  for (const suffix of ['?analytics=off', '?dnt=1']) {
    await page.goto(domain + '/' + suffix);
    expect(hits, suffix).toEqual([]);
  }
  await page.evaluate(() => localStorage.setItem('pachulski:analytics', 'off'));
  for (const path of pagePaths) {
    await page.goto(domain + path);
    await expect(page.locator('script[src="/count-views.js"][defer]')).toHaveCount(1);
    await expect(page.locator('img.gc')).toHaveCount(0);
    expect(hits, path).toEqual([]);
  }
  await page.evaluate(() => localStorage.removeItem('pachulski:analytics'));
  await page.goto(domain + '/');
  expect(hits.map(hit => hit.params.get('p'))).toEqual(['/']);
});
