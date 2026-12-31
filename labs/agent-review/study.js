'use strict';
(() => {
  const page = document.querySelector('.agent-guide');
  if (!page) return;
  const get = s => page.querySelector(s);
  const all = s => [...page.querySelectorAll(s)];
  const workshop = get('[data-workshop]');
  const exercises = all('[data-challenge]');
  const summary = get('[data-summary]');
  const files = get('section[aria-labelledby=from-request-to-release]');
  const notes = [...files.querySelectorAll('details')];
  const contents = get('[data-guide-nav]');
  const reading = all('[data-guide-nav] a');
  const pages = all(':scope > section');
  const pager = get('[data-reading-steps]');
  const mainLinks = all(':scope > .section-links a');
  const choices = all('[data-round-list] a');
  const footerLinks = get('[data-workshop-links]');
  const first = exercises[0].dataset.challenge;
  const interview = 'a-15-minute-practice-interview';
  const key = 'agent:photos:v1';
  const empty = () => ({current:first, attempts:{}});
  let state = empty();
  const storageText = get('[data-saving]');
  function unavailable() { storageText.textContent = 'Progress is available in this tab until you reload.'; }
  try {
    const data = JSON.parse(localStorage.getItem(key));
    if (data && exercises.some(el=>el.dataset.challenge===data.current) && data.attempts && typeof data.attempts==='object') {
      state.current = data.current;
      for (const {dataset:{challenge:id}} of exercises) {
        const a = data.attempts[id];
        if (a && [0,1,2].includes(a.first) && [0,1,2,null].includes(a.last)) state.attempts[id]=a;
      }
    }
  } catch { unavailable(); }
  function save() {
    try { localStorage.setItem(key,JSON.stringify(state)); } catch { unavailable(); }
  }

  // The same write order and read deadline as photo-feature/photo.py.
  const lab = get('[data-delay-lab]');
  const ticks = [...lab.querySelectorAll('.clock-buttons button')];
  function readAt(earlyWrite, now) {
    const writes = [[0,'A']];
    function choose(photo, at) {
      if (earlyWrite) writes.push([at+30,photo]);
      if (photo==='C') return;
      if (!earlyWrite) writes.push([at+30,photo]);
    }
    choose('B',0);
    choose('C',30);
    return writes.filter(([at])=>at<=now).pop()[1];
  }
  function replay(t) {
    const p1=readAt(true,t), p2=readAt(false,t);
    ticks.forEach(button=>button.setAttribute('aria-pressed',String(parseInt(button.textContent,10)===t)));
    lab.querySelector('.lab-output').textContent =
      t+' s · P1 shows '+p1+' · P2 shows '+p2+'. '+(p1===p2 ? 'The pending write is still invisible.' : 'P1 has exposed the rejected photo.');
  }
  ticks.forEach(button=>button.addEventListener('click',()=>replay(parseInt(button.textContent,10))));
  replay(30);

  const reveal = el => {
    const rect=el.getBoundingClientRect();
    if (rect.bottom > innerHeight-12 || rect.top < 0) el.scrollIntoView({block:'nearest',behavior:'instant'});
  };
  function renderRound(round,index) {
    const saved = state.attempts[round.dataset.challenge];
    const attempt = saved?.last===null ? null : saved;
    const answer = Number(round.dataset.answerIndex);
    const correct = attempt?.last===answer;
    const reaction = round.querySelector('.reaction');
    const solve = round.querySelector('[data-solution]');
    const labels = [...round.querySelectorAll('.choices button')];
    labels.forEach((b,j)=>{
      b.setAttribute('aria-pressed',String(attempt?.last===j));
      b.setAttribute('aria-disabled',String(correct));
    });
    const check = choices[index].nextElementSibling;
    check.textContent = attempt ? (correct ? ' · Done' : ' · Try again') : '';
    reaction.hidden = !attempt;
    solve.hidden = !correct;
    round.dataset.solved = String(correct);
    if (!attempt) return;
    reaction.querySelector('[data-result]').textContent = correct ? 'Why this works' : 'Try again';
    const reason=round.querySelectorAll('[data-reason]')[attempt.last].textContent;
    reaction.querySelector('[data-explain]').textContent = reason;
  }
  exercises.forEach((round,index)=>{
    const id=round.dataset.challenge;
    round.querySelectorAll('.choices button').forEach((btn, j)=>{
      btn.addEventListener('click',()=>{
        if (round.hidden || round.dataset.solved==='true') return;
        state.attempts[id]={first:state.attempts[id]?.first??j,last:j};
        save();
        renderRound(round,index);
        const feedback=round.querySelector('.reaction');
        if(round.dataset.solved==='true') {
          feedback.focus({preventScroll:true});
          const start=feedback.getBoundingClientRect().top;
          const bottom=round.querySelector('.continue').getBoundingClientRect().bottom;
          // Keep the selected answer in view whenever it fits with the explanation.
          const shift=Math.min(start-20, Math.max(0,bottom-innerHeight+42));
          if(shift) window.scrollBy({top:shift,behavior:'instant'});
        } else {
          // A retry stays on the button so the next option is one Tab away.
          reveal(feedback.querySelector('[data-explain]'));
        }
      });
    });
    const retry=round.querySelector('.retry');
    if (round.hasAttribute('data-note')) retry.before(notes[Number(round.dataset.note)]);
    retry.querySelector('button').addEventListener('click',()=>{
      state.attempts[id].last=null;
      save();
      round.querySelectorAll('details').forEach(d=>d.open=false);
      replay(30);
      renderRound(round,index);
      show(true);
    });
    renderRound(round,index);
  });
  const reset = workshop.querySelector(':scope > details button');
  reset.addEventListener('click',()=>{
    state=empty();
    save();
    workshop.querySelectorAll('details').forEach(d=>d.open=false);
    exercises.forEach(renderRound);
    replay(30);
    if(location.hash==='#'+first) show(true); else location.hash=first;
  });
  function result() {
    const list=summary.querySelector('ol');
    list.replaceChildren();
    let passed=0, count=0;
    exercises.forEach((el,i)=>{
      const attempt=state.attempts[el.dataset.challenge];
      if(attempt) count++;
      if(attempt?.first===Number(el.dataset.answerIndex)) { passed++; return; }
      const li=document.createElement('li');
      li.append(choices[i].cloneNode(true),attempt?' · Revisit':' · Unanswered');
      list.append(li);
    });
    summary.querySelector('p').textContent=passed+' correct on the first try out of '+count+' attempted. '+
      (list.children.length ? 'Try these decisions again or explain them aloud.' : 'Now try applying the same reasoning to a new case.');
  }

  // Keep the entire article and all worked answers readable if scripts are disabled.
  // Deep links show a single chapter. Keyboard users can move between choices, the answer and the next step.
  page.classList.add('studying');
  page.append(pager,footerLinks);
  const related=pages.filter(el=>['related-lessons','linked','more-notes'].includes(el.getAttribute('aria-labelledby')));
  files.querySelectorAll(':scope > h3, :scope > p:last-of-type').forEach(el=>el.hidden=true);
  files.querySelector('h2').textContent='Run the photo exercise';
  files.querySelectorAll(':scope > p')[1].firstChild.textContent='This is a fictional feature request. ';
  const name = get('h1');
  name.textContent='Working with a coding agent';
  const initial=state.current;
  mainLinks[0].href='#'+initial;
  const skip=document.querySelector('.skip-link[href="#main"]');
  skip?.addEventListener('click',event=>{
    if(event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    name.tabIndex=-1;
    name.focus({preventScroll:true});
    page.scrollIntoView({block:'start',behavior:'instant'});
  });
  function show(focus) {
    const hash=location.hash.slice(1)||initial;
    const requested = document.getElementById(hash);
    const readingSection = hash==='photo-files' ? files : pages.find(el=>el===requested || el.contains(requested));
    const active = exercises.find(el=>el.dataset.challenge===hash) || exercises.find(el=>el.dataset.challenge===state.current) || exercises[0];
    const overview = hash==='my-run';
    const practice = hash===first || overview || !readingSection;
    const speaking = hash===interview;
    const mode = practice ? 0 : speaking ? 1 : 2;
    mainLinks.forEach((a,i)=>i===mode ? a.setAttribute('aria-current','location') : a.removeAttribute('aria-current'));
    contents.hidden = mode!==2;
    contents.querySelector('details').open=false;
    workshop.hidden=!practice;
    footerLinks.hidden=!practice;
    pages.forEach(section=>{section.hidden=practice || readingSection!==section;});
    if(hash==='sources') related.forEach(el=>el.hidden=false);
    exercises.forEach(el=>el.hidden=el!==active || overview);
    summary.hidden=!overview;
    if(overview) result();
    if(practice && !overview && hash!=='main' && hash!=='top') {
      state.current=active.dataset.challenge;
      save();
      mainLinks[0].href='#'+state.current;
    }
    workshop.querySelector(':scope > details').open=false;
    const part=reading.findIndex(a=>a.hash==='#'+hash);
    contents.querySelector('summary').textContent=part<0?'Guide contents':'Guide contents · '+(part+1)+' of '+reading.length;
    pager.hidden=part<0;
    [...pager.children].forEach((el,i)=>el.hidden=i!==part);
    const target=practice ? (overview?summary:active).querySelector('h2') : readingSection.querySelector('h2');
    if(focus && target) {
      target.tabIndex=-1;
      target.focus({preventScroll:true});
    }
    if(focus || location.hash) {
      // Keep navigation and the first question together even for a deep link.
      window.scrollTo({top:0,behavior:'instant'});
    }
  }
  addEventListener('hashchange',()=>show(true));
  page.addEventListener('click',e=>{
    const a=e.target.closest('a[href^="#"]');
    if(a && a.hash===location.hash && !e.metaKey && !e.ctrlKey && !e.shiftKey && !e.altKey) {
      e.preventDefault();
      show(true);
    }
  });
  show(false);
})();
