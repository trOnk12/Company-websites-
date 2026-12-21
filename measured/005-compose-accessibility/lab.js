'use strict';
{
  const $ = selector => document.querySelector(selector);
  const all = selector => Array.from(document.querySelectorAll(selector));

  function select(buttons, chosen) {
    for (const button of buttons) {
      button.setAttribute('aria-pressed', String(button === chosen));
      const target = button.getAttribute('aria-controls');
      if (target) document.getElementById(target).hidden = button !== chosen;
    }
  }

  if ($('#quiz')) {
    const picks = all('#quiz button');
    const replies = [
      'You picked A. The images are identical. Open the component tree to check which control has a name.',
      'You picked B. The images are identical. Open the component tree to check which control has a name.',
      'Exactly. Both PNGs are identical. Open the component tree and look for the name.'
    ];
    $('#quiz').hidden = false;
    picks.forEach((button, index) => button.addEventListener('click', () => {
      select(picks, button);
      $('#feedback').textContent = replies[index];
    }));
  }

  for (const group of all('[data-switch]')) {
    const buttons = Array.from(group.querySelectorAll('button'));
    select(buttons, buttons[0]);
    group.hidden = false;
    buttons.forEach(button => button.addEventListener('click', () => {
      select(buttons, button);
      const result = document.getElementById(button.getAttribute('aria-controls'));
      const message = result.querySelector('.result')?.textContent ||
        Array.from(result.querySelectorAll('tbody tr'), row =>
          Array.from(row.cells, cell => cell.textContent).join(' ')).join('. ') ||
        result.querySelector('.note, p')?.textContent;
      const status = document.getElementById(group.dataset.switch + '-status');
      if (status) status.textContent = button.textContent + '. ' + (message || 'Panel shown below.');
    }));
  }

  if ($('#compare-controls')) {
    const groups = all('#compare-controls [data-selector]');
    const pairs = all('[data-pair]');
    function showPair(announce) {
      const [input, phase, round] = groups.map(group =>
        group.querySelector('[aria-pressed=true]').value);
      const id = [phase, round, input].join('-');
      for (const pair of pairs) pair.hidden = pair.dataset.pair !== id;
      if (announce) $('#pair-status').textContent = pairs.find(pair => !pair.hidden)
        .querySelector('.eyebrow').innerText + '. Two reviews shown below.';
    }
    for (const group of groups) {
      group.addEventListener('click', event => {
        const chosen = event.target.closest('button');
        if (!chosen) return;
        for (const b of group.querySelectorAll('button')) {
          b.setAttribute('aria-pressed', String(b === chosen));
        }
        showPair(true);
      });
    }
    showPair(false);
    $('#compare-controls').hidden = false;
  }

  if ($('.rail')) {
    const stops = all('.rail button');
    let position = 0;
    function step(index, announce = true) {
      position = (index + stops.length) % stops.length;
      select(stops, stops[position]);
      $('#prev').textContent = position ? 'Previous' : 'Last step';
      $('#next').textContent = position === stops.length - 1 ? 'Start again' : 'Next step';
      if (announce) $('#step-note').textContent = $('#stage-' + position).innerText;
    }
    stops.forEach((button, index) => button.addEventListener('click', () => step(index)));
    $('#prev').addEventListener('click', () => step(position - 1));
    $('#next').addEventListener('click', () => step(position + 1));
    step(0, false);
    $('.rail').hidden = $('#advance').hidden = false;
  }
}
