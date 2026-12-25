(() => {
  'use strict';
  const get = id => document.getElementById(id);
  const trips = JSON.parse(get('play').dataset.cases);
  const choices = [...document.querySelectorAll('.options button')];
  const next = get('advance').querySelector('button');
  const restart = get('again').querySelector('button');
  const save = get('change').querySelector('button');
  const track = [...document.querySelectorAll('.track i')];
  const params = new URLSearchParams(location.search);
  const campaigns = new Map([['trips-fb1','facebook'],['trips-li1','linkedin'],['trips-r1','reddit'],['trips-hn1','hackernews'],['trips-n1','newsletter']]);
  const tag = params.get('utm_campaign');
  const campaign = campaigns.has(tag) ? tag : null;
  const noStats = location.hostname !== 'pachulski.dev' || params.get('analytics') === 'off' ||
    navigator.globalPrivacyControl || navigator.webdriver || /^(1|yes)$/i.test(navigator.doNotTrack || window.doNotTrack || '');
  const sent = new Set();
  function count(action) {
    if (noStats || sent.has(action)) return;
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
  if (noStats) get('quiet').replaceWith('Analytics are off for this visit');
  count('');
  document.querySelectorAll('.sources a:not(#quiet)').forEach(link => link.addEventListener('click', () =>
    count(link.hostname === 'github.com' ? 'source' : 'article')));
  document.querySelector('a[download]').addEventListener('click', () => count('python'));
  const follow = get('follow').querySelectorAll('a');
  if (params.get('analytics') === 'off') follow[0].href = '../missing-trip/?analytics=off';
  follow[0].addEventListener('click',()=>count('next'));
  follow[2].addEventListener('click',()=>count('retry-article'));
  let n = 0, right = 0, locked = false;
  const missed = [];
  const word = v => v === null ? 'Unknown' : String(v);
  function paint(move) {
    const d = trips[n];
    get('round').textContent = 'Trip ' + (n+1) + ' of ' + trips.length;
    get('asked').textContent = d.id;
    get('returned').textContent = d.error ? 'No reply' : d.reply.op;
    get('copies').textContent = d.error ? 'Failed' : d.reply.count ?? 'Missing';
    get('question').textContent = 'What count can you report for ' + d.id + '?';
    get('question').setAttribute('aria-label',get('round').textContent + '. Requested ' + d.id + '. Reply ID ' + get('returned').textContent + '. Saved copies ' + get('copies').textContent + '. ' + get('question').textContent);
    get('score').textContent = n ? right + ' of ' + n + ' correct' : '';
    track.forEach((v,i)=>{v.className = i<n ? 'done' : i===n ? 'now' : ''});
    get('answer').textContent = '';
    get('answer').dataset.variant='idle';
    get('step').hidden = get('finish').hidden = true;
    get('decision').hidden = false;
    choices.forEach(b=>{b.removeAttribute('aria-disabled'); b.tabIndex=0; b.className='button'});
    locked=false;
    if(move) get('question').focus({preventScroll:true});
  }
  const reasons = {
    cedar:'The reply counts ash. The first client silently replaced ash with cedar. Only a separate database query showed two copies of cedar.',
    beech:'The count is missing. The first client filled in zero. The database actually held one copy.',
    elm:'The tool explicitly returned zero for elm. Rejecting every zero would throw away this valid answer.',
    yew:'The lookup failed. SQLite happened to hold zero rows, but the client could not know that.',
    ash:'The receipt names ash and explicitly says one. This same receipt was useless for cedar.',
    oak:'The matching receipt reports two. A duplicate is a valid result, even if it is bad news for the driver.'
  };
  choices.forEach(b=>b.addEventListener('click',()=>{
    if(locked) return;
    locked=true;
    count('start');
    const d=trips[n], expected=word(d.after);
    const ok = b.textContent===expected;
    if(ok) right++;
    else missed.push(d.id);
    choices.forEach(x=>{
      x.setAttribute('aria-disabled','true');
      x.tabIndex=-1;
      if(x===b) x.classList.add('picked');
      if(x.textContent===expected) x.classList.add('key');
    });
    track[n].className='done';
    const msg = get('answer');
    msg.dataset.variant=ok ? 'success':'error';
    const finding = d.after===null ? 'We can’t tell from this reply.' : 'The count is '+expected+'.';
    msg.textContent=(ok?'Correct. ':'You chose '+b.textContent+'. ')+finding+' '+reasons[d.id];
    get('before').textContent=word(d.before);
    get('after').textContent=expected;
    get('truth').textContent=d.rows;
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
        ? 'Check '+missed.join(', ')+'. '+reasons[missed[0]]
        : 'You caught both traps. Now try a report where the total is right, but a whole trip is missing.';
      if (missed.length>1) {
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
    get('version').textContent=phase?'cedar · v2':'cedar · v1';
    document.querySelector('.versions span:first-child b').textContent = phase===2?'cedar · v2':'cedar · v1';
    get('stale').dataset.variant=['idle','error','success'][phase];
    get('stale').textContent=['','Both IDs match. The cached receipt says one, but the database now holds two. A version check catches the old receipt.','A fresh read returns two copies at version 2. That count is valid for this snapshot.'][phase];
    save.textContent=['Save a second copy','Read a fresh receipt','Reset example'][phase];
  });
  paint(false);
  get('play').hidden=get('snapshot').hidden=false;
})();
