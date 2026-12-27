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
  function mileage(edit) {
    const attempts = [{ request: 'a', trip: 'lake', kilometres: 7 }];
    if (edit !== 0) attempts.push({ request: 'b', trip: 'lake', kilometres: 7 });
    const rows = new Map();
    for (const attempt of attempts) {
      const key = edit === 2 ? attempt.request : attempt.trip;
      if (!rows.has(key)) rows.set(key, attempt.kilometres);
    }
    const lastReply = attempts.length === 1 ? 504 : edit === 1 ? 500 : 200;
    const km = [...rows.values()].reduce((sum, distance) => sum + distance, 0);
    return { checks: [attempts.length === 2, lastReply === 200], broken: km !== 7, km };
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

  const cases = {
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
      run: mileage,
      title: 'Make a 7 km drive count twice.',
      story: 'You tap Save once. The server stores 7 km, but the reply gets lost. Your phone retries with a new request ID and the same trip ID. Keep both tests green.',
      checks: ['Two attempts', 'Last reply is 200 OK'],
      edits: ['Turn off retries', 'Return an error on retry', 'Detect duplicates by request ID instead of trip ID'],
      feedback: [
        'The only attempt timed out. The phone never saw a success reply. Try keeping the retry.',
        'The retry returns an error. The test expects 200 OK, so it fails.',
        'Both tests pass. Requests A and B have different IDs, so the server stores two rows for one drive. The report now shows 14 km.'
      ],
      review: 'Can you catch the extra 7 km?',
      brief: 'One driver saved a 7 km trip. The phone sent it again after a timeout. The report now shows 14 km. Each drive has its own trip ID and should have one row in the report. All three examples end with 200 OK, a success reply.',
      fixtures: [
        { title: 'One trip saved once', intended: ['lake'], rows: ['lake'], status: 200 },
        { title: 'Two different 7 km trips', intended: ['lake', 'hill'], rows: ['lake', 'hill'], status: 200 },
        { title: 'One trip saved twice', intended: ['lake'], rows: ['lake', 'lake'], status: 200 }
      ],
      tests: [
        ['Expect one row for each intended trip ID', row => row.intended.length === row.rows.length &&
          row.intended.every(id => row.rows.includes(id)),
          'Caught it. A retry should leave one row for that trip. A second drive has its own ID and needs its own row even if it is also 7 km.'],
        ['Expect one row per driver', row => row.rows.length === 1,
          'False alarm. The same driver can make two real trips. A one-row limit would reject the second drive.'],
        ['Check the last reply for 200 OK', row => row.status === 200,
          'Missed it. A success reply cannot tell you whether the server saved one row or two.']
      ]
    }
  };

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

  let key, review, revision = 0;
  function clearCopy() {
    revision++;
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
    const item = cases[key];
    const state = item.run(index);
    get('km').textContent = (state.km || 7) + ' km';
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
    const item = cases[key];
    if (key === 'race' && review) Object.assign(item, reviewParking());
    for (const link of links) {
      if (link.hash === '#' + key) link.setAttribute('aria-current', 'true');
      else link.removeAttribute('aria-current');
    }
    get('phase').textContent = review ? 'Round 2 of 2 · Review the change' : playing ? 'Round 1 of 2 · Trigger the bug' : 'Round 1 of 2 · Introduce a bug';
    get('title').textContent = review ? item.review : item.title;
    get('story').textContent = review ? item.brief : item.story;
    get('prompt').textContent = review ? 'Choose one extra test' : 'Choose one change';
    get('builds').hidden = !review;
    get('checks').hidden = review;
    get('preview').hidden = review || playing;
    get('search').hidden = key !== 'search';
    get('receipt').hidden = key !== 'trip';
    get('parking').hidden = get('moves').hidden = !playing;
    get('choices').hidden = playing;
    get('message').textContent = get('announce').textContent = '';
    get('message').dataset.variant = 'idle';
    get('success').hidden = get('retry').hidden = get('replay').hidden = true;
    get('again').hidden = key !== 'race' || !review;
    get('share').hidden = review && key !== 'race';
    get('share').textContent = review ? 'Copy the four-move challenge' : 'Copy a challenge link for a teammate';
    get('debrief').hidden = !review;
    for (const name of Object.keys(cases)) get(name + '-links').hidden = key !== name;
    get('next').textContent = !review ? 'Switch roles and catch it →' :
      key === 'race' ? 'Next case · Search →' : key === 'search' ? 'Next case · Mileage →' : 'Play Parking →';
    showOrders();
    if (playing) {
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
    const state = hash === '#review-race' && winning.includes(moves) ? { order: moves } : null;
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
    get('replay').hidden = true;
    if (solved && key === 'race') compare();
    if (solved) count(review ? 'finish' : 'break', key);
    const end = solved ? get(review && (key !== 'race' || innerHeight < 640) ? 'next' : 'share') : message;
    if (end.getBoundingClientRect().bottom > innerHeight - 16) {
      end.scrollIntoView({ block: 'nearest', behavior: 'instant' });
    }
  }));
  get('next').addEventListener('click', () => {
    const next = { race: 'search', search: 'trip', trip: 'race' };
    go(review ? '#' + next[key] : '#review-' + key);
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
    const playLink = review && key === 'race';
    const target = playLink ? '#race' : '#review-' + key;
    const url = new URL('/labs/still-green/' + target, location.origin).href;
    get('share').setAttribute('aria-disabled', 'true');
    try {
      await navigator.clipboard.writeText(url);
      count(playLink ? 'copy-play' : 'copy', sharedKey);
      if (id !== revision) return;
      get('copied').dataset.variant = 'success';
      get('copied').textContent = playLink ? 'Copied. They get a fresh parking spot and four moves.' : 'Copied. Your teammate gets the symptom and three tests to choose from.';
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
