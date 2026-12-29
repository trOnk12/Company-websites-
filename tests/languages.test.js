'use strict';

const {test, expect} = require('./fixtures');
const homes = { en:'/', pl:'/pl/', nl:'/nl/' };
const offers = { pl:'/automatyzacja/', nl:'/automatyzacja/nl/' };

test('language links stay on the same kind of page, including direct entry without scripts', async ({ browser, baseURL }) => {
  const page = await browser.newPage({ javaScriptEnabled:false, locale:'en-GB' });
  await page.route(/goatcounter\.com/, route => route.abort());
  try {
    for (const routes of [homes, offers]) {
      for (const [lang, path] of Object.entries(routes)) {
        await page.goto(new URL(path,baseURL).href);
        const picker = page.locator('.language-links');
        await expect(page.locator('html')).toHaveAttribute('lang', lang);
        await expect(page.locator('link[rel="canonical"]')).toHaveAttribute('href', 'https://pachulski.dev'+path);
        await expect(picker.locator('[aria-current="page"]')).toHaveAttribute('lang',lang);
        for (const [other, url] of Object.entries(routes)) {
          await expect(page.locator('head link[hreflang="'+other+'"]')).toHaveAttribute('href','https://pachulski.dev'+url);
          if (other !== lang) {
            const link = picker.locator('a[hreflang="'+other+'"]');
            await expect(link).toHaveAttribute('lang',other);
            await expect(link).toHaveAttribute('href',url);
            await expect(link).toBeInViewport();
            expect((await link.boundingBox()).height).toBeGreaterThanOrEqual(44);
          }
        }
        if (routes === offers) {
          await expect(page.locator('#static-outcome')).toBeVisible();
          await expect(page.locator('.brand')).toHaveAttribute('href',homes[lang]);
          await expect(page.locator('#kontakt a[href^="mailto:"]')).toBeVisible();
        }
      }
    }
  } finally { await page.close(); }
});

test('both local portfolios lead to the matching review and keep the original English resources labelled',async ({page, request})=>{
  for (const [lang,route] of Object.entries(offers)) {
    await page.goto('/');
    await page.locator('.language-links [hreflang="'+lang+'"]').click();
    await expect(page).toHaveURL(new URL(homes[lang],page.url()).href);
    await expect(page.locator('.log-entry')).toHaveCount(6);
    await expect(page.locator('.primary-links [hreflang="en"]')).toHaveCount(2);
    await expect(page.locator('#app-review a')).toHaveCount(1);
    const action = page.locator('.hero-text a[href*="automatyzacja/"]');
    await action.click();
    await expect(page).toHaveURL(new URL(route,page.url()).href);
    const file = await page.locator('a[href$=".pdf"]').getAttribute('href');
    expect(file).toBe(lang==='nl'?'reservering.pdf':'przeglad-rezerwacji.pdf');
    const pdf = await request.get(route+file);
    expect((await pdf.body()).subarray(0,5).toString()).toBe('%PDF-');
    if(lang==='nl') {
      await expect(page.locator('.review-hero')).toContainText('Nederlands');
      await expect(page.locator('.fee')).toContainText('249 PLN');
    }
    await page.locator('.brand').click();
    await expect(page).toHaveURL(new URL(homes[lang],page.url()).href);
  }
});

test('translated navigation and content fit from a 320px phone to a wide desktop', async ({page})=>{
  for (const path of [...Object.values(homes),...Object.values(offers)]) {
    await page.goto(path);
    await page.evaluate(()=>document.fonts.ready);
    for(const width of [320,360,390,540,768,832,1024,1100,1440]){
      await page.setViewportSize({width,height:820});
      const errors = await page.evaluate(()=>{
        const header = [...document.querySelectorAll('.site-header a, .site-header button, .language-links span')].filter(el=>el.offsetWidth);
        const boxes = header.map(el=>el.getBoundingClientRect());
        const overlap = boxes.some((a,i)=>boxes.slice(i+1).some(b=>Math.min(a.right,b.right)-Math.max(a.left,b.left) > 1 && Math.min(a.bottom,b.bottom)-Math.max(a.top,b.top) > 1));
        return {overflow: Math.max(document.documentElement.scrollWidth-innerWidth,0),overlap};
      });
      expect(errors,path+' at '+width).toEqual({overflow:0,overlap:false});
    }
  }
});
