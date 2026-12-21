'use strict';
const form = document.querySelector('#interactive form');
const result = document.getElementById('result');
const logs = [
  [['A',12], ['A',15], ['C',9], ['C',11]],
  [['B',4], ['B',null], ['B',5]],
  [['D',6]],
];
document.getElementById('interactive').hidden = false;
form.addEventListener('change', () => { result.textContent = ''; });
form.addEventListener('submit', event => {
  event.preventDefault();
  const ends = [...form.querySelectorAll('select')].map(select => Number(select.value));
  const prices = new Map();
  logs.forEach((log, p) => {
    for (const [key, price] of log.slice(0, ends[p])) {
      if (price === null) prices.delete(key);
      else prices.set(key,price);
    }
  });
  const entries = [...prices.keys()].sort().map(key => key + '=' + prices.get(key));
  const hints = [];
  if (ends[0] === 4) hints.push('P0 offset 3 replaced 9 with 11 after noon.');
  if (ends[0] === 2) hints.push('P0 stopped before C first appeared at offset 2.');
  if (ends[1] === 3) hints.push('P1 offset 2 added B again after noon.');
  if (ends[1] === 1) hints.push('P1 stopped before the deletion at offset 1.');
  if (ends[2] === 1) hints.push('P2 was empty at noon. Its first change came later.');
  const correct = prices.size === 2 && prices.get('A') === 15 && prices.get('C') === 9;
  const verdict = correct ? 'Noon prices match. Resume at 3, 2, 0.' :
    prices.size === 2 ? 'The count matches, but the prices or keys differ.' : 'The count differs from the noon list.';
  result.textContent = [entries.join(', ') + '.', verdict, ...hints].join(' ');
});

// A small, deterministic browser model of the separate real-broker fixture.
const liveForm = document.getElementById('live-form');
const liveResult = document.getElementById('live-result');
const changes = [['A',15], ['B',4], ['B',null], ['C',6],
  ['A',17], ['C',null], ['D',8], ['A',19], ['D',null]];
function pricesAt(end) {
  const view = new Map();
  for (const [key, price] of changes.slice(0,end)) {
    if (price === null) view.delete(key);
    else view.set(key,price);
  }
  return [...view].sort(([a],[b]) => a.localeCompare(b)).map(([k,v]) => k+'='+v).join(', ');
}
document.getElementById('live-controls').hidden = false;
liveForm.addEventListener('change', () => { liveResult.textContent = ''; });
liveForm.addEventListener('submit', event => {
  event.preventDefault();
  const choice = document.getElementById('live-policy').value;
  const [mapEnd,next,reason] = {
    early: [4,4,'C returns and D disappears.'],
    blind: [7,7,'A goes back to 17 even though the active reader reached 8.'],
    mixed: [7,8,'The map skips A=19 because replay resumes at 8.'],
    guard: [8,8,'The stale comparison fails. Catch up to 8, then switch. After D is removed: '+pricesAt(9)+', next 9.']
  }[choice];
  liveResult.textContent = pricesAt(mapEnd)+' · next '+next+'. '+reason;
});
