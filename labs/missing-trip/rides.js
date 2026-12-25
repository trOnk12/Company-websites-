(() => {
  'use strict';
  const byId = id => document.getElementById(id);
  const scene = byId('case');
  const runs = JSON.parse(scene.dataset.runs);
  const open = document.querySelector('.report-actions button');
  const controls = Array.from(document.querySelectorAll('.presets button'));
  const rows = document.querySelectorAll('.attempts tbody tr');
  const feedback = byId('outcome');
  const params = new URLSearchParams(location.search);
  const tag = params.get('utm_campaign');
  const sources = new Map([['rides-lab1','lab'],['rides-share1','share'],['rides-fb1','facebook']]);
  const source = sources.get(tag);
  const off = location.hostname !== 'pachulski.dev' || params.get('analytics') === 'off' ||
    navigator.globalPrivacyControl || navigator.webdriver || /^(1|yes)$/i.test(navigator.doNotTrack || window.doNotTrack || '');
  function siteOff() {
    try { return localStorage.getItem('pachulski:analytics') === 'off'; }
    catch { return true; }
  }
  const sent = new Set();
  function count(event) {
    if (off || siteOff() || sent.has(event)) return;
    sent.add(event);
    const q = new URLSearchParams({p:event?'rides/'+event+'/'+(source?tag:'untagged'):'/labs/missing-trip/',rnd:String(Math.random()).slice(2)});
    if (event) q.set('e','true');
    if (source) {
      q.set('q','?'+new URLSearchParams({utm_campaign:tag,utm_source:source}));
      q.set('r',source);
    }
    const pixel = new Image();
    pixel.referrerPolicy='no-referrer';
    pixel.src='https://tronk12.goatcounter.com/count?'+q;
  }
  if (off || siteOff()) byId('quiet').replaceWith('Analytics are off for this page');
  if (params.get('analytics') === 'off') {
    byId('other').href='../trip-receipts/?analytics=off#practice';
    byId('origin').href='../../learning/one-tap-two-trips.html?analytics=off#the-gap';
    byId('offer').href='../../automatyzacja/?analytics=off#zakres';
  }
  const explain = {
    ABB:'The retry took B. The evening drive also used B and never got a row.',
    AAA:'The retry shared A correctly. The evening drive needed a key of its own.',
    ABC:'The retry used a fresh key, so the morning drive appears twice.',
    AAB:'Both drives are here. The morning retry kept A, leaving B for the drive home.'
  };
  function render(run) {
    controls.forEach(button => button.setAttribute('aria-pressed',String(button.textContent===run.keys)));
    rows.forEach((tr,i)=>{
      tr.cells[1].textContent=run.keys[i];
      tr.cells[2].textContent=run.accepted[i]?'Saved':'Skipped';
    });
    const times=run.rows.map(r=>r.time).join(' + ');
    const total=times+' · '+run.km+' km';
    byId('totals').textContent=total;
    feedback.dataset.variant=run.exact?'success':'error';
    feedback.textContent=explain[run.keys];
    byId('guard').textContent=run.guarded.includes('conflict')
      ? 'Compare the times for the same key. At 18:00 the server finds 08:00 and flags a conflict. The conflict warning alone cannot restore the trip.'
      : run.exact ? 'The replay matches the original time and distance. Both the total and the saved trips pass.'
      : 'A check for reused keys stays silent here. All three keys are different.';
  }
  open.addEventListener('click',()=>{
    count('inspect');
    if (scene.hidden) { render(runs[0]); scene.hidden=false; }
    byId('case-title').focus({preventScroll:true});
    scene.scrollIntoView({block:'start'});
  });
  controls.forEach(button=>{
    button.setAttribute('aria-label',button.textContent.split('').join(' '));
    button.addEventListener('click',()=>{
      count('replay');
      render(runs.find(r=>r.keys===button.textContent));
      const panel=document.querySelector('.console');
      if (feedback.getBoundingClientRect().bottom>innerHeight-8) {
        const target = panel.offsetHeight+24<=innerHeight ? panel : feedback;
        target.scrollIntoView({block:'nearest'});
      }
    });
  });
  const share=byId('share');
  share.querySelector('button').addEventListener('click',async()=>{
    const link='https://pachulski.dev/labs/missing-trip/?utm_source=share&utm_campaign=rides-share1';
    const msg=byId('copied');
    try {
      await navigator.clipboard.writeText(link);
      count('copy');
      msg.dataset.variant='success';
      msg.textContent='Puzzle link copied. It opens at the start.';
    } catch {
      msg.textContent='Select and copy the link below.\n';
      const text=document.createElement('span');
      text.textContent=link;
      msg.append(text);
      const range=document.createRange();
      range.selectNodeContents(text);
      const selection=window.getSelection();
      if (selection) { selection.removeAllRanges(); selection.addRange(range); }
    }
  });
  share.querySelector('a').addEventListener('click',e=>{
    e.preventDefault();
    scene.hidden=true;
    byId('copied').textContent='';
    byId('puzzle-title').focus({preventScroll:true});
    byId('main').scrollIntoView({block:'start'});
  });
  for (const [selector,event] of [['#offer','offer'],['.email a','email'],['#origin','article'],['#other','receipts'],['.further a','lesson'],['a[download]','python']])
    document.querySelector(selector)?.addEventListener('click',()=>count(event));
  open.parentElement.hidden=false;
  count('');
})();
