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

test('service milestones, repeated attempts and the campaign survive the workshop round trip',async({page,request})=>{
  const hits=await mirror(page,request);
  const paths=()=>hits.map(h=>h.params.get('p'));
  await page.goto('https://pachulski.dev/automatyzacja/?utm_content=f07&utm_source=LinkedIn&note=SECRET');
  await page.locator('.service-intro a[href*="warsztat"]').click();
  await expect(page).toHaveURL(/warsztat\/\?utm_content=F07&utm_source=linkedin$/);
  await page.locator('#workshop-form button[type=submit]').click();
  await page.locator('video').evaluate(video=>{
    for(const name of ['playing','playing','ended'])video.dispatchEvent(new Event(name));
  });
  await page.locator('#kontakt a').click();
  const mail=page.locator('#kontakt a[href^="mailto:"]').first();
  await mail.click();
  await mail.click();
  const events=['visit-offer','open-workshop','visit-workshop','workshop-preview',
    'workshop-video-start','workshop-video-end','workshop-contact','visit-offer',
    'contact-intent','contact-email','contact-repeat','contact-email'].map(e=>'b2b/'+e+'/F07');
  await expect.poll(()=>paths().sort()).toEqual(events.sort());
  for(const {params,ref} of hits){
    expect(ref).toBeUndefined();
    expect(params.get('r')).toBe('linkedin');
    expect(new URLSearchParams(params.get('q')).get('utm_campaign')).toBe('b2b-F07');
    expect(Number(params.get('s'))).toBeGreaterThan(0);
    expect(decodeURIComponent(params.toString())).not.toMatch(/SECRET|gmail|@|mailto|subject/);
  }
  await page.click('footer summary');
  await page.click('#services-optout');
  await page.reload();
  await expect(page.locator('#services-optout')).toContainText('Włącz');
  await mail.click();
  expect(paths()).toHaveLength(events.length);
});

test('course traffic is grouped by source, with no arbitrary attributes or raw referral links',async({page,request})=>{
  const hits=await mirror(page,request);
  await page.goto('https://pachulski.dev/course/?utm_source=SECRET&name=SECRET',{referer:'https://www.linkedin.com/in/SECRET'});
  await expect.poll(()=>hits.length).toBe(1);
  expect(hits[0].params.get('p')).toBe('/course/');
  expect(hits[0].params.get('r')).toBe('linkedin');
  expect(hits[0].params.toString()).not.toContain('SECRET');
  expect(hits[0].ref).toBeUndefined();
  for(const path of ['/course/','/automatyzacja/','/automatyzacja/case-study/']){
    await page.goto('https://pachulski.dev'+path+'?dnt=1');
    await page.goto('https://pachulski.dev'+path+'?analytics=off');
  }
  expect(hits).toHaveLength(1);
});
