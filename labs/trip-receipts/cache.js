// Display the recorded SQLite calls. The browser never queries a shop or a model.
(() => {
  'use strict';
  for (const proof of document.querySelectorAll('.lookup-proof')) {
    const shared = proof.querySelector('[data-saving="shared"]');
    const separate = proof.querySelector('[data-saving="separate"]');
    const toggle = proof.querySelector('button');
    const fix = toggle.textContent;
    separate.hidden = true;
    toggle.parentElement.hidden = false;
    toggle.addEventListener('click', () => {
      shared.hidden = !shared.hidden;
      separate.hidden = !shared.hidden;
      toggle.textContent = shared.hidden ? 'Save one answer per account' : fix;
    });
  }
  for (const root of document.querySelectorAll('[data-cache-replay]')) {
    const controls = root.querySelector('.switches');
    const [order, key, repeat, guard] = controls.querySelectorAll('button');
    const shop = root.dataset.cacheReplay === 'orders';
    let reverse = false, fixed = false, same = false, verify = false;
    function show(announce = true) {
      const mode = (same ? 'repeat_' : '') + (reverse ? 'reverse' : 'forward') + (fixed ? '_separate' : '_shared');
      const opened = root.querySelector('[data-run]:not([hidden]) details').open;
      root.querySelectorAll('[data-run]').forEach(panel => { panel.hidden = panel.dataset.run !== mode; });
      const panel = root.querySelector('[data-run]:not([hidden])');
      panel.querySelector('details').open = opened;
      const valid = panel.dataset.valid === 'true';
      const rejected = verify && !valid;
      const result = panel.querySelector('.handoff');
      const answer = result.querySelector('strong');
      answer.textContent = rejected ? 'Withheld' : answer.dataset.answer;
      result.querySelector('b').textContent = rejected ? 'ID mismatch' : valid ? 'Correct' : 'Wrong';
      result.classList.toggle('withheld', rejected);
      panel.querySelector('.id-check').hidden = !verify;
      const item = shop ? (reverse ? 'jacket' : 'shoes') : (reverse ? 'Tuesday' : 'Monday');
      order.textContent = same ? 'Switch ' + (shop ? 'item' : 'day') : 'Reverse questions';
      repeat.textContent = same ? 'Ask about both ' + (shop ? 'orders' : 'trips') :
        (shop ? 'Ask about ' : 'Check ') + item + ' twice';
      key.setAttribute('aria-pressed',String(fixed));
      guard.setAttribute('aria-pressed',String(verify));
      if (announce) root.querySelector('.trace-announce').textContent =
        [...panel.querySelectorAll('.read-row b:first-child,.key-label,.handoff,.reason,.id-check:not([hidden])')]
          .map(el => el.innerText).join('. ');
    }
    order.addEventListener('click', () => { reverse = !reverse; show(); });
    key.addEventListener('click', () => { fixed = !fixed; show(); });
    repeat.addEventListener('click', () => { same = !same; show(); });
    guard.addEventListener('click', () => { verify = !verify; show(); });
    show(false);
    controls.hidden = false;
  }
})();
