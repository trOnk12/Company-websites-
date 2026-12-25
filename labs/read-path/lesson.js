'use strict';

for (const box of document.querySelectorAll('[data-read-path]')) {
  const example = readPathExamples[box.dataset.readPath];
  const select = box.querySelector('select');
  const run = box.querySelector('[data-controls] button');
  const output = box.querySelector('[data-output]');
  const status = box.querySelector(':scope > [role="status"]');
  const call = box.querySelector('[data-call]');
  const dial = box.querySelector('input[type="range"]');
  function args() {
    const values = example.variants[Number(select.value)][1].slice();
    if (dial) values[values.length - 1] = dial.valueAsNumber;
    return values;
  }
  function updateCall() {
    if (dial) {
      const reading = dial.value + ' ' + example.range.unit;
      box.querySelector('output').value = reading;
      dial.setAttribute('aria-valuetext', reading);
    }
    call.textContent = example.run.name + '(' + args().map(a => JSON.stringify(a)).join(', ') + ')';
    output.replaceChildren();
    status.textContent = '';
  }
  updateCall();
  box.querySelector('[data-controls]').hidden = false;
  select.addEventListener('change', updateCall);
  if (dial) dial.addEventListener('input', updateCall);
  run.addEventListener('click', async () => {
    if (run.getAttribute('aria-disabled') === 'true') return;
    run.setAttribute('aria-disabled', 'true');
    if (dial) dial.disabled = true;
    select.disabled = true;
    try {
      const rows = await example.run(...args());
      const table = document.createElement('table');
      const head = table.createTHead().insertRow();
      for (const key of Object.keys(rows[0])) {
        const cell = document.createElement('th');
        cell.scope = 'col';
        cell.textContent = key;
        head.append(cell);
      }
      const body = table.createTBody();
      for (const values of rows) {
        const row = body.insertRow();
        for (const value of Object.values(values)) row.insertCell().textContent = value;
      }
      output.replaceChildren(table);
      status.textContent = example.summary
        ? example.summary(rows, dial.valueAsNumber)
        : select.selectedOptions[0].textContent + ' completed.';
    } finally {
      run.removeAttribute('aria-disabled');
      if (dial) dial.disabled = false;
      select.disabled = false;
    }
  });
}
