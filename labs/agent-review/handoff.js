'use strict';
(() => {
  const root = document.querySelector('[data-takeover]');
  if (!root) return;
  const rounds = [...root.querySelectorAll('[data-round]')];
  const advance = root.querySelector('[data-advance]');
  const next = advance.querySelector('button');
  const end = root.querySelector('[data-final]');
  const topics = ['which trace to request','the last screen update','test selection','the limit of the evidence'];
  let position = 0;
  const missed = new Set();
  const statusOf = step => step.querySelector('[role=status]');
  for (const [i,step] of rounds.entries()) {
    const buttons = [...step.querySelectorAll('button')];
    for (const [j,button] of buttons.entries()) {
      button.addEventListener('click', () => {
        if (position !== i || !advance.hidden) return;
        const ok = j === Number(step.dataset.correct);
        if (!ok) missed.add(i);
        const status = statusOf(step);
        status.dataset.variant = ok ? 'success' : 'error';
        status.textContent = step.querySelector(ok ? '[data-why]' : '[data-hint]').textContent;
        buttons.forEach(b => b.setAttribute('aria-pressed',String(b===button)));
        if (!ok) return;
        buttons.forEach(b => b.setAttribute('aria-disabled','true'));
        next.textContent = i === rounds.length-1 ? 'Check my first choices' : 'Next decision';
        advance.hidden = false;
      });
    }
  }
  next.addEventListener('click', () => {
    if (advance.hidden) return;
    if (position === rounds.length) {
      end.hidden = true;
      missed.clear();
      for (const step of rounds) {
        const status = statusOf(step);
        status.dataset.variant = 'idle';
        status.textContent = '';
        step.querySelectorAll('button').forEach(button=>{
          button.removeAttribute('aria-disabled');
          button.removeAttribute('aria-pressed');
        });
      }
      position = 0;
    } else {
      rounds[position++].hidden = true;
    }
    if (position === rounds.length) {
      end.hidden = false;
      const title = end.querySelector('h3');
      title.textContent = (rounds.length-missed.size)+' of '+rounds.length+' correct on the first try';
      end.querySelector('[data-revisit]').textContent = missed.size ?
        'Revisit '+[...missed].map(i=>topics[i]).join(', ')+'.' :
        'Change the starting preview to Fee. Would the same check still expose a stale price?';
      next.textContent = 'Try again';
      title.focus();
      return;
    }
    advance.hidden = true;
    rounds[position].hidden = false;
    rounds[position].querySelector('h3').focus();
  });
  root.hidden = false;
})();
