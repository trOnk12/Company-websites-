(() => {
  'use strict';
  const mock = document.querySelector('[data-mock-interview]');
  if (!mock) return;
  const section = mock.closest('section');
  const example = section.querySelector('details');
  const get = selector => mock.querySelector(selector);
  const all = selector => [...mock.querySelectorAll(selector)];
  const questions = all('[data-question]');
  const keys = all('[data-answer-key]');
  const position = get('[data-position]');
  const clock = get('[data-countdown]');
  const timer = get('[role="timer"]');
  const toggle = get('[data-countdown] button');
  const status = get('[role="status"]');
  const speak = get('[data-speak]');
  const rate = get('[data-rate]');
  const debrief = get('[data-debrief]');
  const check = get('[data-reconsider]');
  const budget = questions.reduce((ms, q) => ms + Number(q.dataset.minutes) * 60000, 0);
  let round = 0, revisit = [], remaining = budget, timed = false, deadline, interval;

  function focus(element) {
    element.focus({preventScroll: true});
    // Keep a visible interview heading in view on taller screens.
    const top = section.getBoundingClientRect().top;
    if (top < 0 || top > 85) mock.scrollIntoView({block: 'start', behavior: 'instant'});
  }

  function paintTime() {
    const s = Math.ceil(remaining / 1000);
    const digits = n => String(n).padStart(2, '0');
    timer.textContent = digits(Math.floor(s / 60)) + ':' + digits(s % 60);
  }

  // Keep the remaining time on pause. A delayed interval must not stretch the clock.
  function pause() {
    if (!interval) return;
    clearInterval(interval);
    interval = undefined;
    remaining = Math.max(0, deadline - Date.now());
    paintTime();
    toggle.textContent = remaining ? 'Resume' : 'Time’s up';
    toggle.setAttribute('aria-disabled', String(!remaining));
    if (!remaining) status.textContent = 'Time’s up. Finish your answer and compare it when you’re ready.';
  }

  toggle.addEventListener('click', () => {
    if (interval) return pause();
    if (!remaining) return;
    timed = true;
    deadline = Date.now() + remaining;
    toggle.textContent = 'Pause';
    interval = setInterval(() => {
      remaining = Math.max(0, deadline - Date.now());
      if (!remaining) pause();
      else paintTime();
    }, 250);
  });
  document.addEventListener('visibilitychange', () => { if (document.hidden) pause(); });
  window.addEventListener('pagehide', pause);
  window.addEventListener('hashchange', () => {
    if (location.hash !== '#' + section.getAttribute('aria-labelledby')) pause();
  });

  function ask() {
    const q = questions[round];
    position.textContent = 'Round ' + (round + 1) + ' of ' + questions.length + ' · ' + q.dataset.minutes + ' min';
    q.hidden = speak.hidden = false;
    rate.hidden = debrief.hidden = true;
    // Untimed learners can simply start speaking. After round one a new
    // fifteen-minute countdown would no longer describe the remaining task.
    clock.hidden = round > 0 && !timed;
    if (example) example.open = false;
  }

  get('[data-speak] button').addEventListener('click', () => {
    if (speak.hidden) return;
    questions[round].hidden = speak.hidden = true;
    keys[round].hidden = rate.hidden = false;
    focus(keys[round].querySelector('h3'));
  });

  function finish() {
    pause();
    position.textContent = 'Self-review';
    status.textContent = '';
    clock.hidden = rate.hidden = true;
    debrief.hidden = check.hidden = false;
    const heading = debrief.querySelector('h3');
    heading.textContent = revisit.length ? 'Try these points again' : 'You marked all four points covered';
    debrief.querySelector('ul').hidden = !revisit.length;
    all('[data-debrief] li').forEach((li, i) => { li.hidden = !revisit.includes(i); });
    // If the learner covered every point, change the final release decision.
    const variant = revisit[0] ?? questions.length - 1;
    all('[data-retry]').forEach((p, i) => { p.hidden = variant !== i; });
    all('[data-counterexample]').forEach(p => { p.hidden = true; });
    focus(heading);
  }

  all('[data-rate] button').forEach((button, index) => {
    button.addEventListener('click', () => {
      if (rate.hidden) return;
      if (index === 1) revisit.push(round);
      keys[round].hidden = true;
      round += 1;
      if (round === questions.length) return finish();
      ask();
      focus(questions[round].querySelector('h3'));
    });
  });
  check.querySelector('button').addEventListener('click', () => {
    const answer = all('[data-counterexample]')[revisit[0] ?? questions.length - 1];
    check.hidden = true;
    answer.hidden = false;
    answer.focus();
  });
  get('.mock-again button').addEventListener('click', () => {
    round = 0;
    revisit = [];
    remaining = budget;
    timed = false;
    paintTime();
    toggle.textContent = 'Start timer';
    toggle.removeAttribute('aria-disabled');
    ask();
    focus(questions[0].querySelector('h3'));
  });

  // Preserve the full written version if this script fails to load.
  ask();
  section.querySelectorAll(':scope > p, :scope > h3').forEach(node => { node.hidden = true; });
  if (example) example.querySelector('summary').textContent = 'Sample 45-second summary of the bug';
  mock.hidden = false;
})();
