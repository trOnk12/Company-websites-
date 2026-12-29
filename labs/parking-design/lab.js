'use strict';
const byId = id => document.getElementById(id);

const { openDatabase, finished, runParking } = window.parkingReservations;

for (const [formId, outputId, retry] of [['parking','race-output',false], ['replay','retry-output',true]]) {
  const form = byId(formId);
  form.addEventListener('submit', async event => {
    event.preventDefault();
    const button = form.querySelector('button');
    if (button.hasAttribute('aria-disabled')) return;
    button.setAttribute('aria-disabled', 'true');
    try {
      const { replies, free, claims } = await runParking(new FormData(form), retry);
      byId(outputId).textContent = [...replies, `Committed state: ${free} free · Claims: ${claims.join(', ')}`].join('\n');
    }
    catch (error) { byId(outputId).textContent = 'The browser database could not run: ' + error.message; }
    finally { button.removeAttribute('aria-disabled'); }
  });
}

const rowStart = [
  'Committed: one free space and no claims. Ada and Ben begin separate transactions.',
  'Each inserts a provisional claim. Other connections still see no claims.',
  'Ada changes free from one to zero in her transaction. Ben attempts the same update and waits. The observer still reads one.'
];
const dutyStart = [
  'Ada and Ben are both on duty. The rule requires at least one to stay.',
  'Each reads two attendants in a separate transaction. Each decides it is safe to leave.',
  'Ada updates her own row and commits. The observer now sees only Ben on duty.'
];
const schedules = {
  commit: [...rowStart, 'Ada commits. Ben rechecks free > 0 against zero. His update changes zero rows.', 'Ben rolls back his provisional claim. Committed: zero free, Ada owns the only claim.'],
  rollback: [...rowStart, 'Ada rolls back. The stored count is one. Ben wakes and changes one row.', 'Ben commits. Committed: zero free, Ben owns the only claim.'],
  repeatable: [...dutyStart, 'Ben updates his own row using the earlier count. Both transactions commit.', 'Committed: zero on duty. Each row update succeeded, but the shared rule failed.'],
  serial: [...dutyStart, 'PostgreSQL rejects Ben’s transaction with SQLSTATE 40001. His attempted change does not commit.', 'Ben retries the entire decision, reads one attendant, and stays. Committed: one on duty.']
};
let step = 0;
function showStep() {
  const events = schedules[byId('schedule').value];
  byId('trace').textContent = 'Event ' + (step + 1) + ' of ' + events.length + '\n' + events[step];
  byId('next').setAttribute('aria-disabled', String(step === events.length - 1));
}
byId('next').onclick = event => {
  if (event.currentTarget.getAttribute('aria-disabled') === 'true') return;
  step++;
  showStep();
};
byId('restart').onclick = byId('schedule').onchange = () => { step = 0; showStep(); };
showStep();

byId('traffic').onsubmit = event => {
  event.preventDefault();
  const fields = new FormData(event.currentTarget);
  const limit = fields.get('limit') === '' ? Infinity : Number(fields.get('limit'));
  let waiting = 0;
  let dropped = 0;
  const results = [];
  for (const phase of ['peak','after']) {
    for (let second = 0; second < 60; second++) {
      waiting = Math.max(0, waiting + Number(fields.get(phase)) - Number(fields.get('capacity')));
      dropped += Math.max(0, waiting - limit);
      waiting = Math.min(waiting, limit);
    }
    results.push((phase === 'peak' ? 'After peak' : 'After recovery') + ': ' + waiting + ' waiting, ' + dropped + ' dropped in total.');
  }
  byId('queue-output').textContent = results.join('\n');
};

async function consumeEvent(db, eventId, protocol, cut) {
  const split = protocol === 'first';
  const initial = db.transaction(split ? 'processed' : ['processed', 'receipts'], 'readwrite');
  const committed = finished(initial);
  const processed = initial.objectStore('processed');
  const existing = processed.getKey(eventId);
  let skipped = false;
  function appendReceipt(tx) {
    tx.objectStore('receipts').add({eventId}, crypto.randomUUID());
  }
  existing.onsuccess = () => {
    skipped = protocol !== 'none' && existing.result !== undefined;
    if (skipped) return;
    if (protocol !== 'none') processed.put(true, eventId);
    if (cut === 'mid' && !split) { initial.abort(); return; }
    if (!split) appendReceipt(initial);
  };
  try { await committed; }
  catch (error) {
    if (cut === 'mid' && !initial.error) return 'Interrupted before commit; in-flight writes rolled back.';
    throw error;
  }
  if (skipped) return 'Existing processed ID suppressed the replay.';
  if (cut === 'mid') return 'Interrupted after the processed ID committed alone.';
  if (split) {
    const effect = db.transaction('receipts', 'readwrite');
    appendReceipt(effect);
    await finished(effect);
  }
  return cut === 'ack' ? 'Receipt committed; acknowledgement was lost.' : 'Receipt committed.';
}

byId('dispatch').onsubmit = async event => {
  event.preventDefault();
  const form = event.currentTarget;
  const fields = new FormData(form);
  const button = form.querySelector('button');
  if (button.hasAttribute('aria-disabled')) return;
  button.setAttribute('aria-disabled', 'true');
  const name = 'event-course-' + crypto.randomUUID();
  let db;
  try {
    const stores = ['grants', 'outbox', 'processed', 'receipts'];
    db = await openDatabase(name, stores);
    const grant = db.transaction(['grants','outbox'], 'readwrite');
    grant.objectStore('grants').put('Ada', 'B12');
    grant.objectStore('outbox').put({seat: 'B12'}, 41);
    await finished(grant);
    const first = await consumeEvent(db, 41, fields.get('protocol'), fields.get('cut'));
    db.close();
    db = await openDatabase(name, stores);
    const pending = db.transaction('outbox');
    const events = pending.objectStore('outbox').getAllKeys();
    await finished(pending);
    const log = [first];
    for (const id of events.result) {
      log.push('Replay: ' + await consumeEvent(db, id, fields.get('protocol'), null));
      const ack = db.transaction('outbox', 'readwrite');
      ack.objectStore('outbox').delete(id);
      await finished(ack);
    }
    const read = db.transaction(stores);
    const counts = stores.map(store => read.objectStore(store).count());
    await finished(read);
    const [grants, queued, processed, receipts] = counts.map(request => request.result);
    log.push('Grants: ' + grants + ' · Pending: ' + queued + ' · Processed IDs: ' + processed + ' · Receipts: ' + receipts);
    byId('delivery-output').textContent = log.join('\n');
  } catch (error) {
    byId('delivery-output').textContent = 'The browser database could not run: ' + error.message;
  } finally {
    if (db) db.close();
    if (window.indexedDB) indexedDB.deleteDatabase(name);
    button.removeAttribute('aria-disabled');
  }
};

// A small, ordered model. Compare every trace with confirmations.py (SQLite).
function traceReplies(order, policy) {
  const people = { A: 'Ada', B: 'Ben' };
  const sawFree = new Map();
  const confirmed = [];
  let owner = null;
  const lines = [];
  for (const id of order) {
    const name = people[id];
    if (!sawFree.has(id)) {
      sawFree.set(id, owner === null);
      lines.push(name + ' looks: ' + (owner ? 'full' : 'free'));
      continue;
    }
    if (!sawFree.get(id)) {
      lines.push(name + ' sees Full. No write.');
      continue;
    }
    const changed = policy === 'blind' || owner === null;
    if (changed) owner = name;
    const ok = policy === 'ignore' || changed;
    if (ok) confirmed.push(name);
    lines.push(name + (changed ? ' changes 1 row' : ' changes 0 rows') + ' → ' + (ok ? 'Confirmed' : 'Full'));
  }
  const matches = confirmed.length === 1 && confirmed[0] === owner;
  return { owner, confirmed, matches, lines };
}

const checkReplies = byId('check-replies');
if (checkReplies) {
  const result = byId('reply-trace');
  checkReplies.addEventListener('change', () => { result.textContent = 'Prediction changed. Run again to check.'; });
  checkReplies.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(checkReplies);
    const trace = traceReplies(data.get('order'), data.get('policy'));
    result.textContent = [...trace.lines, 'Saved owner: ' + trace.owner,
      'Confirmed: ' + trace.confirmed.join(', '), trace.matches
        ? 'The replies match the owner in this order.'
        : 'Two drivers got a confirmation for one space.'].join('\n');
  });
  byId('reply-controls').hidden = false;
}
