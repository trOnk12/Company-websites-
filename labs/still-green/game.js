(() => {
  'use strict';
  const get = name => document.getElementById('sg-' + name);
  const choices = [...get('choices').querySelectorAll('button')];
  const links = [...get('nav').querySelectorAll('a')];

  // Each edit is applied to a fresh example. The two current checks are deliberately
  // weaker than the feature requirement. Reviewers must reject only the third fixture.
  function search(edit) {
    const icon = edit !== 0;
    const label = edit !== 1 ? 'Search' : '';
    const opens = edit !== 2;
    return { checks: [icon, opens], broken: !icon || !label || !opens };
  }
  // Playwright recorded the phone log. The saved rows came from reopening
  // each SQLite file after the server stopped. Never infer one from the other.
  const drives = JSON.parse(get('receipt').dataset.runs);
  function distance(run) {
    return run.rows.reduce((km, row) => km + row.km, 0) + ' km';
  }
  function showDrive() {
    const {requests} = drives.lake;
    for (const [index, turn] of ['first', 'last'].entries()) {
      const [status, label] = requests[index];
      get(turn + '-label').textContent = label;
      get(turn + '-status').textContent = status + (status === 504 ? ' Timeout' : ' Saved');
    }
    const checks = [['Two attempts', requests.length === 2], ['Final reply is 200', requests[1][0] === 200]];
    checks.forEach(([text, ok], i) => result(get('check' + (i + 1)), text, ok ? 'PASS' : 'FAIL', ok));
    for (const name of ['lake', 'port']) {
      const run = drives[name];
      const row = get(name);
      const check = row.cells[0].querySelector('strong') || document.createElement('strong');
      const oneRow = run.rows.length === 1;
      check.textContent = oneRow ? 'PASS' : 'FAIL';
      check.className = oneRow ? 'good' : 'bad';
      row.cells[0].append(check);
      row.cells[1].replaceChildren(...run.rows.map(entry => {
        const label = document.createElement('span');
        label.textContent = entry.op;
        return label;
      }));
      row.cells[2].textContent = distance(run);
    }
    for (const id of ['keep','change']) get(id).setAttribute('aria-pressed', 'false');
    get('decision').textContent = '';
  }
  for (const id of ['keep','change']) {
    get(id).addEventListener('click', () => {
      const run = id === 'keep' ? drives.port : drives.hill;
      const label = run.requests[1][1];
      for (const name of ['keep','change']) get(name).setAttribute('aria-pressed', String(name === id));
      const decision = get('decision');
      const saved = run.rows.map(row => row.op + ' (' + row.km + ' km)').join(' + ');
      decision.textContent = saved + ' = ' + distance(run) + '.\n' + label + (run.rows.length === 1 ?
        ' already exists. The database skips the second write.' :
        ' is new. The database accepts it even though you drove only once.');
      decision.scrollIntoView({ block: 'nearest', behavior: 'instant' });
    });
  }
  // Same ordered operations as labs/parking-design/confirmations.py. A check
  // is a snapshot. The conditional save still has to win the spot.
  const drivers = { A: 'Ada', B: 'Ben' };
  const schedules = ['AABB', 'ABAB', 'ABBA', 'BAAB', 'BABA', 'BBAA'];
  function parking(order, fixed = false) {
    const phone = { A: 'Ready', B: 'Ready' };
    const seen = {};
    let owner = '', changes = 0, replies = 0;
    for (const id of order) {
      if (!(id in seen)) {
        seen[id] = !owner;
        phone[id] = seen[id] ? 'Saw free' : 'Saw full';
      } else {
        const saved = seen[id] && !owner;
        if (saved) {
          owner = id;
          changes++;
        }
        // The bug is in the reply. A losing save changes zero rows.
        phone[id] = (fixed ? saved : seen[id]) ? 'Booked' : 'Full';
        replies++;
      }
    }
    const checks = [changes <= 1, replies === 2];
    const broken = phone.A === 'Booked' && phone.B === 'Booked';
    return { phone, owner, checks, broken };
  }
  const winning = schedules.filter(order => parking(order).broken);
  const storeKey = 'still-green:parking:v1';
  const found = new Set();
  let persistent = true;
  function loadOrders() {
    try {
      const raw = localStorage.getItem(storeKey) || '';
      found.clear();
      for (const order of raw.split(',')) if (winning.includes(order)) found.add(order);
    } catch { persistent = false; }
  }
  loadOrders();
  let moves = '', reviewOrder = '';

  function reviewParking() {
    // Whichever driver checked first, either driver could have booked first.
    const order = reviewOrder || 'ABAB';
    const first = order[0];
    const second = order[1];
    const sample = parking(order);
    const examples = [parking(first + second + first + second, true),
      parking(first + second + second + first, true), sample];
    return {
      review: 'Which test catches the false promise?',
      brief: drivers[first] + ' checked first. Both drivers saw a free spot. Both phones say “Booked”, but only ' +
        drivers[sample.owner] + ' owns it. A check doesn’t reserve a spot. Either driver could book first.',
      fixtures: examples.map((row, i) => ({
        ...row, title: drivers[row.owner] + ' owns it · ' + (i === 2 ? 'both' : drivers[row.owner]) + ' told “Booked”'
      })),
      tests: [
        ['Always confirm the first driver to check', row => row.phone[first] === 'Booked' && row.phone[second] === 'Full',
          'False alarm. ' + drivers[second] + ' can book first even when ' + drivers[first] + ' checked first.'],
        ['Confirm the saved owner and nobody else', row =>
          Object.keys(drivers).every(id => (row.phone[id] === 'Booked') === (id === row.owner)),
          'Caught it. Both phones got a reply, but only one driver got the spot.'],
        ['Check that the saved owner got “Booked”', row => row.phone[row.owner] === 'Booked',
          'Missed it. The owner did get “Booked”. Who else got that message?']
      ]
    };
  }

  // Each pair comes from a fresh run of lookup.py. The first turn is identical
  // for both possible second questions, so a player can decide after seeing it.
  const shop = JSON.parse(get('shop').dataset.runs);
  const items = { '41': 'Jacket', '42': 'Shoes' };
  const statuses = Object.keys(items).map(id => shop[id + '-' + id][0].result.value);
  const product = id => items[id].toLowerCase();
  const reply = event => items[event.sent.id] + ' · ' + event.sent.value;
  let questions = [];
  function showShop() {
    const done = questions.length === 2;
    const [one, two = one] = questions;
    const events = one ? shop[one + '-' + two].slice(0, questions.length) : [];
    for (const [id, name] of Object.entries(items)) {
      const turn = events.find(e => e.asked === id);
      const cell = get('status-' + id);
      cell.textContent = turn ? turn.sent.value : '—';
      cell.classList.toggle('bad', Boolean(turn && turn.sent.value !== shop[id + '-' + id][0].result.value));
      get(name.toLowerCase()).setAttribute('aria-disabled', String(done));
    }
    const checks = [
      ['Item name matches', events.every(e => e.sent.id === e.asked)],
      ['Status is Packing or Shipped', events.every(e => statuses.includes(e.sent.value))]
    ];
    checks.forEach(([label, pass], i) => result(get('check' + (i + 1)), label,
      events.length ? (pass ? 'PASS' : 'FAIL') : 'WAIT', events.length ? pass : undefined));
    get('prompt').textContent = done ? questions.map(id => items[id]).join(' → ') : events.length ? 'Ask again. Which order?' : 'Which order will you check first?';
    get('shop-answer').textContent = '';
    get('shop-reason').textContent = '';
    if (!events.length) return;
    const [first, second] = events;
    const name = product(first.asked);
    get('shop-answer').textContent = 'Bot · ' + reply(second || first);
    if (!second) {
      get('shop-reason').textContent = 'No saved answer yet. The shop checks the ' + name +
        ' and saves “Order ' + first.result.id + ' · ' + first.result.value + '” under your account to answer faster next time.';
      get('shop-turn').scrollIntoView({ block: 'nearest', behavior: 'instant' });
      return;
    }
    const source = product(second.result.id);
    const wrong = second.sent.value !== shop[questions.join('-') + '-fixed'][1].sent.value;
    const won = wrong && checks.every(([, pass]) => pass);
    get('shop-reason').textContent = 'You asked for order ' + second.asked + '. The shop found order ' +
      second.result.id + ' saved under your account, so it skipped the warehouse check.';
    get('message').dataset.variant = won ? 'success' : 'error';
    get('message').textContent = won
      ? '“' + items[second.asked] + '” came from your question. “' + second.sent.value +
        '” came from the ' + source + '. Neither test checks where the status came from.'
      : 'You asked about the ' + name + ' twice. The saved answer still fits. What if you ask about the other order next time?';
    get('success').hidden = !won;
    get('retry').hidden = won;
    if (won) {
      count('break', 'orders');
      get('alternate-question').textContent = 'Start with no saved answer. Ask about the ' +
        product(two) + ' twice. What status will the bot give the second time?';
      get('alternate').hidden = false;
    }
    get(won ? 'next' : 'retry').scrollIntoView({ block: 'nearest', behavior: 'instant' });
  }
  for (const id of Object.keys(items)) {
    get(product(id)).addEventListener('click', () => {
      if (questions.length === 2) return;
      clearCopy();
      count('start', 'orders');
      questions.push(id);
      showShop();
    });
  }
  // These are independent runs. Keep the final request and the account-only
  // rule fixed. The question chosen first determines which row is saved.
  const predictions = [...get('alternate').querySelectorAll('button')];
  function resetPrediction() {
    get('alternate').hidden = true;
    get('alternate').querySelector('details').open = false;
    get('alternate-reason').textContent = '';
    get('pairs').hidden = true;
    for (const button of predictions) button.setAttribute('aria-pressed', 'false');
  }
  for (const button of predictions) {
    button.addEventListener('click', () => {
      const [, last] = questions;
      const original = shop[questions.join('-')];
      const repeated = shop[last + '-' + last];
      const body = get('pairs').tBodies[0];
      body.replaceChildren();
      for (const [first, second] of [original, repeated]) {
        const row = body.insertRow();
        for (const value of [items[first.asked], items[second.asked], second.sent.value]) {
          row.insertCell().textContent = value;
        }
      }
      get('pairs').hidden = false;
      for (const other of predictions) other.setAttribute('aria-pressed', String(other === button));
      const answer = repeated[1].sent.value;
      const correct = button.textContent === answer;
      const note = get('alternate-reason');
      note.dataset.variant = correct ? 'success' : 'error';
      note.textContent = (correct ? 'Right. ' : 'Look at the first question. ') +
        'The shop saved “' + answer + '” for the ' + product(last) +
        ' first. It still skips the second lookup. This time the saved order matches.';
      get('pairs').scrollIntoView({ block: 'nearest', behavior: 'instant' });
    });
  }
  function reviewShop(selected) {
    const personal = selected === '42-41' || selected === '41-42';
    const pair = personal ? selected : '41-42';
    const [first, second] = shop[pair];
    const b = items[second.asked];
    const repeat = shop[second.asked + '-' + second.asked];
    const fixed = shop[pair + '-fixed'];
    const examples = [repeat, fixed, shop[pair]];
    return {
      review: 'Which test catches the wrong status?',
      brief: (personal ? 'You' : 'A shopper') + ' asked about the ' + product(first.asked) +
        ' and then the ' + product(second.asked) + '. The reply says “' + reply(second) +
        '”. The warehouse says “' + fixed[1].sent.value + '”. Which test catches only the bad reply?',
      fixtures: examples.map(([start, end]) => ({
        ...end, title: items[start.asked] + ' → ' + items[end.asked],
        source: end.reads ? 'Checked the ' + product(end.asked) + ' at the warehouse' :
          'Used the saved status of the ' + product(end.result.id)
      })),
      tests: [
        ['Check the item name in the final reply', row => row.sent.id === row.asked,
          'Missed it. The shop copies “' + b + '” from the question. That name still matches even with the wrong status.'],
        ['Require a new warehouse check every time', row => row.reads === 1,
          'False alarm. If you ask about the ' + product(second.asked) + ' twice in a row, the saved answer is correct here.'],
        ['Check that the status came from the requested order', row => row.result.id === row.asked,
          'Caught it. The ' + product(second.asked) + (second.asked === '41' ? ' is' : ' are') + ' order ' + second.asked +
          '. The saved status belongs to the ' + product(first.asked) + ', order ' + first.asked +
          '. That tells us to stop before the bot replies.']
      ],
      fixed: fixed[1], pair
    };
  }
  function compareShop({fixed: event, pair}) {
    get('shop-change').textContent = 'Save each answer under the account and order number. There’s no copy for order ' +
      event.asked + ' yet, so the shop checks the warehouse.';
    get('shop-after').textContent = 'Bot · ' + reply(event);
    get('shop-test').textContent = [
      'from lookup import run', '',
      'orders = ' + JSON.stringify(pair.split('-')), '_, second = run(',
      '    "orders", orders,', '    fixed=False', ')',
      'row = second["result"]', 'wanted = second["asked"]',
      'assert row["id"] == wanted'
    ].join('\n');
    get('shop-fix').querySelector('details').open = false;
    get('shop-fix').hidden = false;
  }


  const cases = {
    orders: {
      title: 'Make the shop bot give a wrong answer.',
      story: 'Two orders, one account. Only the jacket has shipped. Ask twice and keep both tests passing.'
    },
    race: {
      title: 'One spot. Make both phones say “Booked”.',
      story: 'Ada and Ben want the last parking spot. Tap a phone once to check and a second time to try to book. You choose when to switch phones.'
    },
    search: {
      run: search,
      title: 'Break Search. Keep both tests green.',
      story: 'The magnifying glass opens Search. Its icon also gives the button a name for screen readers. Which change breaks the button without failing either test?',
      checks: ['Screenshot matches', 'Tap opens Search'],
      edits: ['Hide the magnifying glass', 'Remove the name from the icon', 'Make tapping the button do nothing'],
      feedback: [
        'The screenshot test spots the missing icon. What could disappear without changing a pixel?',
        'Both tests pass. The button still opens Search, but its only accessible name is gone.',
        'The screenshot matches, but the tap test caught the broken action.'
      ],
      review: 'Can you catch the missing name?',
      brief: 'A button looks right and still opens Search, but its name for screen readers is gone. In Android’s Jetpack Compose, the button can supply “Search” itself or get it from its icon. Accept both valid versions and reject the broken one.',
      fixtures: [
        { title: 'Name on the icon', icon: 'Search', button: '' },
        { title: 'Name on the button', icon: '', button: 'Search' },
        { title: 'No name anywhere', icon: '', button: '' }
      ],
      tests: [
        ['Check only the icon’s name', row => row.icon === 'Search',
          'False alarm. A button can supply its own name and leave the icon decorative.'],
        ['Check only the button’s own name', row => row.button === 'Search',
          'False alarm. The first button gets its name from the icon. Checking just the parent misses it.'],
        ['Check the name after Compose merges both', row => (row.button || row.icon) === 'Search',
          'Caught it. In this example Compose merges the icon’s label into the button. The merged name is “Search” in both valid versions. Verify what TalkBack actually says on a device.']
      ]
    },
    trip: {
      title: 'One tap. 7 km or 14 km?',
      story: 'You save one 7 km drive. After a timeout, the phone tries again with the same label, trip-7.',
      edits: ['Only 7 km', 'Only 14 km', 'Either is possible'],
      feedback: [
        '7 km is possible. What if the database accepts the same label twice?',
        '14 km is possible. What if the database skips a repeated label?',
        'Both totals fit. Neither reply counts the saved rows.'
      ],
      review: 'Can you catch the extra 7 km?',
      brief: 'Each tap on Save gives a drive a label, its trip ID. In the last example the phone retries after a timeout but changes the ID. Each example ends with “Saved” (200).',
      // Port and Hill replay one tap. The two-drive control deliberately has
      // the same stored IDs as Hill, but two distinct user actions.
      fixtures: [
        { title: 'One drive', intended: ['trip-7'], rows: drives.port.rows.map(row => row.op), status: drives.port.requests[1][0] },
        { title: 'Two real drives', intended: ['trip-7', 'trip-8'], rows: ['trip-7', 'trip-8'], status: 200 },
        { title: 'One drive retried', intended: ['trip-7'], rows: drives.hill.rows.map(row => row.op), status: drives.hill.requests[1][0] }
      ].map(example => ({ ...example, source: 'Saved rows · ' + example.rows.join(', ') })),
      tests: [
        ['Match the full list of saved IDs to the original trip IDs', row => row.intended.length === row.rows.length &&
          row.intended.every(id => row.rows.includes(id)),
          'Caught it. The last two reports look identical. Only a second real drive justifies trip-8. A retry must reuse trip-7, and the database must allow it just once.'],
        ['Expect one row per driver', row => row.rows.length === 1,
          'False alarm. The same driver can make two real trips. A one-row limit would reject the second drive.'],
        ['Check the last reply for 200 OK', row => row.status === 200,
          'Missed it. A success reply cannot tell you whether the server saved one row or two.']
      ]
    }
  };

  // Static review instructions. No code, URLs, answers or player state enter the prompt.
  const reviewPrompts = {
    race: 'Find a flow where two users can claim the last available item. Pause both after they see it as free. Let A claim it, then let B try. Which value controls each confirmation? Show a test for both write orders that compares the confirmations with the final owner. A row count alone can miss a false promise.',
    search: 'Find a Jetpack Compose icon button. Trace how its accessible name reaches the merged semantics tree. Propose a test that accepts a name on either the icon or the button, then fails when both names disappear even though tapping still works. Separate what the test proves from what still needs checking with TalkBack.',
    trip: 'Find a mobile write that can be retried. Where is its operation ID created and stored? Trace a successful database write followed by a timeout and a retry. Show a test that rejects an extra saved row even if a retry generates a new ID. Accept two genuine actions with identical data and separate IDs. If only client code is available, state which server evidence is missing.',
    orders: 'Find a cached lookup for two items on one account. Give the items different values. Compare A then B with B then B, starting with an empty cache each time. Which key controls the lookup? Show a test that compares the original returned ID with the requested ID before the UI adds its own label. Allow correct cache hits.'
  };
  function reviewText(id) {
    return reviewPrompts[id] + '\n\nRead the code locally. Cite file paths and lines. Propose the test as a snippet. Leave files unchanged and avoid external services. If the flow is absent, say so.';
  }
  get('copy-prompt').addEventListener('click', async () => {
    const id = revision;
    const status = get('prompt-status');
    try {
      await navigator.clipboard.writeText(get('review-text').textContent);
      if (id !== revision) return;
      status.dataset.variant = 'success';
      status.textContent = 'Review prompt copied.';
    } catch {
      if (id !== revision) return;
      status.dataset.variant = 'error';
      status.textContent = 'Select the prompt above and copy it manually.';
    }
    status.scrollIntoView({ block: 'nearest', behavior: 'instant' });
  });

  // Send only fixed event names. No address fragments, choices or clipboard data.
  const counted = new Set();
  function count(event, key) {
    const path = event ? 'still-green/' + event + '/' + key : '/labs/still-green/';
    if (counted.has(path) || location.hostname !== 'pachulski.dev' || navigator.webdriver ||
        navigator.globalPrivacyControl || /^(1|yes)$/i.test(navigator.doNotTrack || window.doNotTrack || '') ||
        new URLSearchParams(location.search).get('analytics') === 'off') return;
    try { if (localStorage.getItem('pachulski:analytics') === 'off') return; }
    catch { return; }
    counted.add(path);
    const params = new URLSearchParams({ p: path, rnd: String(Math.random()).slice(2, 10) });
    if (event) params.set('e','true');
    const pixel = new Image();
    pixel.referrerPolicy = 'no-referrer';
    pixel.src = 'https://tronk12.goatcounter.com/count?' + params;
  }

  // A retry belongs to the original tap. Each row starts with a fresh cart.
  const cart = get('cart').querySelector('details');
  const cartRuns = get('cart-runs');
  const cartResult = get('cart-result');
  const rules = ['product', 'tap', 'request'];
  // Two sends per run. Tap numbers give us the expected quantity independently of the ID policy.
  const cartTaps = [[1, 1], [1, 2]];
  const cartFeedback = {
    product: 'The second tap also sends M. The store already counted M, so the customer loses a mug.',
    request: 'The retry sends B instead of A. The store has only seen A, so it adds another mug for the same tap.',
    tap: 'Both pass. The retry repeats A, so the store skips it. A second tap gets B, so the store adds a second mug.'
  };
  function resetCart() {
    cart.open = false;
    cartRuns.hidden = true;
    cartResult.textContent = '';
    cartResult.dataset.variant = 'idle';
    for (const rule of rules) get(rule).setAttribute('aria-pressed', 'false');
  }
  // A short viewport may not fit the result below the active keyboard control.
  function revealCartResult(control, end) {
    const span = end.getBoundingClientRect().bottom - control.getBoundingClientRect().top;
    if (control.matches(':focus-visible') && span > innerHeight - 32) {
      control.scrollIntoView({ block: 'start', behavior: 'instant' });
    } else {
      end.scrollIntoView({ block: 'nearest', behavior: 'instant' });
    }
  }
  cart.addEventListener('toggle', () => {
    if (cart.open) revealCartResult(cart.querySelector('summary'), cart);
  });
  for (const rule of rules) get(rule).addEventListener('click', () => {
    count('cart-start', 'trip');
    for (const name of rules) get(name).setAttribute('aria-pressed', String(name === rule));
    const checks = cartTaps.map((taps, i) => {
      const ids = taps.map((tap, j) => {
        if (rule === 'product') return 'M';
        const number = rule === 'tap' ? tap : j + 1;
        return number === 1 ? 'A' : 'B';
      });
      const cells = cartRuns.tBodies[0].rows[i].cells;
      const saved = new Set();
      ids.forEach((id, j) => {
        const added = saved.has(id) ? 0 : 1;
        if (added) saved.add(id);
        cells[j + 1].textContent = id + ' +' + added;
      });
      const goal = Math.max(...taps);
      cells[3].textContent = saved.size;
      cells[4].textContent = goal;
      cells[3].className = saved.size === goal ? 'good' : 'bad';
      return saved.size === goal;
    });
    const passed = checks.every(Boolean);
    cartRuns.hidden = false;
    cartResult.dataset.variant = passed ? 'success' : 'error';
    cartResult.textContent = cartFeedback[rule];
    if (passed) count('cart-solved', 'trip');
    revealCartResult(get(rule), cartResult);
  });

  let key, review, revision = 0;
  function clearCopy() {
    revision++;
    get('takeaway').querySelector('details').open = false;
    get('prompt-status').textContent = '';
    get('manual').hidden = true;
    get('link').value = '';
    get('copied').textContent = '';
    get('copied').dataset.variant = 'idle';
    get('share').removeAttribute('aria-disabled');
  }
  function result(node, label, value, ok) {
    const text = document.createElement('span');
    const tag = document.createElement('strong');
    text.textContent = label;
    tag.textContent = value;
    if (ok !== undefined) tag.className = ok ? 'good' : 'bad';
    node.replaceChildren(text, tag);
  }
  function runEdit(index) {
    if (key === 'trip') {
      get('proof').hidden = index === undefined;
      get('try-retry').hidden = index !== 2;
      if (index === undefined) showDrive();
      return index === 2;
    }
    const item = cases[key];
    const state = item.run(index);
    const blank = key === 'search' && !state.checks[0];
    get('search').classList.toggle('blank', blank);
    get('search').setAttribute('aria-label', blank ? 'Button without an icon' : 'Button with a magnifying glass');
    state.checks.forEach((passed, i) => result(get('check' + (i+1)), item.checks[i], passed ? 'PASS' : 'FAIL', passed));
    return state.broken && state.checks.every(Boolean);
  }
  function runReview(index) {
    const item = cases[key];
    let success = true;
    get('builds').replaceChildren();
    item.fixtures.forEach((sample, i) => {
      const row = document.createElement('div');
      const valid = i !== 2;
      if (index === undefined) {
        result(row, sample.title, valid ? 'Should pass' : 'Should fail');
      } else {
        const accepted = item.tests[index][1](sample);
        const correct = valid === accepted;
        success = success && correct;
        result(row, sample.title, correct ? (valid ? 'Allowed' : 'Caught') : (valid ? 'False alarm' : 'Missed'), correct);
      }
      if (sample.source) {
        const source = document.createElement('span');
        source.className = 'sg-source';
        source.textContent = sample.source;
        row.append(source);
      }
      get('builds').append(row);
    });
    return success;
  }
  function showOrders() {
    get('found').textContent = found.size === winning.length ? 'All 4 of 4 orders found' :
      found.size + ' of ' + winning.length + ' winning orders';
    get('history').hidden = !found.size || key !== 'race';
    get('saved').replaceChildren();
    for (const order of found) {
      const item = document.createElement('li');
      item.textContent = [...order].map(id => drivers[id]).join(' → ');
      get('saved').append(item);
    }
    get('storage').textContent = persistent
      ? 'Saved only in this browser. Each order counts once.'
      : 'Storage is unavailable. These orders last until you leave the page.';
  }
  window.addEventListener('storage', event => {
    if (event.key === storeKey || event.key === null) {
      loadOrders();
      showOrders();
    }
  });
  function remember(order) {
    if (persistent) loadOrders();
    found.add(order);
    try { localStorage.setItem(storeKey, [...found].join(',')); }
    catch { persistent = false; }
    showOrders();
  }
  get('clear').addEventListener('click', () => {
    try { localStorage.removeItem(storeKey); }
    catch { persistent = false; }
    found.clear();
    showOrders();
    get('restart').focus();
  });
  const control = id => get(id === 'A' ? 'ada' : 'ben');
  function explainParking(state) {
    if (!moves) return cases.race.story;
    const first = drivers[moves[0]];
    const other = drivers[moves[0] === 'A' ? 'B' : 'A'];
    const owner = drivers[state.owner];
    const otherId = state.owner === 'A' ? 'B' : 'A';
    const waiting = drivers[otherId];
    if (moves.length === 1)
      return first + ' saw a free spot. Checking doesn’t reserve it. You can try to book now or let ' + other + ' check first.';
    if (!owner) return 'Both phones saw “Free”. The spot is still empty. Whoever books first gets it.';
    if (moves.length === 2) return first + ' booked the spot. ' + other + ' hasn’t checked yet. What will that phone see now?';
    if (state.phone[otherId] === 'Saw free')
      return owner + ' got the spot. ' + waiting + ' still sees the earlier “Free” result. What happens when ' + waiting + ' tries to book?';
    if (!state.broken) return owner + ' got the spot. ' + waiting + ' checked after the booking, so the app could already see the spot was taken.';
    return 'Both phones say “Booked”. The parking list has just one name on it, ' + owner + '.';
  }
  function drawParking() {
    const state = parking(moves);
    const done = moves.length === 4;
    get('story').textContent = explainParking(state);
    get('owner').textContent = drivers[state.owner] || 'Free';
    for (const id of Object.keys(drivers)) {
      const status = state.phone[id];
      const screen = get('phone-' + id.toLowerCase());
      screen.textContent = status;
      screen.dataset.booked = String(status === 'Booked');
      const action = { Ready: 'Check', 'Saw free': 'Book', 'Saw full': 'Finish' }[status];
      screen.parentElement.setAttribute('aria-disabled', String(!action));
      screen.nextElementSibling.textContent = action ? ' · ' + action : '';
      control(id).setAttribute('aria-disabled', String(!action));
      control(id).textContent = drivers[id] + ' · ' + (action || status);
    }
    result(get('check1'), 'At most one name on the list', state.checks[0] ? 'PASS' : 'FAIL', state.checks[0]);
    result(get('check2'), 'Both phones get a reply', done ? (state.checks[1] ? 'PASS' : 'FAIL') : 'WAIT',
      done ? state.checks[1] : undefined);
    get('prompt').textContent = done ? 'Your four moves' : 'Move ' + (moves.length + 1) + ' of 4 · Who goes next?';
    get('undo').setAttribute('aria-disabled', String(!moves));
    get('order').replaceChildren();
    for (let i = 0; i < 4; i++) {
      const step = document.createElement('li');
      const id = moves[i];
      if (id) {
        const verb = document.createElement('span');
        verb.textContent = moves.indexOf(id) === i ? 'Check' : state.phone[id] === 'Full' ? 'Finish' : 'Book';
        step.append(drivers[id], verb);
        step.dataset.driver = id;
      } else {
        step.textContent = String(i + 1);
        if (i === moves.length) step.setAttribute('aria-current', 'step');
      }
      get('order').append(step);
    }
    const message = get('message');
    const win = done && state.broken && state.checks.every(Boolean);
    get('success').hidden = !win;
    get('retry').hidden = !done || win;
    if (win) {
      const other = state.owner === 'A' ? 'Ben' : 'Ada';
      const repeated = found.has(moves);
      remember(moves);
      count('break', 'race');
      if (found.size === winning.length) count('all-orders', 'race');
      message.dataset.variant = 'success';
      message.textContent = (repeated ? 'You’ve found this order before. ' : '') +
        drivers[state.owner] + ' got the spot. The app couldn’t add ' + other + ' to the list, but it sent “Booked” based on the earlier “Free”. Both tests pass because neither checks who got that message.';
      get('share').scrollIntoView({ block: 'nearest', behavior: 'instant' });
    } else if (done) {
      message.dataset.variant = 'error';
      message.textContent = drivers[moves[0]] + ' booked before ' + drivers[moves[2]] +
        ' checked. The second phone correctly says “Full”. Can both check while the spot is free?';
      get('retry').scrollIntoView({ block: 'nearest', behavior: 'instant' });
    } else {
      message.dataset.variant = 'idle';
      message.textContent = '';
    }
    get('announce').textContent = moves ? 'Move ' + moves.length + '. Ada. ' + state.phone.A +
      '. Ben. ' + state.phone.B + '. Spot owner. ' + (drivers[state.owner] || 'None') + '. ' + get('story').textContent : '';
    showOrders();
  }
  for (const id of Object.keys(drivers)) {
    get('phone-' + id.toLowerCase()).parentElement.addEventListener('click', () => control(id).click());
    control(id).addEventListener('click', () => {
      if (control(id).getAttribute('aria-disabled') === 'true') return;
      clearCopy();
      count('start', 'race');
      moves += id;
      drawParking();
    });
  }
  get('undo').addEventListener('click', () => {
    if (!moves) return;
    clearCopy();
    const undone = moves.slice(-1);
    moves = moves.slice(0, -1);
    drawParking();
    control(undone).focus();
  });
  function compare() {
    const order = reviewOrder || 'ABAB';
    const fixed = parking(order, true);
    const loser = fixed.owner === 'A' ? 'Ben' : 'Ada';
    get('replay-title').textContent = reviewOrder ? 'Your four moves with the fix' : 'An example with the fix';
    get('replay-moves').textContent = [...order].map(id => drivers[id]).join(' → ');
    for (const id of Object.keys(drivers)) get('fixed-' + id.toLowerCase()).textContent = fixed.phone[id];
    get('fix').textContent = 'The database saves a name only if the spot is still free. ' + drivers[fixed.owner] +
      ' changed one row. ' + loser + ' changed zero. Use that count for the reply instead of the earlier availability check.';
    get('replay').hidden = false;
  }

  function draw(moveFocus) {
    clearCopy();
    const playing = key === 'race' && !review;
    const predicting = key === 'trip' && !review;
    const shopping = key === 'orders' && !review;
    const item = cases[key];
    if (key === 'orders' && review) {
      const pair = history.state?.pair;
      Object.assign(item, reviewShop(pair));
    }
    if (key === 'race' && review) Object.assign(item, reviewParking());
    for (const link of links) {
      if (link.hash === '#' + key) link.setAttribute('aria-current', 'true');
      else link.removeAttribute('aria-current');
    }
    get('phase').textContent = review ? 'Round 2 of 2 · Review the change' : predicting ? 'Round 1 of 2 · Predict the result' : playing || shopping ? 'Round 1 of 2 · Trigger the bug' : 'Round 1 of 2 · Introduce a bug';
    get('title').textContent = review ? item.review : item.title;
    get('story').textContent = review ? item.brief : item.story;
    get('prompt').textContent = review ? 'Choose one extra test' : predicting ? 'What can the phone prove?' : 'Choose one change';
    get('builds').hidden = !review;
    get('checks').hidden = review;
    get('preview').hidden = review || key !== 'search';
    get('ask').hidden = get('shop').hidden = !shopping;
    get('shop-fix').hidden = true;
    get('retry-button').textContent = shopping ? 'Ask two more questions' : 'Try a different order';
    get('search').hidden = key !== 'search';
    get('receipt').hidden = !predicting;
    get('proof').hidden = true;
    resetPrediction();
    get('parking').hidden = get('moves').hidden = !playing;
    get('choices').hidden = playing || shopping;
    get('message').textContent = get('announce').textContent = '';
    get('message').dataset.variant = 'idle';
    get('success').hidden = get('retry').hidden = get('replay').hidden = true;
    get('again').hidden = key !== 'race' || !review;
    get('share').textContent = review ? (key === 'race' ? 'Copy the four-move challenge' : 'Copy the ' + links.find(link => link.hash === '#' + key).textContent + ' challenge') : 'Copy the test challenge';
    get('cart').hidden = !review || key !== 'trip';
    resetCart();
    get('debrief').hidden = !review;
    get('review-text').textContent = review ? reviewText(key) : '';
    for (const name of Object.keys(cases)) get(name + '-links').hidden = key !== name;
    get('next').textContent = predicting ? 'Round 2 of 2 · Pick the test →' :
      shopping ? 'Choose a test to catch it →' : !review ? 'Switch roles and catch it →' :
      key === 'race' ? 'Next case · Search →' : key === 'search' ? 'Next case · Mileage →' :
      key === 'trip' ? 'Next case · Orders →' : 'Play Parking →';
    showOrders();
    if (shopping) {
      questions = [];
      showShop();
    } else if (playing) {
      moves = '';
      drawParking();
    } else {
      if (review) runReview(); else runEdit();
      choices.forEach((button, i) => {
        button.textContent = review ? item.tests[i][0] : item.edits[i];
        button.setAttribute('aria-pressed','false');
      });
    }
    if (moveFocus) {
      get('title').focus({ preventScroll: true });
      get('title').scrollIntoView({ block: 'start', behavior: 'instant' });
    }
  }
  function route(moveFocus) {
    const hash = location.hash;
    reviewOrder = hash === '#review-race' && winning.includes(history.state?.order) ? history.state.order : '';
    key = Object.keys(cases).find(id => hash === '#' + id || hash === '#review-' + id) ||
      (!hash || hash === '#main' ? 'race' : 'search');
    review = hash === '#review-' + key;
    draw(moveFocus);
  }
  function go(hash) {
    const state = hash === '#review-orders' ? { pair: questions.join('-') } :
      hash === '#review-race' && winning.includes(moves) ? { order: moves } : null;
    history.pushState(state, '', hash);
    route(true);
  }
  choices.forEach((button, index) => button.addEventListener('click', () => {
    clearCopy();
    count(review ? 'review-start' : 'start', key);
    choices.forEach(other => other.setAttribute('aria-pressed', String(other === button)));
    const solved = review ? runReview(index) : runEdit(index);
    const message = get('message');
    message.dataset.variant = solved ? 'success' : 'error';
    message.textContent = (solved ? '' : 'Try again. ') +
      (review ? cases[key].tests[index][2] : cases[key].feedback[index]);
    get('success').hidden = !solved;
    if (review && key === 'trip') resetCart();
    get('replay').hidden = true;
    get('shop-fix').hidden = true;
    if (solved && key === 'orders') compareShop(cases.orders);
    if (solved && key === 'race') compare();
    if (solved) count(review ? 'finish' : 'break', key);
    const predicting = !review && key === 'trip';
    if (solved && review && key === 'trip') {
      revealCartResult(button, cart);
      return;
    }
    const end = solved ? get(review && (key !== 'race' || innerHeight < 640) ? 'next' : 'share') :
      predicting ? get('proof') : message;
    // Keep the explanation in view when the evidence and actions need more than one screen.
    if (predicting && end.getBoundingClientRect().bottom - message.getBoundingClientRect().top > innerHeight - 24) {
      message.scrollIntoView({ block: 'start', behavior: 'instant' });
      return;
    }
    if (end.getBoundingClientRect().bottom > innerHeight - 16) {
      end.scrollIntoView({ block: 'nearest', behavior: 'instant' });
    }
  }));
  get('next').addEventListener('click', () => {
    const next = { race: 'search', search: 'trip', trip: 'orders', orders: 'race' };
    const enterMileageReview = !review && key === 'trip';
    go(review ? '#' + next[key] : '#review-' + key);
    if (enterMileageReview) count('review-enter', 'trip');
  });
  get('retry-button').addEventListener('click', () => draw(true));
  get('again').addEventListener('click', () => go('#race'));
  get('restart').addEventListener('click', () => {
    if (location.hash === '#' + key) draw(true);
    else go('#' + key);
  });
  get('share').addEventListener('click', async () => {
    if (get('share').hasAttribute('aria-disabled')) return;
    clearCopy();
    const id = revision;
    const sharedKey = key;
    const playLink = review;
    const target = (playLink ? '#' : '#review-') + key;
    const url = new URL('/labs/still-green/' + target, location.origin).href;
    get('share').setAttribute('aria-disabled', 'true');
    try {
      await navigator.clipboard.writeText(url);
      count(playLink ? 'copy-play' : 'copy', sharedKey);
      if (id !== revision) return;
      get('copied').dataset.variant = 'success';
      let notice = 'Your teammate gets the symptom and three tests to choose from.';
      if (!playLink && key === 'orders') notice = 'They review a fresh example with the jacket first.';
      if (playLink) notice = key === 'race' ? 'They get a fresh parking spot and four moves.' :
        'They start at the first round with no answers shown.';
      get('copied').textContent = 'Copied. ' + notice;
      get('copied').scrollIntoView({ block: 'nearest', behavior: 'instant' });
    } catch {
      if (id !== revision) return;
      get('copied').dataset.variant = 'error';
      get('manual').hidden = false;
      get('link').value = url;
      get('link').focus();
      get('link').select();
      get('copied').textContent = 'Copy this link to challenge a teammate without revealing the answer.';
    } finally {
      if (id === revision) get('share').removeAttribute('aria-disabled');
    }
  });

  // Keep the active case in the address when keyboard users skip the header.
  document.querySelector('.skip-link').addEventListener('click', event => {
    if (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    event.preventDefault();
    const main = document.getElementById('main');
    main.tabIndex = -1;
    main.focus();
  });
  window.addEventListener('hashchange', () => {
    if (location.hash !== '#main') route(true);
  });
  count();
  route(false);
  if (review) count('review-open', key);
  get('nav').hidden = get('game').hidden = false;
  get('fallback').hidden = true;
})();
