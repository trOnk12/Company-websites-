// Switch among the recorded Python runs. No quiz events and no customer data.
(() => {
  'use strict';
  for (const root of document.querySelectorAll('[data-cache-replay]')) {
    const controls = root.querySelector('.switches');
    const [order, key] = controls.querySelectorAll('button');
    const shop = root.dataset.cacheReplay === 'orders';
    let reverse = false, fixed = false;
    function show() {
      const mode = (reverse ? 'reverse' : 'forward') + (fixed ? '_separate' : '_shared');
      root.querySelectorAll('[data-run]').forEach(panel => { panel.hidden = panel.dataset.run !== mode; });
      order.textContent = 'Ask about ' + (shop ? (reverse ? 'jacket' : 'shoes') : (reverse ? 'Tuesday' : 'Monday')) + ' first';
      key.textContent = fixed ? (shop?'Customer ID only':'Driver ID only') : (shop?'Include order ID':'Include trip ID');
    }
    order.addEventListener('click', () => { reverse = !reverse; show(); });
    key.addEventListener('click', () => { fixed = !fixed; show(); });
    controls.hidden = false;
  }
})();
