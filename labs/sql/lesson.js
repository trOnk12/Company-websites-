// The original code stays readable when JavaScript is disabled.
for (const exercise of document.querySelectorAll('[data-sql-exercise]')) {
  const original = exercise.querySelector('code').textContent;
  const editor = exercise.querySelector('textarea');
  const controls = exercise.querySelector('[data-sql-controls]');
  const run = controls.querySelector('[data-run]');
  const edit = controls.querySelector('[data-edit]');
  const reset = controls.querySelector('[data-reset]');
  const output = exercise.querySelector('[data-output]');
  const status = exercise.querySelector(':scope > [role="status"]');

  const picker = exercise.querySelector('[data-sql-picker] select');
  const drafts = new Map();
  let active = 0;
  const starter = () => active ? picker.options[active].dataset.query : original;
  controls.hidden = false;
  editor.value = original;
  function showEditor() {
    exercise.querySelector('[data-code-snippet]').hidden = true;
    editor.parentElement.hidden = false;
    edit.hidden = true;
    reset.hidden = false;
  }
  edit.onclick = () => {
    showEditor();
    editor.focus();
  };
  if (picker) {
    picker.selectedIndex = 0;
    picker.closest('[data-sql-picker]').hidden = false;
    picker.onchange = () => {
      drafts.set(active, editor.value);
      active = picker.selectedIndex;
      showEditor();
      editor.value = drafts.get(active) ?? starter();
      // Keep the selector in place and bring the first change into the editor viewport.
      const lines = editor.value.split('\n');
      const base = original.split('\n');
      const changed = lines.findIndex((line, i) => line !== base[i]);
      editor.scrollTop = Math.max(0, changed - 2) * parseFloat(getComputedStyle(editor).lineHeight);
      output.replaceChildren();
      reset.textContent = active ? 'Restore this query' : 'Restore original SQL';
      status.textContent = 'Query loaded. Predict the result, then run it.';
    };
  }
  reset.onclick = () => {
    editor.value = starter();
    output.replaceChildren();
    status.textContent = active ? 'Query restored.' : 'Original SQL restored.';
    editor.focus();
  };
  editor.oninput = () => {
    if (!output.hasChildNodes()) return;
    output.replaceChildren();
    status.textContent = 'SQL changed. Run it to see the new result.';
  };
  // Keep the same button focused while a run can be cancelled.
  const runLabel = run.textContent;
  let stop;
  run.onclick = () => {
    if (stop) return stop();
    if (picker) picker.disabled = true;
    run.textContent = 'Stop';
    edit.disabled = true;
    reset.disabled = true;
    editor.readOnly = true;
    output.replaceChildren();
    status.textContent = 'Loading SQLite… Your query is waiting.';
    let worker;
    let timer;
    let finished = false;
    let ready = false;
    function finish(message) {
      if (finished) return;
      finished = true;
      clearTimeout(timer);
      if (worker) worker.terminate();
      stop = null;
      if (picker) picker.disabled = false;
      run.textContent = runLabel;
      edit.disabled = false;
      reset.disabled = false;
      editor.readOnly = false;
      status.textContent = message;
    }
    stop = () => finish('Stopped. Your SQL is still here.');
    try {
      worker = new Worker('/labs/sql/worker.js?ready=1');
      timer = setTimeout(() => finish('SQLite did not load within 60 seconds. Check your connection and try again.'), 60000);
      worker.onerror = () => finish(ready ? 'SQLite stopped. Run again to retry.' : 'SQLite could not start. Run again to retry.');
      worker.onmessage = ({ data }) => {
        if (finished) return;
        if (data.ready) {
          if (ready) return;
          ready = true;
          clearTimeout(timer);
          status.textContent = 'Running in a fresh SQLite database…';
          timer = setTimeout(() => finish('Stopped after 15 seconds. Shorten the query and run again.'), 15000);
          return;
        }
        if (data.error) return finish('SQLite: ' + data.error);
        for (const [index, result] of data.results.entries()) {
          const table = document.createElement('table');
          const count = result.rows.length;
          const amount = result.truncated ? 'first ' + count + ' rows' : count + (count === 1 ? ' row' : ' rows');
          table.createCaption().textContent = 'Result ' + (index + 1) + ' · ' + amount;
          const head = table.createTHead().insertRow();
          for (const name of result.columns) {
            const cell = document.createElement('th');
            cell.scope = 'col';
            cell.textContent = name;
            head.append(cell);
          }
          const body = table.createTBody();
          for (const values of result.rows) {
            const row = body.insertRow();
            for (const value of values) row.insertCell().textContent = value;
          }
          const box = document.createElement('div');
          box.className = 'table-wrap';
          box.append(table);
          if (!result.rows.length) box.append('No rows matched.');
          output.append(box);
        }
        finish(data.results.length ? 'Finished. Query results follow.' : 'Finished. Add a SELECT to inspect the rows.');
      };
      worker.postMessage(editor.value);
    } catch {
      finish('SQLite could not start. Run again to retry.');
    }
  };
}
