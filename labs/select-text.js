'use strict';

// Older native pickers can truncate the selected text. Repeat only clipped
// values visually. The select already exposes the full value to screen readers.
if (CSS.supports('(appearance: base-select) and selector(select::picker(select))')) {
  for (const select of document.querySelectorAll('.lab-card select')) select.classList.add('lab-choice');
} else {
  for (const select of document.querySelectorAll('.lab-card select')) {
    const text = document.createElement('span');
    text.className = 'lab-choice-text';
    text.setAttribute('aria-hidden', 'true');
    select.after(text);
    function refresh() {
      text.textContent = select.selectedOptions[0]?.text || '';
      text.hidden = false;
      const style = getComputedStyle(select);
      const space = select.clientWidth - parseFloat(style.paddingLeft) - parseFloat(style.paddingRight) - 24;
      const range = document.createRange();
      range.selectNodeContents(text);
      text.hidden = range.getClientRects().length === 1 && range.getBoundingClientRect().width <= space;
    }
    new ResizeObserver(refresh).observe(select);
    select.addEventListener('change', refresh);
    window.addEventListener('hashchange', refresh);
    document.fonts.ready.then(refresh);
  }
}
