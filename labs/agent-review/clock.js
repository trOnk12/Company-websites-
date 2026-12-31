'use strict';
(() => {
  const lab = document.querySelector('[data-clock-lab]');
  if (!lab) return;
  const one = selector => lab.querySelector(selector);
  const guesses = [...lab.querySelectorAll('[data-guess] button')];
  const ticks = [...lab.querySelectorAll('[data-ticks] button')];
  function select(buttons, active){
    buttons.forEach(el=>el.setAttribute('aria-pressed',String(el === active)));
  }
  function show(button){
    select(ticks,button);
    const seconds = Number.parseInt(button.textContent,10);
    const minutes = Math.floor(seconds/60);
    const free = seconds <= 900;
    const label = value => value ? 'Free' : 'Fee';
    one('[data-time]').textContent = minutes + ':' + String(seconds % 60).padStart(2,'0');
    one('[data-value]').textContent = seconds + ' seconds → ' + minutes + ' whole minutes';
    const rows = [[minutes < 15, minutes+' < 15'],[minutes <= 15, minutes+' ≤ 15'],[free,seconds+' ≤ 900']];
    lab.querySelectorAll('dd').forEach((el,i) => {
      const [result,condition] = rows[i];
      el.textContent = condition+' → '+label(result);
      el.parentElement.classList.toggle('clock-wrong', result !== free);
    });
    const issue = rows[0][0] !== free ? 'The original charges one second too soon.' :
      rows[1][0] !== free ? 'The patch grants extra free time.' : 'Both comparisons give the right result here.';
    one('[data-observation]').textContent = seconds + ' s. The rule says “'+label(free)+'”. '+issue;
  }
  ticks.forEach(button => button.addEventListener('click',()=>show(button)));
  guesses.forEach((button,index) => button.addEventListener('click',()=>{
    select(guesses,button);
    one('#clock-feedback').textContent = (index === 0 ? 'You predicted the code correctly. ' : 'That is what the driver owes. ') +
      'At 901 seconds the patch says “Free” because it sees 15. The rule says “Fee”.';
    one('[data-runs]').hidden=false;
    show(ticks[2]);
  }));
  lab.hidden=false;
})();
