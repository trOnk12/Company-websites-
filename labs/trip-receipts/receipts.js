(() => {
  'use strict';
  const get = id => document.getElementById(id);
  const trips = JSON.parse(get('play').dataset.cases);
  const choices = [...document.querySelectorAll('.options button')];
  const next = get('advance').querySelector('button');
  // Earlier copies of the page have only the original two result lines.
  const comparison = get('trip-comparison');
  if (comparison) next.setAttribute('aria-describedby', comparison.id);
  const restart = get('again').querySelector('button');
  const save = get('change').querySelector('button');
  const track = [...document.querySelectorAll('.track i')];
  const params = new URLSearchParams(location.search);
  const campaigns = new Map([['trips-fb1','facebook'],['trips-li1','linkedin'],['trips-r1','reddit'],['trips-hn1','hackernews'],['trips-n1','newsletter']]);
  const tag = params.get('utm_campaign');
  const campaign = campaigns.has(tag) ? tag : null;
  const noStats = location.hostname !== 'pachulski.dev' || params.get('analytics') === 'off' ||
    navigator.globalPrivacyControl || navigator.webdriver || /^(1|yes)$/i.test(navigator.doNotTrack || window.doNotTrack || '');
  function siteOff() {
    try { return localStorage.getItem('pachulski:analytics') === 'off'; }
    catch { return true; }
  }
  const sent = new Set();
  function count(action) {
    if (noStats || siteOff() || sent.has(action)) return;
    sent.add(action);
    const q = new URLSearchParams({p:action ? 'trips/' + action + '/' + (campaign || 'untagged') : '/labs/trip-receipts/', rnd:String(Math.random()).slice(2)});
    if (action) q.set('e','true');
    if (campaign) {
      q.set('q','?' + new URLSearchParams({utm_campaign:campaign,utm_source:campaigns.get(campaign)}));
      q.set('r',campaigns.get(campaign));
    }
    const pixel = new Image();
    pixel.referrerPolicy = 'no-referrer';
    pixel.src = 'https://tronk12.goatcounter.com/count?' + q;
  }
  if (noStats || siteOff()) get('quiet').replaceWith('Analytics are off for this visit');
  count('');
  document.querySelectorAll('.article-link a, .sources a:not(#quiet)').forEach(link => link.addEventListener('click', () =>
    count(link.hostname === 'github.com' ? 'source' : 'article')));
  document.querySelector('a[download]').addEventListener('click', () => count('python'));
  const nextLab = get('follow').querySelector('a[href^="../missing-trip/"]');
  const game = get('follow').querySelector('a[href^="../still-green/"]');
  if (params.get('analytics') === 'off') {
    document.querySelectorAll('.trace-story a[href^="../../learning"], .article-link a, .sources a[href^="../../learning"], #follow a[href^="../../learning"]').forEach(link=>{
      const target = new URL(link.href);
      target.searchParams.set('analytics','off');
      link.href=target.href;
    });
    nextLab.href = '../missing-trip/?analytics=off';
    if (game) game.search = '?analytics=off';
  }
  nextLab.addEventListener('click',()=>count('next'));
  get('follow').querySelector('a[href*="one-tap-two-trips"]').addEventListener('click',()=>count('retry-article'));
  let n = 0, right = 0, locked = false;
  const missed = [];
  const label = count => count === null ? 'Check again' : 'Use the count';
  function paint(move) {
    const d = trips[n];
    const lookup = d.error ? null : trips.find(t=>t.id===d.reply.op);
    get('round').textContent = 'Trip ' + (n+1) + ' of ' + trips.length;
    get('asked').textContent = d.name;
    if (comparison) {
      get('asked-id').textContent = d.id;
      get('returned-id').textContent = lookup ? lookup.id : '';
    }
    get('returned').textContent = d.error ? 'Failed' : lookup.name;
    get('copies').textContent = d.error ? 'No answer' : d.reply.count == null ? 'Count missing' :
      d.reply.count+(d.reply.count===1?' entry':' entries');
    const question = get('question');
    question.textContent = 'Is this enough to report a count for '+d.name+'?';
    question.setAttribute('aria-label',get('round').textContent+'. Asked about '+d.name+', ID '+d.id+'. Search result, '+(lookup ? lookup.name+', ID '+lookup.id : 'Failed')+', '+get('copies').textContent+'. '+question.textContent);
    get('score').textContent = n ? right + ' of ' + n + ' correct' : '';
    track.forEach((v,i)=>{v.className = i<n ? 'done' : i===n ? 'now' : ''});
    get('answer').textContent = '';
    get('answer').dataset.variant='idle';
    get('step').hidden = get('finish').hidden = true;
    get('decision').hidden = false;
    choices.forEach(b=>{b.removeAttribute('aria-disabled'); b.tabIndex=0; b.className='button'});
    locked=false;
    if(move) question.focus({preventScroll:true});
  }
  const reasons = {
    ash:'Both IDs say ash. The tool counted one entry for the trip you asked about.',
    elm:'The tool searched for elm and found no entries. It returned 0, so you know it finished counting.',
    cedar:'I made the tool count ash instead of cedar in this test. The old app kept the 1 but replaced ash with cedar from the question. The AI never saw the mismatch.',
    beech:'The test tool left out the count. The old app filled in 0, hiding a real trip. The checked app leaves the count unknown.',
    oak:'The tool found two entries for oak. The count is reliable here. Check why one drive appears twice before submitting expenses.',
    yew:'The search failed before it could count. Only a separate check of the log revealed that Saturday had zero entries.'
  };
  function preference() {
    try {
      const excluded=localStorage.getItem('pachulski:analytics')==='off';
      get('pref-status').textContent=excluded?'Visits excluded here. ':params.get('analytics')==='off'?'This visit is excluded. ':'';
      get('privacy').textContent=excluded?'Visit settings':'Exclude my visits';
    } catch { get('pref-status').textContent='Counting is off. '; }
  }
  preference();
  window.addEventListener('pageshow',preference);
  window.addEventListener('storage',preference);
  choices.forEach(b=>b.addEventListener('click',()=>{
    if(locked) return;
    locked=true;
    count('start');
    const d=trips[n], expected=label(d.after);
    const ok = b.textContent===expected;
    if(ok) right++;
    else missed.push(d);
    choices.forEach(x=>{
      x.setAttribute('aria-disabled','true');
      x.tabIndex=-1;
      if(x===b) x.classList.add('picked');
      if(x.textContent===expected) x.classList.add('key');
    });
    track[n].className='done';
    const msg = get('answer');
    msg.dataset.variant=ok ? 'success':'error';
    msg.textContent=(ok?'Correct. ':'The correct choice was “'+expected+'”. ')+reasons[d.id];
    const entries = v => v + (v === 1 ? ' entry' : ' entries');
    const report = count => d.name+' · '+entries(count);
    get('received').textContent = (comparison ? '' : 'Old app sent · ') +
      (d.before===null ? 'Lookup failed' : report(d.before));
    if (comparison) get('checked').textContent = d.after===null ? 'Count unknown' : report(d.after);
    get('actual').textContent = (comparison ? '' : 'In the log · ') + report(d.rows);
    get('score').textContent=right+' of '+(n+1)+' correct';
    next.textContent = n===trips.length-1 ? 'See results →':'Next trip →';
    get('step').hidden=false;
    if(n===trips.length-1) count('finish');
    const top=msg.getBoundingClientRect().top, bottom=next.getBoundingClientRect().bottom;
    if(bottom>innerHeight-8 || top<0) {
      if(bottom-top>innerHeight-32) msg.scrollIntoView({block:'start'});
      else next.scrollIntoView({block:'end'});
    }
  }));
  next.addEventListener('click',()=>{
    if(!locked) return;
    if(n===trips.length-1) {
      get('finish').hidden=false;
      get('result').textContent=right+' of '+trips.length+' correct';
      const recap=get('recap');
      recap.textContent=missed.length
        ? 'Review '+missed[0].name+'. '+reasons[missed[0].id]
        : 'You caught all three unreliable results. Now try a search that gives the right day and an old count.';
      if (missed.length>1) {
        recap.append(' Also check '+missed.slice(1).map(d=>d.name).join(', ')+'.');
        const review=document.createElement('a');
        review.href='#replay';
        review.textContent='Review all six replies';
        review.addEventListener('click',()=>{get('replay').querySelector('details').open=true;});
        recap.append(' ',review);
      }
      get('result').focus({preventScroll:true});
      get('finish').scrollIntoView({block:'start'});
    } else {
      n++;
      paint(true);
      get('play').scrollIntoView({block:'start'});
    }
  });
  restart.addEventListener('click',()=>{
    n=right=0;
    missed.length=0;
    get('replay').querySelector('details').open=false;
    paint(true);
    get('play').scrollIntoView({block:'start'});
  });
  let phase=0;
  save.addEventListener('click',()=>{
    phase=(phase+1)%3;
    count('extra');
    get('version').textContent=phase?'Monday · 2 entries':'Monday · 1 entry';
    document.querySelector('.versions span:first-child b').textContent = phase===2?'Monday · 2 entries':'Monday · 1 entry';
    get('stale').dataset.variant=['idle','error','success'][phase];
    get('stale').textContent=['','Both answers name Monday. The saved answer is now out of date. Read the log again before reporting a count.','The fresh answer now shows both entries.'][phase];
    save.textContent=['Add another entry','Refresh the answer','Reset example'][phase];
  });
  paint(false);
  get('play').hidden=get('snapshot').hidden=false;
})();
