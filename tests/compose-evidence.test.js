'use strict';
const {test,expect}=require('@playwright/test');
const fs=require('node:fs');
const path=require('node:path');
const url='/measured/005-compose-accessibility/';
test('blind evidence, controls, recorded fix and full pipeline', async ({page})=>{
 await page.goto(url);
 const read=f=>fs.readFileSync(path.join(__dirname,'..',url,'data',f));
 expect(read('before/R7.png').equals(read('before/K2.png'))).toBe(true);
 expect(read('after/K2.png').equals(read('before/K2.png'))).toBe(true);
 for (const id of ['R7','K2','N4']) {
   for(const phase of ['before','after']){
     expect(JSON.parse(read(phase+'/'+id+'.json')).methodFQN).toBe('dev.pachulski.lab.PanelKt.'+id);
   }
 }
 await page.locator('#quiz button').last().focus();
 await page.keyboard.press('Enter');
 await expect(page.locator('#feedback')).toContainText('identical');
 await page.getByRole('button',{name:'Component tree',exact:true}).click();
 await expect(page.locator('#view-1 .sample h3')).toHaveText(['Named icon','No name found','Named parent']);
 await page.locator('#view-1 summary').first().click();
 await expect(page.locator('#view-1 pre').first()).toContainText('"contentDescription": "Search"');
 await page.locator('[aria-controls=view-2]').click();
 await expect(page.locator('#view-2')).toContainText('Sample.N4 -> null');
 for(let i=1;i<=7;i++){await page.locator('#next').click();await expect(page.locator('#stage-'+(i%7))).toBeVisible()}
 await page.locator('[data-selector=Evidence] [value=both]').click();
 await expect(page.locator('[data-pair=before-1-both]')).toContainText('Missing accessible label');
 await expect(page.locator('#pair-status')).toContainText('PNG + tree');
 await page.getByRole('button',{name:'Apply fix',exact:true}).click();
 await expect(page.locator('#repair-1')).toContainText('3 of 3 tests passed');
 await page.locator('[aria-controls=repair-0]').click();
 await expect(page.locator('#repair-0')).toContainText('1 of 3 tests failed');
 expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
});
test('all evidence is available without scripts',async({page})=>{
 await page.route('**/*.js',route=>route.abort());
 await page.goto(url);
 await expect(page.locator('#quiz')).toBeHidden();
 await expect(page.locator('#replica .answer:visible')).toHaveCount(24);
 await expect(page.locator('#compare-controls')).toBeHidden();
 for(const id of ['view-1','view-2','stage-6','review-pairs','repair-1'])await expect(page.locator('#'+id)).toBeVisible();
});
for (const [slug,expected] of [
 ['006-mcp-preview',['3 false alarms', '2,954 B', '27,716 B']],
 ['007-rollback',['HTTP 404','Startup failed','Passed']],
]){
 test(slug+' switches recorded outcomes by keyboard',async({page})=>{
  await page.goto('/measured/'+slug+'/');
  await expect(page.locator('#replay-0')).toBeVisible();
  for(let i=0;i<3;i++){
   const button=page.locator('[aria-controls=replay-'+i+']');
   await button.focus();
   await page.keyboard.press('Space');
   await expect(button).toHaveAttribute('aria-pressed','true');
   await expect(page.locator('[data-pane=replay]:visible')).toHaveCount(1);
   await expect(page.locator('#replay-'+i)).toContainText(expected[i]);
   await expect(page.locator('#replay-status')).toContainText(await button.innerText());
   if(i===2 && slug==='007-rollback')await expect(page.locator('#replay-2 tbody td')).toHaveText(['Passed','Passed','Passed']);
   expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBe(true);
  }
  await expect(page.locator('a[download]')).toHaveCount(1);
 });
}
test('all 24 reviews stay paired with their input, phase and sample order',async({page})=>{
 await page.goto(url);
 for(const phase of ['before','after']) for(const input of ['png','both']) for(let n=1;n<=3;n++){
   for(const value of [phase,input,n]){
     const button=page.locator('#compare-controls button[value="'+value+'"]');
     await button.focus();
     await page.keyboard.press('Space');
     await expect(button).toBeFocused();
     await expect(button).toHaveAttribute('aria-pressed','true');
   }
   const key=[phase,n,input].join('-');
   const visible=page.locator('[data-pair]:visible');
   await expect(visible).toHaveCount(1);
   await expect(visible).toHaveAttribute('data-pair',key);
   await expect(visible.locator('h4')).toHaveText(['GPT-6.3 Astra','GPT-6.2 Sol']);
   for (const [i,folder] of ['answers','answers-sol'].entries()){
     const record=JSON.parse(fs.readFileSync(path.join(__dirname,'..',url,'data',folder,key+'.json')));
     expect(record.id).toBe(key);
     await expect(visible.locator('.eyebrow')).toContainText(record.order.map((v,j)=>'ABC'[j]+' = '+v).join(' · '));
     const words=t=>t.toLowerCase().replace(/^\| sample .*?\n/i,'').replace(/[^a-z0-9]/g,'');
     expect(words(await visible.locator('.answer-body').nth(i).innerText())).toBe(words(record.answer));
   }
 }
});
