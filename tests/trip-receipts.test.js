'use strict';

const {test, expect} = require('./fixtures');
const article = '/learning/ai-agent-mcp-queue.html';
const lab = '/labs/trip-receipts/';

test('direct links explain the conflict before asking for input', async ({page})=>{
  for (const route of [article, lab]) {
    const shop = route === article;
    await page.goto(route);
    const report = page.locator('.mileage');
    await expect(report.locator('.paper strong')).toHaveText(shop ? ['Shipped','Packing'] : ['7 km','7 km','14 km']);
    await expect(report.locator('.says')).toContainText(shop ? 'your shoes have shipped' : 'one entry for Monday');
    await expect(page.locator('.trace-story .walk li')).toHaveCount(3);
    await expect(page.locator('.trace-story .walk li').last()).toContainText(shop ? '42 · Shipped' : 'Monday · 1 entry');
    await expect(page.locator('.trace-story')).toBeVisible();
    await expect(page.locator('h1')).toHaveCount(1);
    expect(await page.evaluate(()=>document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  }
});

test('reversing the requests changes the false status, separate keys restore both records', async ({page})=>{
  for (const route of [article, lab]) {
    const shop = route === article;
    await page.goto(route);
    await page.locator('.lookup-more > details > summary').click();
    const panel = page.locator('.cache-demo [data-run]:visible');
    const buttons = page.locator('.cache-demo .switches button');
    for (const [action,mode,order,trip] of [
      [null,'forward_shared','Shoes · Shipped','Monday · 1 entry'],
      [0,'reverse_shared','Jacket · Packing','Tuesday · 2 entries'],
      [1,'reverse_separate','Jacket · Shipped','Tuesday · 1 entry'],
      [0,'forward_separate','Shoes · Packing','Monday · 2 entries'],
      [1,'forward_shared','Shoes · Shipped','Monday · 1 entry']
    ]) {
      if (action !== null) await buttons.nth(action).click();
      const fixed = mode.endsWith('_separate');
      await expect(panel).toHaveAttribute('data-run',mode);
      await expect(panel.locator('.handoff strong')).toHaveText(shop ? order : trip);
      await expect(panel.locator('.handoff b')).toHaveText(fixed ? 'Correct':'Wrong');
      await expect(panel.locator('.key-label')).toContainText(fixed ? '2 database reads':'1 database read');
      await expect(panel.locator('.read-row > div:last-child span')).toHaveText(['Database', fixed ? 'Database':'Saved answer']);
      expect(await page.evaluate(()=>document.documentElement.scrollWidth <= innerWidth)).toBe(true);
    }
  }
});

test('accept the Tuesday result for Tuesday, reject it for Monday and distinguish missing from zero', async ({page})=>{
  await page.goto(article);
  await page.locator('a[href$="#practice"]').click();
  await expect(page).toHaveURL(/trip-receipts\/#practice$/);
  for (const [day,result,expected] of [
    ['Tuesday','1 entry',true],['Wednesday','0 entries',true],
    ['Monday','1 entry',false],['Thursday','Count missing',false],
    ['Friday','2 entries',true],['Saturday','No answer',false]
  ]) {
    await expect(page.locator('#asked')).toHaveText(day);
    await expect(page.locator('#copies')).toHaveText(result);
    if(day==='Monday' || day==='Tuesday') await expect(page.locator('#returned')).toHaveText('Tuesday');
    await page.getByRole('button',{name:expected?'Use the count':'Check again',exact:true}).click();
    await expect(page.locator('#answer')).toHaveAttribute('data-variant','success');
    const sent = day==='Saturday' ? 'Lookup failed' : day+' · '+(day==='Thursday' ? '0 entries' : result);
    await expect(page.locator('#received')).toHaveText(sent);
    const actual = {Monday:'2 entries', Thursday:'1 entry', Saturday:'0 entries'}[day] ?? result;
    await expect(page.locator('#actual')).toHaveText(day+' · '+actual);
    if(day==='Saturday') {
      await expect(page.locator('#answer')).toContainText('failed');
      await expect(page.locator('#actual')).toContainText('0 entries');
    }
    await page.locator('#advance button').click();
  }
  await expect(page.locator('#result')).toHaveText('6 of 6 correct');
  await page.locator('#again button').click();
  await expect(page.locator('#round')).toHaveText('Trip 1 of 6');
  await page.getByRole('button',{name:'Check again',exact:true}).press('Enter');
  await expect(page.locator('#answer')).toHaveAttribute('data-variant','error');
  await page.locator('.article-link a').click();
  await expect(page).toHaveURL(/ai-agent-mcp-queue$/);
});

test('a phone reader can match the six raw replies to what each client passed on', async ({page})=>{
  const {typed,groundTruth}=require('../_learning/experiments/queue-mcp/observed.json');
  const ids=['ash','elm','cedar','beech','oak','yew'];
  const names={ash:'Tuesday',elm:'Wednesday',cedar:'Monday',beech:'Thursday',oak:'Friday',yew:'Saturday'};
  const show = data => data ? names[data.op]+' · '+data.count+(data.count===1?' entry':' entries') : 'Count unknown';
  await page.setViewportSize({width:360,height:720});
  await page.goto(lab+'?utm_source=facebook&utm_campaign=trips-fb1&analytics=off');
  await page.evaluate(()=>document.fonts.ready);
  const shortcut=page.locator('.trip-shortcut a');
  await expect(shortcut).toBeInViewport({ratio:1});
  await shortcut.click();
  await expect(page.locator('#practice')).toContainText('trip ID');
  for(const id of ids){
    const c=typed.calls.find(x=>x.name==='receipt_count' && x.args.op===id);
    await expect(page.locator('#asked-id')).toHaveText(id);
    await expect(page.locator('#returned-id')).toHaveText(c.structuredContent?.op || '');
    await expect(page.locator('#step')).toBeHidden();
    await page.locator('.options button').first().press('Enter');
    await expect(page.locator('#received')).toHaveText(c.unchecked.isError?'Lookup failed':show(c.unchecked.data));
    await expect(page.locator('#checked')).toHaveText(show(c.verified.data));
    await expect(page.locator('#actual')).toHaveText(show({op:id, count:groundTruth[id]}));
    await expect(page.locator('#answer')).toHaveAttribute('data-variant',c.verified.isError?'error':'success');
    if(id==='cedar') {
      await expect(page.locator('#answer')).toContainText(/ash.*cedar/);
      await expect(page.locator('#answer')).toContainText('1');
      await page.keyboard.press('Tab');
      const next = page.locator('#advance button');
      await expect(next).toBeFocused();
      await expect(next).toHaveAccessibleDescription(/Old app sent.*Monday · 1 entry.*After checks.*Count unknown.*In the log.*Monday · 2 entries/);
    }
    await page.locator('#advance button').press('Enter');
  }
  await expect(page.locator('#result')).toHaveText('3 of 6 correct');
  await page.locator('#follow a[href*="still-green"]').click();
  await expect(page).toHaveURL(/still-green\/\?analytics=off#trip$/);
  await expect(page.locator('#sg-receipt')).toBeVisible();
  await expect(page.locator('#sg-proof')).toBeHidden();
});

test('a later write changes only the log until the answer is refreshed', async ({page})=>{
  await page.goto(lab+'#twist-title');
  const pair=page.locator('.versions b');
  const one='Monday · 1 entry', two='Monday · 2 entries';
  await expect(pair).toHaveText([one,one]);
  for(const state of [[one,two],[two,two],[one,one]]){
    await page.locator('#change button').click();
    await expect(pair).toHaveText(state);
  }
});

test('the preview stays uncounted between the walkthrough and practice', async ({page})=>{
  await page.goto(article+'?analytics=off');
  await page.locator('a[href$="#practice"]').click();
  await expect(page).toHaveURL(/trip-receipts\/\?analytics=off#practice$/);
  await page.locator('.article-link a').click();
  await expect(page).toHaveURL(/ai-agent-mcp-queue\?analytics=off$/);
  for(const block of await page.locator('.code-snippet pre.code').all()){
    expect(await block.evaluate(el=>el.scrollWidth <= el.clientWidth+1)).toBe(true);
  }
});

const recordings = require('../_learning/experiments/order-cache/observed.json');
const labels = { '41': 'Jacket', '42': 'Shoes', ash: 'Tuesday', cedar: 'Monday' };

for (const [kind, route] of [['orders', article], ['trips', lab]]) {
  test(kind + ' trace matches the recorded SQL, including genuine repeats and withheld answers', async ({page}) => {
    await page.setViewportSize({width:320, height:680});
    await page.goto(route);
    await page.evaluate(() => document.fonts.ready);
    await page.locator('.lookup-more > details > summary').click();
    const demo = page.locator('.cache-demo');
    const buttons = demo.locator('.switches button');
    const panel = demo.locator('[data-run]:visible');
    await expect(buttons).toHaveCount(4);
    // Flip one condition at a time. A repeated request can safely reuse even a separate key.
    const [reverse, separate, repeat, guard] = await buttons.all();
    for (const [action, mode, guarded] of [
      [null,     'forward_shared',          false],
      [guard,    'forward_shared',          true],
      [repeat,   'repeat_forward_shared',   true],
      [separate, 'repeat_forward_separate', true],
      [reverse,  'repeat_reverse_separate', true],
      [separate, 'repeat_reverse_shared',   true],
      [repeat,   'reverse_shared',          true],
      [separate, 'reverse_separate',        true],
      [reverse,  'forward_separate',        true],
      [separate, 'forward_shared',          true],
      [guard,    'forward_shared',          false],
    ]) {
      if (action) await action.click();
      const events = recordings[kind][mode];
      const second = events[1];
      const answer = guarded ? second.checked : second.sent;
      const reads = events.reduce((n, e) => n + e.reads, 0);
      await expect(panel).toHaveAttribute('data-run', mode);
      await expect(demo.locator('.handoff:visible')).toHaveCount(1);
      const handoff = panel.locator('.handoff:visible');
      if (answer === null) {
        await expect(handoff.locator('strong')).toHaveText('Withheld');
      } else {
        const value = kind === 'orders' ? answer.value : answer.value + (answer.value === 1 ? ' entry' : ' entries');
        await expect(handoff.locator('strong')).toHaveText(labels[answer.id] + ' · ' + value);
        await expect(handoff.locator('b')).toHaveText(second.checked === null ? 'Wrong' : 'Correct');
      }
      await expect(panel.locator('.key-label')).toContainText(reads === 1 ? '1 database read' : '2 database reads');
      const sources = events.map(e => e.keys_before.some(key => JSON.stringify(key) === JSON.stringify(e.key))
        ? 'Saved answer' : 'Database');
      await expect(panel.locator('.read-row > div:last-child span')).toHaveText(sources);
      const details = panel.locator('details');
      if (!await details.evaluate(el => el.open)) await details.locator('summary').click();
      const rows = details.locator('.sql-row:visible');
      await expect(rows).toHaveCount(2);
      await expect(rows).toContainText(events.map(e => e.sql[0] || 'No SQL'));
      expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
    }
  });
}

test('one choice changes the second answer before any SQL controls appear', async ({page}) => {
  await page.setViewportSize({width:320, height:568});
  for (const [route, unit, first, wrong, fixed] of [
    [article, 'order', 'Jacket · Shipped', 'Shoes · Shipped', 'Shoes · Packing'],
    [lab, 'trip', 'Tuesday · 1 entry', 'Monday · 1 entry', 'Monday · 2 entries']
  ]) {
    await page.goto(route + '#try');
    await page.evaluate(() => document.fonts.ready);
    const proof = page.locator('.lookup-proof');
    const toggle = proof.getByRole('button');
    const result = proof.locator('[data-saving]:visible strong');
    await expect(page.locator('.cache-demo')).toBeHidden();
    await expect(result).toContainText([first, wrong + ' Wrong']);
    await expect(toggle).toHaveText('Save one answer per ' + unit);
    await expect(toggle).toBeInViewport({ratio: 1});
    await toggle.press('Enter');
    await expect(result).toContainText([first, fixed + ' Correct']);
    await expect(toggle).toHaveText('Save one answer per account');
    await toggle.press('Space');
    await expect(result).toContainText([first, wrong + ' Wrong']);
    await expect(toggle).toBeFocused();
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  }
});

test.describe('reading without a script', () => {
  test.use({javaScriptEnabled:false});
  test('both versions remain readable without controls', async ({page}) => {
    for (const route of [article, lab]) {
      await page.goto(route);
      const proof = page.locator('.lookup-proof');
      await expect(proof.locator('[data-saving]:visible')).toHaveCount(2);
      await expect(proof.locator('strong span')).toHaveText(['Wrong', 'Correct']);
      await expect(proof.locator('button')).toBeHidden();
      await expect(page.locator('.trace-story .walk li')).toHaveCount(3);
    }
  });
});
