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
  const cases = {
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
  function draw(moveFocus) {
    clearCopy();
    const item = cases[key];
    for (const link of links) {
      if (link.hash === '#' + key) link.setAttribute('aria-current', 'true');
      else link.removeAttribute('aria-current');
    }
    get('phase').textContent = review ? 'Round 2 of 2 · Review the change' : 'Round 1 of 2 · Introduce a bug';
    get('title').textContent = review ? item.review : item.title;
    get('story').textContent = review ? item.brief : item.story;
    get('prompt').textContent = review ? 'Choose one extra test' : 'Choose one change';
    get('builds').hidden = !review;
    get('preview').hidden = get('checks').hidden = review;
    get('search').hidden = key !== 'search';
    get('receipt').hidden = key !== 'trip';
    if (review) runReview(); else runEdit();
    choices.forEach((button, i) => {
      button.textContent = review ? item.tests[i][0] : item.edits[i];
      button.setAttribute('aria-pressed','false');
    });
    get('message').textContent = '';
    get('message').dataset.variant = 'idle';
    get('success').hidden = true;
    get('share').hidden = review;
    get('debrief').hidden = !review;
    get('search-links').hidden = key !== 'search';
    get('trip-links').hidden = key !== 'trip';
    get('next').textContent = !review ? 'Switch roles and catch it →' :
      key === 'search' ? 'Next case · Mileage →' : 'Play Search →';
    if (moveFocus) {
      get('title').focus({ preventScroll: true });
      get('title').scrollIntoView({ block: 'start', behavior: 'instant' });
    }
  }
  function route(moveFocus) {
    const hash = location.hash;
    key = ['#trip', '#review-trip'].includes(hash) ? 'trip' : 'search';
    review = hash === '#review-' + key;
    draw(moveFocus);
  }
  function go(hash) {
    history.pushState(null, '', hash);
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
    if (solved) count(review ? 'finish' : 'break', key);
    const end = solved ? get(review ? 'next' : 'share') : message;
    if (end.getBoundingClientRect().bottom > innerHeight - 16) {
      end.scrollIntoView({ block: 'nearest', behavior: 'instant' });
    }
  }));
  get('next').addEventListener('click', () => go(!review ? '#review-' + key : key === 'search' ? '#trip' : '#search'));
  get('restart').addEventListener('click', () => {
    if (location.hash === '#' + key) draw(true);
    else go('#' + key);
  });
  get('share').addEventListener('click', async () => {
    if (get('share').hasAttribute('aria-disabled')) return;
    clearCopy();
    const id = revision;
    const sharedKey = key;
    const url = new URL('/labs/still-green/#review-' + key, location.origin).href;
    get('share').setAttribute('aria-disabled', 'true');
    try {
      await navigator.clipboard.writeText(url);
      count('copy', sharedKey);
      if (id !== revision) return;
      get('copied').dataset.variant = 'success';
      get('copied').textContent = 'Copied. Your teammate gets the symptom and three tests to choose from.';
      get('copied').scrollIntoView({ block: 'nearest', behavior: 'instant' });
    } catch {
      if (id !== revision) return;
      get('copied').dataset.variant = 'error';
      get('manual').hidden = false;
      get('link').value = url;
      get('link').focus();
      get('link').select();
      get('copied').textContent = 'Copy this link to challenge a teammate without revealing the change.';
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
