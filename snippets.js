'use strict';

// Progressive enhancement only. Syntax and the original code are already in the HTML.
for (const snippet of document.querySelectorAll('[data-code-snippet]')) {
  const control = snippet.querySelector('.snippet-copy');
  const button = control.querySelector('button');
  const code = snippet.querySelector('pre > code');
  const status = snippet.querySelector('[role="status"]');
  // The unwrapped view preserves columns in traces and terminal output.
  if (CSS.supports('selector(:has(*))')) {
    const wrap = document.createElement('label');
    wrap.className = 'snippet-wrap';
    const checkbox = document.createElement('input');
    checkbox.type = 'checkbox';
    checkbox.defaultChecked = true;
    wrap.append(checkbox, 'Wrap lines');
    control.before(wrap);
  }
  if (!navigator.clipboard?.writeText) continue;
  control.hidden = false;
  const label = button.textContent;
  const item = label === 'Copy prompt' ? 'Prompt' : 'Code';
  let timer;
  button.addEventListener('click', async () => {
    clearTimeout(timer);
    status.textContent = '';
    button.textContent = label;
    try {
      await navigator.clipboard.writeText(code.textContent);
      button.textContent = 'Copied';
      status.dataset.variant = 'success';
      status.textContent = item + ' copied to clipboard.';
    } catch {
      status.dataset.variant = 'error';
      status.textContent = 'Could not copy. Select the ' + item.toLowerCase() + ' and copy it manually.';
    }
    timer = setTimeout(() => {
      button.textContent = label;
      status.textContent = '';
      status.dataset.variant = 'idle';
    }, 3500);
  });
}
