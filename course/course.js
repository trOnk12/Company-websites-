// Course diagram player: plays each step-through diagram like a GIF.
// Progressive enhancement: without this script the steps still work with the Back / Next labels.
// Self-hosted, no dependencies.
(() => {
  'use strict';
  const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  document.documentElement.classList.add('js'); // moving parts only show when this script runs

  // Anonymous, cookie-free counts with GoatCounter (a 1×1 image request; no third-party script).
  // Events show how far people get: started, played a diagram, mastered puzzle N.
  // Only a named channel may leave the page. Never forward a referrer URL or search string.
  const source = (() => {
    const groups = {
      google:['google.com','google.pl'], github:['github.com'], linkedin:['linkedin.com','lnkd.in'],
      facebook:['facebook.com','fb.com'], messenger:['messenger.com'], reddit:['reddit.com'],
      youtube:['youtube.com','youtu.be'], chatgpt:['chatgpt.com'], whatsapp:['whatsapp.com'],
      own:['pachulski.dev']
    };
    const tag = new URLSearchParams(location.search).get('utm_source')?.toLowerCase();
    if (tag && Object.prototype.hasOwnProperty.call(groups,tag)) return tag;
    if (!document.referrer) return 'direct-or-unknown';
    try {
      const host = new URL(document.referrer).hostname;
      return Object.keys(groups).find(key=>groups[key].some(d=>host===d || host.endsWith('.'+d))) || 'other';
    } catch { return 'other'; }
  })();
  const count = (p, event, title) => {
    if (!/(^|\.)pachulski\.dev$/.test(location.hostname)) return; // never count local previews or tests
    if (navigator.globalPrivacyControl || navigator.doNotTrack === '1' || navigator.webdriver ||
        new URLSearchParams(location.search).get('analytics') === 'off') return;
    // A preference change in another tab also applies to an open lesson.
    try {
      if (window.localStorage.getItem('pachulski:analytics') === 'off') return;
    } catch { return; }
    const q = new URLSearchParams({ p, t: title || document.title, rnd: String(Math.random()).slice(2, 8) });
    q.set('r',source);
    if (window.screen?.width > 0) q.set('s',String(window.screen.width));
    if (event) q.set('e', 'true');
    const pixel = new Image();
    pixel.referrerPolicy = 'no-referrer';
    pixel.src = `https://tronk12.goatcounter.com/count?${q}`;
  };
  count(location.pathname);

  // ── Actors: SVG parts that move between steps ─────────────────────────────────
  // data-move="2:40,20 3:440,20" → at step 2 the part sits at (40,20), at step 3 it travels to (440,20).
  // data-pulse="3"               → the part bounces when step 3 arrives.
  const actors = (fig, step, animate) => {
    for (const el of fig.querySelectorAll('[data-move]')) {
      const stops = el.dataset.move.trim().split(/\s+/).map(t => { const [k, xy] = t.split(':'); const [x, y] = xy.split(',').map(Number); return { k: Number(k), x, y }; });
      const at = stops.filter(s => s.k <= step).pop() || stops[0];
      const to = `translate(${at.x}px, ${at.y}px)`;
      const from = el.style.transform || to;
      el.style.transform = to;
      if (animate && !reduce && from !== to) el.animate([{ transform: from }, { transform: to }], { duration: 950, easing: 'cubic-bezier(.45,.05,.25,1)' });
    }
    if (animate && !reduce) for (const el of fig.querySelectorAll(`[data-pulse~="${step}"]`)) {
      el.animate([{ transform: 'scale(1)' }, { transform: 'scale(1.12)' }, { transform: 'scale(1)' }], { duration: 650, easing: 'ease-out' });
    }
  };

  const read = k => { try { return JSON.parse(localStorage.getItem(k) || 'null'); } catch { return null; } };
  const write = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch {} };

  // A deliberately simplified model, independent of the graded questions.
  const trial = document.querySelector('[data-binder-trial]');
  if (trial) {
    const slider = trial.querySelector('input');
    const change = trial.querySelector('[data-change] button');
    const status = trial.querySelector('[role=status]');
    const capacity = Number(slider.max);
    const incoming = 400;
    const predictions = trial.querySelectorAll('[data-fit] button');
    function resetTrial() {
      const used = slider.valueAsNumber;
      const label = used + ' kB';
      slider.setAttribute('aria-valuetext', label);
      trial.querySelector('[data-used]').textContent = label;
      trial.querySelector('.binder-track span').style.width = (100 * used / capacity) + '%';
      change.textContent = used === 750 ? 'Reset to 500 kB' : 'Set other calls to 750 kB';
      for (const button of predictions) button.setAttribute('aria-pressed', 'false');
      status.dataset.variant = 'idle';
      status.textContent = '';
    }
    for (const button of predictions) button.addEventListener('click', () => {
      const used = slider.valueAsNumber;
      const free = capacity - used;
      const fits = incoming <= free;
      const right = fits === (button.parentElement.dataset.fit === 'yes');
      for (const choice of predictions) choice.setAttribute('aria-pressed', String(choice === button));
      const result = fits
        ? (free === incoming ? 'It fits exactly. No space remains.' : 'It fits with ' + (free - incoming) + ' kB to spare.')
        : 'It needs another ' + (incoming - free) + ' kB to fit.';
      status.dataset.variant = right ? 'success' : 'error';
      status.textContent = (right ? 'Right. ' : 'Not quite. ') + '1,000 − ' + used + ' = ' + free + ' kB free. ' + result;
    });
    slider.addEventListener('input', resetTrial);
    change.addEventListener('click', () => {
      slider.value = slider.value === '750' ? '500' : '750';
      resetTrial();
      status.textContent = 'Other calls now occupy ' + slider.value + ' kB. Predict again with the same 400 kB Parcel.';
    });
    resetTrial();
    trial.hidden = false;
  }

  // This optional reminder belongs to Android progress. Export and reset cover it too.
  const review = document.querySelector('[data-binder-review]');
  if (review) {
    const key = 'course:android:binder-review';
    const delay = 2 * 24 * 60 * 60 * 1000;
    const invite = review.dataset.binderReview === 'invite';
    const status = review.querySelector('[role=status]');
    const toggle = review.querySelector('[data-review-toggle] button');
    const due = () => {
      const value = read(key);
      return Number.isSafeInteger(value) && value > 0 && value <= 8640000000000000 ? value : null;
    };
    let wake;
    function refreshReview() {
      clearTimeout(wake);
      const time = due();
      const wait = time ? time - Date.now() : 0;
      if (wait > 0) wake = setTimeout(refreshReview, Math.min(wait, 2147483647));
      const hide = !invite && (!time || wait > 0);
      if (hide) {
        if (review.contains(document.activeElement)) {
          const heading = document.getElementById('next-heading');
          heading.tabIndex = -1;
          heading.focus();
        }
        review.querySelector('details').open = false;
      } else if (!invite) {
        document.querySelector('[data-review-confirmation]').textContent = '';
      }
      review.hidden = hide;
      if (toggle) toggle.textContent = time ? 'Cancel review' : 'Review in 2 days';
      status.textContent = !invite || !time ? '' : time <= Date.now() ? 'Ready in My progress.' :
        'Scheduled for ' + new Date(time).toLocaleString('en', {dateStyle:'medium',timeStyle:'short'}) + '.';
    }
    function saveReview(schedule) {
      const time = schedule ? Date.now() + delay : null;
      try {
        if (time) localStorage.setItem(key, JSON.stringify(time));
        else localStorage.removeItem(key);
      } catch {
        status.textContent = 'Browser storage is unavailable. Bookmark this lesson to revisit it.';
        return;
      }
      refreshReview();
      if (invite) {
        if (!time) status.textContent = 'Review cancelled.';
      } else {
        const note = document.querySelector('[data-review-confirmation]');
        note.textContent = time ? 'Next review in two days.' : 'Review finished.';
      }
    }
    toggle?.addEventListener('click', () => saveReview(!due()));
    review.querySelector('[data-repeat] button')?.addEventListener('click', () => saveReview(true));
    review.querySelector('[data-reviewed] button')?.addEventListener('click', () => saveReview(false));
    refreshReview();
    window.addEventListener('pageshow', refreshReview);
    window.addEventListener('storage', e => {
      if (e.key === key || e.key === null) refreshReview();
    });
    document.addEventListener('visibilitychange', () => { if (!document.hidden) refreshReview(); });
  }

  for (const fig of document.querySelectorAll('.stepper')) {
    const radios = [...fig.querySelectorAll(':scope > input[type=radio]')];
    const caps = [...fig.querySelectorAll('.caps > li')];
    if (radios.length < 2) continue;

    let timer = null;
    let playing = false;
    const prediction = fig.querySelector('.diagram-prediction');
    const choice = fig.querySelector('select[data-compare-step]');
    const course = fig.closest('[data-course]')?.dataset.course ||
      fig.closest('[data-practice-course]')?.dataset.practiceCourse;
    const key = prediction && course ? 'course:' + course + ':diagram:' + radios[0].name : null;
    const question = prediction?.querySelector('legend').textContent;
    const saved = key && read(key);
    const alternateActive = () => choice?.value === 'changed' && prediction?.hasAttribute('data-changed-reason');
    let answered = Boolean(saved && saved.question === question && saved.answered === true);
    if (saved && saved.question === question) {
      if (Number.isInteger(saved.step) && radios[saved.step]) radios[saved.step].checked = true;
      if (choice && Array.from(choice.options).some(o => o.value === saved.choice)) choice.value = saved.choice;
    }
    let touched = Boolean(prediction); // Prediction diagrams begin under the learner's control.

    const current = () => Math.max(0, radios.findIndex(r => r.checked));
    // Keep the first prediction visible for touch, keyboard and dot navigation.
    const pauseAt = prediction && fig.closest('[data-review-path]') ? caps.indexOf(prediction.closest('li')) : -1;
    const reachable = n => !answered && pauseAt >= 0 ? Math.min(n, pauseAt) : n;
    if (pauseAt >= 0) radios[reachable(current())].checked = true;
    const remember = () => {
      if (key && !playing) write(key, { question, step: current(), answered, choice: choice?.value });
    };
    const go = i => {
      const n = reachable((i + radios.length) % radios.length);
      radios[n].checked = true;
      remember();
      actors(fig, n + 1, true);
      fig.style.setProperty('--dwell', `${dwell(n)}ms`);
      fig.classList.remove('tick'); void fig.offsetWidth; fig.classList.add('tick'); // restart the progress bar
    };
    // Long captions stay longer, so people can read them.
    const dwell = i => Math.min(9000, 2200 + (caps[i]?.textContent.length || 0) * 35);

    // Player bar: play/pause plus a progress bar for the current step.
    const bar = document.createElement('div');
    bar.className = 'player';
    bar.innerHTML = '<button type="button" class="play" aria-pressed="false">▶ Play</button><span class="meter" aria-hidden="true"><span></span></span>';
    const stage = fig.querySelector('.stage');
    stage.after(bar);
    const btn = bar.querySelector('button');

    const schedule = () => {
      clearTimeout(timer);
      if (!playing) return;
      const i = current();
      if (prediction && caps[i].contains(prediction) && !answered) {
        setPlaying(false);
        return;
      }
      const last = i === radios.length - 1;
      timer = setTimeout(() => { go(i + 1); schedule(); }, dwell(i) + (last ? 1500 : 0));
    };
    const setPlaying = p => {
      playing = p;
      fig.classList.toggle('playing', p);
      btn.setAttribute('aria-pressed', String(p));
      btn.textContent = p ? '❚❚ Pause' : '▶ Play';
      if (p) go(current()); // restart the meter for the step on screen
      schedule();
    };
    btn.addEventListener('click', () => { touched = true; setPlaying(!playing); if (playing) count(`play ${location.pathname}`, true, 'Played a diagram'); });

    // Keep an overview on small screens. At full size the stage owns horizontal scrolling.
    const picture = stage.querySelector('svg');
    const hint = fig.querySelector('.diagram-scroll-hint');
    const zoom = document.createElement('button');
    zoom.type = 'button';
    zoom.className = 'linklike diagram-zoom';
    zoom.textContent = 'Enlarge diagram';
    stage.id = radios[0].name + '-picture';
    zoom.setAttribute('aria-controls', stage.id);
    bar.append(zoom);
    const setSize = large => {
      stage.classList.toggle('enlarged', large);
      zoom.textContent = large ? 'Fit diagram' : 'Enlarge diagram';
      if (large) {
        touched = true;
        setPlaying(false);
        stage.focus({ preventScroll: true });
        stage.scrollIntoView({ block: 'nearest' });
      } else {
        stage.scrollLeft = 0;
      }
    };
    const sizeControl = () => {
      const room = stage.clientWidth;
      const natural = picture.viewBox.baseVal.width;
      const hasPortrait = stage.querySelector('.phone-figure') && room < 540;
      zoom.hidden = room >= natural || (hasPortrait && room >= 260);
      if (zoom.hidden && stage.classList.contains('enlarged')) setSize(false);
    };
    stage.style.setProperty('--diagram-width', picture.viewBox.baseVal.width + 'px');
    if (hint) hint.textContent = 'Scroll sideways or use the arrow keys to inspect the diagram.';
    zoom.addEventListener('click', () => setSize(!stage.classList.contains('enlarged')));
    stage.addEventListener('keydown', event => {
      if (event.key === 'Escape' && stage.classList.contains('enlarged')) {
        setSize(false);
        zoom.focus();
      }
    });
    stage.classList.add('can-zoom');
    sizeControl();
    if ('ResizeObserver' in window) new ResizeObserver(sizeControl).observe(stage);

    // Keep the label/radio fallback for non-scripted pages. Keyboard activation
    // moves focus to the new caption instead of leaving it on a hidden step.
    for (const label of fig.querySelectorAll('.stepnav label')) {
      const radio = label.control;
      const button = document.createElement('button');
      button.type = 'button';
      button.className = label.className;
      button.textContent = label.textContent;
      button.addEventListener('click', event => {
        radio.click();
        if (event.detail === 0) {
          const caption = caps[current()];
          caption.tabIndex = -1;
          caption.focus();
        }
      });
      label.replaceWith(button);
    }

    let refreshPrediction;
    if (prediction) {
      const controls = prediction.querySelector('[data-prediction-controls]');
      const feedback = prediction.querySelector('[role="status"]');
      const reveal = prediction.closest('li').querySelector('.stepnav .next');
      controls.hidden = false;
      reveal.hidden = true;
      const show = document.createElement('button');
      show.type = 'button';
      show.className = 'button';
      show.textContent = 'Reveal next step';
      refreshPrediction = () => {
        show.hidden = !answered;
        const reason = alternateActive() ? prediction.dataset.changedReason : prediction.dataset.reason;
        feedback.textContent = answered ? reason : '';
      };
      refreshPrediction();
      reveal.after(show);
      show.addEventListener('click', () => {
        go(current() + 1);
        const caption = caps[current()];
        caption.tabIndex = -1;
        caption.focus({ preventScroll: true });
        // The tall prediction form collapses when the next caption appears.
        if (stage.getBoundingClientRect().top < 0 || caption.getBoundingClientRect().bottom > innerHeight) {
          fig.scrollIntoView({ block: fig.offsetHeight > innerHeight ? 'start' : 'center' });
        }
      });
      controls.addEventListener('click', event => {
        const button = event.target.closest('button');
        if (!button) return;
        setPlaying(false);
        answered = button.hasAttribute(alternateActive() ? 'data-changed-answer' : 'data-answer');
        refreshPrediction();
        if (!answered) feedback.textContent = alternateActive() ? prediction.dataset.changedHint : prediction.dataset.hint;
        remember();
      });
    }

    actors(fig, current() + 1, false);
    for (const r of radios) r.addEventListener('change', () => {
      if (current() !== reachable(current())) radios[reachable(current())].checked = true;
      actors(fig, current() + 1, true);
      remember();
    });
    // Any manual step change takes over from autoplay.
    for (const r of radios) r.addEventListener('change', () => {
      if (playing && fig.dataset.auto !== '1') { touched = true; setPlaying(false); }
    });
    fig.addEventListener('click', e => {
      if (e.target.closest('label, input[type=radio]')) { touched = true; setPlaying(false); }
    });

    if (choice) choice.addEventListener('change', () => {
      touched = true;
      setPlaying(false);
      const target = Math.max(current(), Number(choice.dataset.compareStep) - 1);
      const checkpoint = caps.indexOf(prediction?.closest('li'));
      if (prediction?.hasAttribute('data-changed-reason')) {
        answered = false;
        refreshPrediction();
        go(checkpoint);
        return;
      }
      go(!answered && current() <= checkpoint ? Math.min(target, checkpoint) : target);
    });

    // Arrow keys when the diagram has focus, swipes on phones.
    fig.tabIndex = -1;
    fig.addEventListener('keydown', e => {
      if (e.target.closest('button, select, input, .stage')) return;
      if (e.key === 'ArrowRight' || e.key === 'ArrowLeft') {
        e.preventDefault(); touched = true; setPlaying(false);
        go(current() + (e.key === 'ArrowRight' ? 1 : -1));
      }
    });
    let x0 = null;
    fig.addEventListener('touchstart', e => { const st = e.target.closest('.stage'); x0 = e.target.closest('select') || (st && st.scrollWidth > st.clientWidth) ? null : e.touches[0].clientX; }, { passive: true }); // a wide diagram on a phone scrolls instead
    fig.addEventListener('touchend', e => {
      if (x0 === null) return;
      const dx = e.changedTouches[0].clientX - x0; x0 = null;
      if (Math.abs(dx) > 40) { touched = true; setPlaying(false); go(current() + (dx < 0 ? 1 : -1)); }
    });

    // Autoplay while on screen, like a GIF, unless the reader asked for less motion or took over.
    if (!reduce && 'IntersectionObserver' in window) {
      new IntersectionObserver(([entry]) => {
        if (touched) return;
        if (entry.isIntersecting && !playing) setPlaying(true);
        else if (!entry.isIntersecting && playing) setPlaying(false);
      }, { threshold: 0.6 }).observe(fig);
    }
  }

  // ── Mastery: answer every question correctly to unlock the next puzzle ──────────
  // Progress is saved by puzzle slug (course:<id>:done), so it survives new puzzles being inserted; callers still
  // work with puzzle numbers in the current order. Progress saved by number (course:<id>:mastered) is migrated once,
  // through the course's old order when it has since been renumbered.
  const IDX = window.COURSE_INDEX || { cur: {}, legacy: {} };
  const slugs = c => IDX.cur[c] || [];
  const done = c => {
    const have = read(`course:${c}:done`);
    if (Array.isArray(have)) return have;
    const old = read(`course:${c}:mastered`) || [], order = IDX.legacy[c] || slugs(c);
    const migrated = [...new Set(old.map(n => order[n]).filter(Boolean))];
    if (slugs(c).length) write(`course:${c}:done`, migrated);
    return migrated;
  };
  const store = {
    get(course) { const s = slugs(course); return done(course).map(x => s.indexOf(x)).filter(i => i >= 0); },
    add(course, n) { const slug = slugs(course)[n]; if (!slug) return; const d = new Set(done(course)); d.add(slug); write(`course:${course}:done`, [...d]); },
    clear(course) {
      try {
        const prefix = `course:${course}:`;
        for (const key of Object.keys(localStorage)) if (key.startsWith(prefix)) localStorage.removeItem(key);
      } catch {}
    },
    // Questions you first answered wrong: your weak spots, for the tutor prompt. Only in this browser.
    missed(course) {
      const s = slugs(course), order = IDX.legacy[course] || s;
      return (read(`course:${course}:missed`) || []).map(m => ({ n: s.indexOf(m.s || order[m.n]), q: m.q })).filter(m => m.n >= 0);
    },
    miss(course, n, q) {
      const slug = slugs(course)[n]; if (!slug) return;
      const s = slugs(course), order = IDX.legacy[course] || s;
      const m = (read(`course:${course}:missed`) || []).map(x => ({ s: x.s || order[x.n], q: x.q })).filter(x => !(x.s === slug && x.q === q));
      m.push({ s: slug, q });
      write(`course:${course}:missed`, m.slice(-30));
    },
  };

  function unfinishedVisit(course, passed) {
    const index = slugs(course).indexOf(read(`course:${course}:last`));
    return passed.has(index) ? -1 : index;
  }

  // Keys identify exercises by name, independently of chapter and lesson positions.
  const practiceKey = (course, item) => `course:${course}:practice:${item}`;
  function practiceState(course, have) {
    const items = IDX.practice?.[course] || [];
    const checked = new Set(items.filter(item => read(practiceKey(course, item.id)) === true).map(item => item.id));
    const lastId = read(`course:${course}:last`);
    const last = items.find(item => item.id === lastId);
    const remaining = items.filter(item => !checked.has(item.id));
    // A chapter opened from the collection is a queue. A targeted exercise is
    // a detour from a puzzle. Resume unfinished work in either case, but never
    // advance to an unrelated exercise while the learner is following lessons.
    const collection = last && (read(`course:${course}:collection`) === last.id ||
      (last.after === undefined && last.id !== 'final-project'));
    const passedPuzzle = slugs(course).indexOf(lastId);
    const followUp = have.has(passedPuzzle) && remaining.find(item => item.after === passedPuzzle);
    let resume = null;
    if (last && !checked.has(last.id)) resume = last;
    else if (collection) resume = items.slice(items.indexOf(last) + 1).find(item => !checked.has(item.id)) || remaining[0];
    else if (have.size === slugs(course).length) {
      const finalPractice = remaining.find(item => item.after === slugs(course).length - 1);
      const project = remaining.find(item => item.id === 'final-project');
      resume = course === 'android' && project ? project : finalPractice || remaining[0];
    } else if (followUp) resume = followUp;
    const started = have.size > 0 || checked.size > 0 || !!last || unfinishedVisit(course, have) >= 0;
    return { items, checked, resume, started, complete: have.size === slugs(course).length && !remaining.length };
  }
  function practiceLabel(state) {
    const exercises = state.items.filter(item => item.id !== 'final-project');
    const completed = exercises.filter(item => state.checked.has(item.id)).length;
    const project = state.checked.has('final-project') ? 'project self-checked' : 'project pending';
    return exercises.length ? `${completed}/${exercises.length} exercises self-checked · ${project}` : project;
  }

  for (const entry of document.querySelectorAll('.outline-task[data-activity]')) {
    const course = entry.closest('[data-course]').dataset.course;
    if (read(practiceKey(course, entry.dataset.activity)) === true) {
      entry.querySelector('[data-self-check]').textContent = 'Self-checked';
      const link = entry.querySelector('a');
      if (link.classList.contains('primary')) {
        link.classList.remove('primary');
        link.dataset.variant = 'secondary';
      }
    }
  }

  const practicePage = document.querySelector('[data-practice-course]');
  if (practicePage) {
    const course = practicePage.dataset.practiceCourse;
    const controls = [...practicePage.querySelectorAll('[data-practice-item]')];
    const headings = [...practicePage.querySelectorAll('[data-practice-heading]')];
    const picker = practicePage.querySelector('.exercise-header details');
    const lastKey = `course:${course}:last`;
    const collectionKey = `course:${course}:collection`;
    const target = headings.find(h => '#' + h.id === location.hash);
    const passed = new Set(store.get(course));
    const state = practiceState(course, passed);
    const current = state.items.find(item => item.id === target?.dataset.practiceHeading);
    const previous = read(collectionKey);
    const inCollection = headings.length > 0 && (current?.after === undefined ||
      (previous && previous === read(lastKey) && (current.id === previous || current.id === state.resume?.id)));
    const visit = id => {
      write(lastKey, id);
      write(collectionKey, inCollection ? id : null);
    };
    for (const actions of practicePage.querySelectorAll('.practice-return')) {
      const onward = actions.querySelector('a.primary');
      if (inCollection && practicePage.hasAttribute('data-review-path')) {
        // A reader arriving from the article has three more exercises in this chapter.
        actions.hidden = true;
      } else if (inCollection) {
        onward.classList.remove('primary');
        onward.dataset.variant = 'secondary';
      }
      else if (!passed.has(Number(actions.dataset.after))) {
        const back = actions.querySelector('a.text-action');
        onward.href = back.getAttribute('href').split('#')[0] + '#check-yourself';
        onward.textContent = `Finish puzzle ${actions.dataset.after} →`;
        back.hidden = true;
      }
      if (picker && !inCollection) {
        const next = actions.closest('[data-coached]').querySelector('.exercise-nav .primary');
        next.classList.remove('primary');
        next.dataset.variant = 'secondary';
      }
    }
    function refresh() {
      controls.forEach(input => { input.checked = read(practiceKey(course, input.dataset.practiceItem)) === true; });
      for (const label of practicePage.querySelectorAll('[data-practice-nav]')) {
        label.textContent = read(practiceKey(course, label.dataset.practiceNav)) === true ? ' · Self-checked' : '';
      }
      const reviewed = controls.filter(input => input.checked).length;
      practicePage.querySelector('[data-practice-status]').textContent = picker
        ? `${reviewed} of ${controls.length} self-checked` : headings.length
        ? `${reviewed} of ${controls.length} exercises self-checked`
        : reviewed ? 'Project self-checked' : 'Project pending self-check';
    }
    refresh();
    for (const input of controls) {
      input.closest('label').hidden = false;
      input.addEventListener('change', () => {
        write(practiceKey(course, input.dataset.practiceItem), input.checked);
        visit(input.dataset.practiceItem);
        if (input.checked && input.closest('[data-coached]')) {
          count(`practice self-check ${course} ${input.dataset.practiceItem}`, true, 'Practice exercise self-check');
        }
        refresh();
      });
    }
    for (const section of practicePage.querySelectorAll('[data-coached]')) {
      const lesson = section.querySelector('[data-practice-heading]').dataset.practiceHeading;
      for (const detail of section.querySelectorAll('details')) {
        function firstReveal() {
          if (!detail.open) return;
          detail.removeEventListener('toggle', firstReveal);
          const label = detail.querySelector('summary').textContent;
          count(`practice reveal ${course} ${lesson} ${label}`, true, 'Viewed practice guidance');
        }
        detail.addEventListener('toggle', firstReveal);
      }
    }
    const currentHeading = () => headings.find(h => '#' + h.id === location.hash);
    const saved = headings.find(h => h.dataset.practiceHeading === read(lastKey));
    if (!headings.length) visit('final-project');
    else if (picker) {
      // Capture the initial selection once so Back to the chapter root recovers it.
      // Only a deliberate change of exercise advances the reading bookmark.
      const first = currentHeading() || saved || headings[0];
      const position = picker.querySelector('[data-exercise-position]');
      const links = [...picker.querySelectorAll('ol a')];
      const show = (heading, focus) => {
        for (const [i, h] of headings.entries()) {
          h.closest('[data-coached]').hidden = h !== heading;
          if (h === heading) links[i].setAttribute('aria-current', 'step');
          else links[i].removeAttribute('aria-current');
        }
        position.textContent = `Exercise ${headings.indexOf(heading) + 1} of ${headings.length}`;
        picker.open = false;
        visit(heading.dataset.practiceHeading);
        if (focus) {
          heading.tabIndex = -1;
          heading.focus({preventScroll: true});
          practicePage.scrollIntoView({block: 'start', behavior: 'instant'});
        }
      };
      show(first, false);
      window.addEventListener('hashchange', () => {
        const heading = location.hash ? currentHeading() : first;
        if (heading) show(heading, true);
      });
      picker.addEventListener('click', event => {
        const link = event.target.closest('a');
        if (link?.hash && link.hash === location.hash && currentHeading() &&
            !event.ctrlKey && !event.metaKey && !event.shiftKey && !event.altKey) {
          event.preventDefault();
          show(currentHeading(), true);
        }
      });
    }
    else {
      const first = currentHeading() || saved || headings[0];
      visit(first.dataset.practiceHeading);
      if (!location.hash && saved) saved.scrollIntoView();
      window.addEventListener('hashchange', () => {
        const heading = currentHeading();
        if (heading) visit(heading.dataset.practiceHeading);
      });
      // Reading by scrolling also sets a bookmark. Avoid moving it during link navigation or a page reload.
      let scrolling = false;
      const bookmark = () => {
        scrolling = false;
        const heading = headings.filter(h => h.getBoundingClientRect().top <= innerHeight * 0.4).pop();
        if (heading) visit(heading.dataset.practiceHeading);
      };
      practicePage.addEventListener('focusin', e => {
        const heading = e.target.closest('section')?.querySelector('[data-practice-heading]');
        if (heading) visit(heading.dataset.practiceHeading);
      });
      let userScrolled = false;
      const startScrolling = () => { userScrolled = true; };
      window.addEventListener('wheel', startScrolling, { passive: true, once: true });
      window.addEventListener('touchmove', startScrolling, { passive: true, once: true });
      window.addEventListener('keydown', e => {
        if (['PageUp', 'PageDown', 'Home', 'End', 'ArrowUp', 'ArrowDown', ' '].includes(e.key)) startScrolling();
      });
      window.addEventListener('scroll', () => {
        if (userScrolled && !scrolling) { scrolling = true; requestAnimationFrame(bookmark); }
      }, { passive: true });
    }
    window.addEventListener('storage', refresh);
  }

  const puzzle = document.querySelector('article.puzzle[data-course]');
  if (puzzle) {
    const course = puzzle.dataset.course;
    const n = Number(puzzle.dataset.n);
    write(`course:${course}:collection`, null);
    if (!store.get(course).includes(n)) write(`course:${course}:last`, slugs(course)[n]);
    const quizzes = [...puzzle.querySelectorAll('fieldset.quiz')];
    const next = puzzle.querySelector('.next-puzzle a');
    const onwardLabel = next?.textContent;
    const msg = puzzle.querySelector('.gate-msg');
    const action = text => {
      const button = puzzle.querySelector('template[data-lesson-action]').content.firstElementChild.cloneNode(true);
      button.textContent = text;
      return button;
    };
    const focusQuestion = q => {
      const input = q.querySelector('input:checked') || q.querySelector('input');
      input.focus({ preventScroll: true });
      q.scrollIntoView({ block: q.offsetHeight > innerHeight ? 'start' : 'center' });
    };

    // The static label selects the step without JS. Enhance it with a keyboard round trip.
    quizzes.forEach((q, index) => {
      for (const label of q.querySelectorAll('label.show-me')) {
        const radio = label.control;
        const fig = radio?.closest('.stepper');
        if (!fig) continue;
        const show = action(label.textContent);
        show.classList.add('show-me');
        show.dataset.step = radio.id;
        show.addEventListener('click', () => {
          puzzle.querySelector('.quiz-return')?.remove();
          const back = action(`Back to question ${index + 1} ↓`);
          back.classList.add('quiz-return');
          back.addEventListener('click', () => {
            back.remove();
            focusQuestion(q);
          });
          fig.querySelector(':scope > input:last-of-type').after(back);
          radio.click();
          radio.focus({ preventScroll: true });
          fig.scrollIntoView({ block: fig.offsetHeight > innerHeight ? 'start' : 'center' });
        });
        label.replaceWith(show);
      }
    });

    const review = action('');
    review.classList.add('review-question');
    puzzle.querySelector('.pager').append(review);
    const exercises = [...puzzle.querySelectorAll('.lesson-practice [data-activity]')];
    const project = puzzle.querySelector('.finish a.button');
    const projectFirst = !!puzzle.querySelector('.finish + .lesson-practice');
    const setPrimary = (link, primary) => {
      link.classList.toggle('primary', primary);
      link.dataset.variant = primary ? 'primary' : 'secondary';
    };
    setPrimary(review, true);
    const mastered = () => store.get(course).includes(n);
    const solved = q => !!q.querySelector('input[data-ok]:checked');

    const update = () => {
      quizzes.forEach(q => q.classList.toggle('solved', solved(q)));
      const done = quizzes.length > 0 && quizzes.every(solved);
      if (done && !mastered()) { store.add(course, n); count(`mastered ${course} ${n}`, true, `Mastered puzzle ${n}`); nudge(); }
      const open = done || mastered();
      if (open) puzzle.querySelector('.progress a[aria-current="page"]')?.classList.add('done');
      const pending = quizzes.filter(q => !solved(q));
      review.hidden = open;
      if (!open) review.textContent = `Go to question ${quizzes.indexOf(pending[0]) + 1} ↑`;
      if (msg) {
        msg.hidden = open;
        const left = pending.length === quizzes.length ? `all ${pending.length} questions`
          : pending.length === 1 ? 'one more question' : `${pending.length} more questions`;
        msg.textContent = open ? '' : `Answer ${left} correctly to ${next ? 'unlock the next puzzle' : 'mark this puzzle as passed'}.`;
      }

      // Keep practice optional. After a self-check, promote the next unfinished action.
      let first;
      for (const entry of exercises) {
        const checked = read(practiceKey(course, entry.dataset.activity)) === true;
        entry.querySelector('[data-self-check]').textContent = checked ? 'Self-checked' : '';
        if (!checked && !projectFirst && !first) first = entry;
        const link = entry.querySelector('a');
        if (link.classList.contains('button') || entry === first) {
          link.classList.remove('text-action');
          link.classList.add('button');
          setPrimary(link, open && entry === first);
        }
      }
      if (project) setPrimary(project, open && !first);
      if (next) {
        next.hidden = !open;
        next.setAttribute('aria-disabled', String(!open));
        setPrimary(next, !first);
        next.textContent = first ? `Skip practice for now · Puzzle ${n + 1} →` : onwardLabel;
      }
    };
    // A gentle coffee reminder: only right after a puzzle is mastered, at most once a month.
    const nudge = () => {
      const url = puzzle.dataset.support;
      if (!url) return;
      try { if (Date.now() - Number(localStorage.getItem('course:nudged') || 0) < 30 * 864e5) return; localStorage.setItem('course:nudged', String(Date.now())); } catch { return; }
      const card = document.createElement('aside');
      card.className = 'nudge';
      card.setAttribute('aria-label', 'Support this course');
      card.innerHTML = `<p><b>Nice, puzzle mastered.</b> This course is free for everyone. If it's helping, a coffee keeps the next module coming.</p>
<p class="actions"><a class="button primary" href="${url}" rel="noopener">☕ Buy me a coffee</a><button type="button" class="button">Not now</button></p>`;
      card.querySelector('button').addEventListener('click', () => card.remove());
      card.querySelector('a').addEventListener('click', () => count(`coffee ${location.pathname}`, true, 'Clicked buy me a coffee'));
      document.body.append(card);
    };
    quizzes.forEach(q => q.addEventListener('change', update));
    // Which wrong answers do real learners pick? Count each wrong choice once per question per visit
    // (anonymous: puzzle, question and the option's first words, nothing about the person).
    const counted = new Set();
    quizzes.forEach((q, qi) => q.addEventListener('change', e => {
      const input = e.target;
      if (!input.matches('input[type=radio]') || input.hasAttribute('data-ok')) return;
      const key = `${qi}:${input.id}`;
      if (counted.has(key)) return;
      counted.add(key);
      const label = (q.querySelector(`label[for="${input.id}"]`)?.textContent || '').trim().slice(0, 60);
      store.miss(course, n, (q.querySelector('legend')?.textContent || '').trim());
      count(`wrong ${course} ${n} q${qi + 1}: ${label}`, true, `Wrong answer, puzzle ${n} question ${qi + 1}`);
    }));
    review.addEventListener('click', () => {
      const target = quizzes.find(q => !solved(q));
      if (target) focusQuestion(target);
    });
    update();
    window.addEventListener('pageshow', event => { if (event.persisted) update(); });
    window.addEventListener('storage', event => {
      if (event.key?.startsWith(practiceKey(course, ''))) update();
    });

    const passed = new Set(store.get(course));
    const missing = [...puzzle.querySelectorAll('.builds-on li[data-block]')]
      .filter(li => !passed.has(Number(li.dataset.block)));
    if (!passed.has(n) && missing.length) {
      const panel = missing[0].closest('.builds-on');
      panel.querySelector('summary span').textContent = `Building blocks to review (${missing.length})`;
      missing[0].querySelector('details').open = true;
    }

    // Mark the building blocks you've already passed.
    for (const li of puzzle.querySelectorAll('.builds-on li[data-block]')) if (passed.has(Number(li.dataset.block))) li.classList.add('done');
    for (const [i, a] of [...puzzle.querySelectorAll('.progress a')].entries()) {
      if (passed.has(i)) a.classList.add('done');
    }

    // Mark mastered puzzles in the progress bar.
    const have = store.get(course);
    puzzle.querySelectorAll('.progress a').forEach((a, i) => { if (have.includes(i)) a.classList.add('done'); });
  }

  // ── Module check: a right answer marks that puzzle passed ──
  const mc = document.querySelector('article.module-check[data-course]');
  if (mc) {
    const course = mc.dataset.course;
    const qs = [...mc.querySelectorAll('fieldset.quiz[data-n]')];
    const out = mc.querySelector('.check-result');
    const tally = () => {
      const right = qs.filter(q => q.querySelector('input[data-ok]:checked'));
      const wrong = qs.filter(q => q.querySelector('input:checked:not([data-ok])'));
      right.forEach(q => store.add(course, Number(q.dataset.n)));
      if (out && right.length + wrong.length === qs.length) {
        out.textContent = wrong.length ? `${right.length} of ${qs.length} right. Start with puzzle ${Math.min(...wrong.map(q => Number(q.dataset.n)))}.` : `All ${qs.length} right: this module is marked as passed.`;
        count(`check ${course} ${location.pathname.split('/').pop()}: ${right.length}/${qs.length}`, true, 'Took a module check');
      }
    };
    qs.forEach(q => q.addEventListener('change', tally));
  }

  // Opening a shared link to an optional section makes that section visible.
  const openLinkedDetail = () => {
    const detail = document.getElementById(location.hash.slice(1));
    if (detail?.matches('details')) detail.open = true;
  };
  openLinkedDetail();
  window.addEventListener('hashchange', openLinkedDetail);

  const search = document.querySelector('#puzzle-search');
  if (search) {
    const panel = search.closest('section');
    const directory = document.querySelector('.catalog-exercises details');
    const list = panel.querySelector('ul');
    const more = panel.querySelector('details');
    const status = panel.querySelector('[role="status"]');
    const limit = 8;
    // Keep short terms whole. BLE should not match “composable” or “table”.
    const words = text => text.toLowerCase().match(/[\p{L}\p{N}]+/gu) || [];
    const rows = [...list.children].map(row => {
      const { kind, tags, summary } = row.dataset;
      const title = words(row.querySelector('a').textContent);
      const keywords = words(tags);
      return {
        row, kind, title, scope: words(row.dataset.scope || ''),
        primary: kind === 'Lesson' ? title : title.concat(keywords),
        all: words([row.textContent, tags, summary].join(' ')),
      };
    });
    function filterResults() {
      const query = words(search.value);
      const labs = query.some(term => /^labs?$/.test(term));
      const exercises = !labs && query.some(term => /^exercises?$/.test(term));
      const terms = labs ? query.filter(term => !/^(?:practice|labs?)$/.test(term))
        : exercises ? query.filter(term => !/^(?:course|exercises?)$/.test(term)) : query;
      const matches = tokens => terms.every(term =>
        tokens.some(token => token === term || (term.length > 3 && token.startsWith(term))));
      // "Android exercises" means the exercises in that course, not every
      // chapter mentioning Android. Project-only courses still have an outline.
      const inCourse = tokens => terms.every(term => tokens.includes(term));
      const targeted = exercises && terms.length && rows.some(r => r.kind === 'Course' && inCourse(r.scope));
      // Course names and aliases lead, followed by titled or tagged matches.
      // A reference buried in a lesson summary should never outrank either.
      const ranked = [[], [], [], []];
      if (query.length) {
        for (const { row, kind, title, primary, all, scope } of rows) {
          if (labs) {
            if (kind !== 'Lab' || (!terms.length && !scope.length)) continue;
            if (scope.length && matches(scope)) { ranked[0].push(row); continue; }
          }
          if (exercises) {
            if (kind !== 'Exercise') continue;
            if (targeted) {
              if (inCourse(scope)) ranked[0].push(row);
              continue;
            }
          }
          if (matches(primary)) ranked[kind === 'Course' ? 0 : matches(title) ? 1 : 2].push(row);
          else if (matches(all)) ranked[3].push(row);
        }
        if (targeted && !ranked[0].length) {
          for (const entry of rows) {
            if (entry.kind === 'Course' && inCourse(entry.scope)) ranked[0].push(entry.row);
          }
        }
      }
      const results = ranked.flat();
      const count = results.length;
      list.replaceChildren(...results.slice(0, limit));
      list.hidden = !count;
      more.open = false;
      more.hidden = count <= limit;
      more.querySelector('ul').replaceChildren(...results.slice(limit));
      if (!more.hidden) {
        const extra = count - limit;
        more.querySelector('summary').textContent = `Show ${extra} more result${extra === 1 ? '' : 's'}`;
      }
      status.textContent = !query.length ? '' : targeted && results[0]?.dataset.kind === 'Course'
        ? 'Practise with the project in this course. Open the outline to get started.'
        : count
        ? `${count} result${count === 1 ? '' : 's'}`
        : 'No results. Try a different term or browse the courses below.';
      status.dataset.variant = count ? 'success' : 'idle';
    }
    // Keep searches in this history entry, out of URLs and persistent storage.
    function restoreSearch() {
      if (history.state?.catalogQuery != null) search.value = history.state.catalogQuery;
      filterResults();
      if (history.state?.catalogMore && !more.hidden) more.open = true;
      if (directory) directory.open = Boolean(history.state?.catalogExercises);
    }
    function rememberSearch(link = null) {
      history.replaceState({ ...history.state, catalogQuery: search.value, catalogMore: more.open,
        catalogExercises: directory?.open, catalogLink: link }, '');
    }
    const returnLink = history.state?.catalogLink;
    restoreSearch();
    panel.hidden = false;
    search.addEventListener('input', () => { filterResults(); rememberSearch(); });
    for (const section of [panel, directory].filter(Boolean)) {
      section.addEventListener('toggle', () => rememberSearch(), true);
      section.addEventListener('click', event => {
        const link = event.target.closest('a');
        if (link) rememberSearch(link.getAttribute('href'));
      });
    }
    window.addEventListener('pageshow', event => {
      if (!event.persisted) restoreSearch();
      const href = event.persisted ? history.state?.catalogLink : returnLink;
      if (!href) return;
      const link = [...document.querySelectorAll('.catalog-opening a')].find(a => a.getAttribute('href') === href);
      link?.focus({ preventScroll: true });
    });
  }

  // ── Course cards on the catalog: resume an unfinished course ──
  for (const card of document.querySelectorAll('[data-progress]')) {
    const course = card.dataset.progress;
    const have = new Set(store.get(course));
    const total = Number(card.dataset.total);
    const bar = card.querySelector('progress');
    const practice = practiceState(course, have);
    bar.max = total + practice.items.length;
    bar.value = have.size + practice.checked.size;
    const last = unfinishedVisit(course, have);
    if (!practice.started) continue;
    card.dataset.variant = 'started';
    const summary = card.querySelector('.mine');
    summary.textContent = `${practice.complete ? 'Complete · ' : ''}${have.size}/${total} puzzles passed · ${practiceLabel(practice)}`;
    summary.hidden = false;
    bar.hidden = false;
    const go = card.querySelector('[data-puzzles]');
    const puzzles = go.dataset.puzzles.split(' ');
    const next = last >= 0 ? last : puzzles.findIndex((_, i) => !have.has(i));
    go.textContent = practice.complete ? 'Review course' : 'Continue learning';
    go.setAttribute('aria-label', `${go.textContent}: ${card.querySelector('h3').textContent}`);
    go.hidden = false;
    if (practice.resume) go.href = `${course}/${practice.resume.href}`;
    else if (next !== -1) go.href = `${course}/${puzzles[next]}`;
  }

  // ── Overview: show progress and expand the module that contains the next puzzle ──
  const items = [...document.querySelectorAll('.modules li[data-course]')];
  if (items.length) {
    const course = items[0].dataset.course;
    const have = new Set(store.get(course));
    const last = unfinishedVisit(course, have);
    const practice = practiceState(course, have);
    const next = !practice.resume && (items.find(li => Number(li.dataset.n) === last && !have.has(last)) || items.find(li => !have.has(Number(li.dataset.n))));
    items.forEach(li => {
      const passed = have.has(Number(li.dataset.n));
      li.dataset.state = passed ? 'done' : li === next ? 'next' : 'upcoming';
      li.querySelector('.puzzle-state').textContent = passed ? 'Passed' : li === next && have.size ? 'Up next' : '';
    });
    const resume = document.querySelector(`[data-resume="${course}"]`);
    for (const label of document.querySelectorAll('[data-chapter-status]')) {
      const exercises = practice.items.filter(item => item.id.startsWith(label.dataset.chapterStatus + ':'));
      label.textContent = `${exercises.filter(item => practice.checked.has(item.id)).length}/${exercises.length} self-checked`;
    }
    const projectStatus = document.querySelector('[data-project-status]');
    if (projectStatus) projectStatus.textContent = practice.checked.has('final-project') ? 'Self-checked' : 'Pending self-check';
    const activity = practice.resume && items.flatMap(li => [...li.querySelectorAll('[data-activity]')])
      .find(entry => entry.dataset.activity === practice.resume.id);
    const upcoming = (activity || next)?.closest?.('.module-body');
    for (const link of document.querySelectorAll('.module-plan a')) {
      const body = document.getElementById(link.hash.slice(1));
      const module = body.closest('.course-module');
      if (body === upcoming) link.setAttribute('aria-current', 'step');
      if (upcoming) module.open = body === upcoming || location.hash === link.hash;
      link.addEventListener('click', () => { module.open = true; });
    }
    if (resume && practice.started) {
      if (practice.resume) {
        resume.textContent = `Continue: ${practice.resume.title}`;
        resume.href = practice.resume.href;
        if (activity) activity.querySelector('[data-self-check]').textContent = 'Up next';
      } else if (next) {
        const lesson = next.querySelector('a');
        resume.textContent = `Continue: ${lesson.textContent}`;
        resume.href = lesson.getAttribute('href');
      } else {
        resume.textContent = 'Review from the start';
      }
      const progress = document.createElement('p');
      progress.className = 'mastery';
      progress.innerHTML = `${have.size} of ${items.length} puzzles passed · ${practiceLabel(practice)} · <button type="button" class="linklike">Reset my progress</button>`;
      progress.querySelector('button').addEventListener('click', () => {
        if (window.confirm('Reset your saved progress for this course?')) { store.clear(course); location.reload(); }
      });
      resume.parentElement.after(progress);
    }
  }
  // ── Continue with Claude: a tutor prompt built from this course and your progress ──
  const tutorBtn = document.querySelector('[data-tutor]');
  const tutorData = document.getElementById('tutor-data');
  if (tutorBtn && tutorData) {
    const course = tutorBtn.dataset.tutor;
    const out = document.querySelector('.tutor-prompt');
    const status = document.querySelector('.tutor-status');
    tutorBtn.addEventListener('click', async () => {
      let d;
      try { d = JSON.parse(tutorData.textContent); } catch { return; }
      const have = new Set(store.get(course));
      const last = unfinishedVisit(course, have);
      const next = d.puzzles.find(p => p.n === last) || d.puzzles.find(p => !have.has(p.n));
      const practice = practiceState(course, have);
      const known = d.terms.filter(t => have.has(t.in));
      const missed = store.missed(course).filter(m => d.puzzles[m.n]);
      const lines = [
        `Be my tutor for "${d.title}", a free course I'm taking at ${d.url}. Stay with it until I say stop.`,
        '',
        'How to teach me:',
        '- Foundation first: one small idea at a time, each standing on one I already have. If I lack a block, teach that block first.',
        '- For each idea: a plain explanation, an everyday analogy, then one quick question. Wait for my answer before going on.',
        '- Define each new term on first use. If I ask why an explanation works, follow that mechanism down one layer and return to the original problem with the same example.',
        '- Ask me to predict an outcome after changing one condition, then explain the answer from the earlier puzzles.',
        "- Go under the hood: who does the work, on which thread or process, and why it's built that way.",
        "- If you're unsure of a fact, say so and point me to a primary source (official docs, the spec, the source code).",
        '',
        `The course, in order (✓ = I've passed it):`,
        ...d.puzzles.map(p => `${have.has(p.n) ? '✓' : '·'} ${p.n}. ${p.title}: ${p.takeaway}`),
        ...(d.chapters?.length ? ['', 'Practice chapters with worked examples and exercises:',
          ...d.chapters.map(ch => `- ${ch.title}: ${ch.lessons.join('; ')} — ${ch.url}`)] : []),
        ...(d.project ? [`${d.project.label || 'Final project'}: ${d.project.title} — ${d.project.url}`, `Self-assessed progress: ${practiceLabel(practice)}.`] : []),
        ...(d.upcoming.length ? ['', 'Not written yet (good places to go next):', ...d.upcoming.map(u => `- ${u}`)] : []),
        ...(d.assumes ? ['', `The course assumes I know: ${d.assumes}.`] : []),
        '',
        known.length ? 'Words I know from it:' : "I haven't passed a puzzle yet. Start from the stated prerequisites and check what I already know.",
        ...known.map(t => `- ${t.t}: ${t.def}`),
        ...(missed.length ? ['', 'Questions I got wrong at first (my weak spots):', ...missed.map(m => `- Puzzle ${m.n}: ${m.q}`)] : []),
        '',
        practice.resume
          ? `Where I am: next practice activity is "${practice.resume.title}". Work through its exercise and ask me to justify my answer.`
          : next ? `Where I am: next is puzzle ${next.n}, "${next.title}". Start with one question to check I really have the block it builds on${missed.length ? ', or one of my weak spots' : ''}. Then teach me what it covers, your way, and keep going.`
          : `I've passed every puzzle. ${missed.length ? 'Start by testing my weak spots. Then' : 'Start with one question on the hardest idea. Then'} take me through the published practice material and final project.`,
      ];
      const text = lines.join('\n');
      out.value = text;
      out.hidden = false;
      let copied = false;
      try { await navigator.clipboard.writeText(text); copied = true; } catch {}
      if (!copied) { out.focus(); out.select(); }
      status.textContent = copied
        ? `Copied (${have.size} of ${d.puzzles.length} puzzles passed${missed.length ? `, ${missed.length} weak spot${missed.length === 1 ? '' : 's'}` : ''}). Open Claude and paste it.`
        : 'Select the text below and copy it, then paste it into Claude.';
      count(`tutor ${course}`, true, 'Copied a tutor prompt');
    });
  }
  // ── Your learning: progress everywhere, what to learn next, weak spots, export/import ──
  const meData = document.getElementById('me-data');
  if (meData) {
    let courses = [];
    try { courses = JSON.parse(meData.textContent); } catch {}
    const passed = id => new Set(store.get(id));
    const el = (tag, cls, text) => { const e = document.createElement(tag); if (cls) e.className = cls; if (text !== undefined) e.textContent = text; return e; };
    const link = (href, text) => { const a = el('a', null, text); a.href = href; return a; };
    const byId = Object.fromEntries(courses.map(c => [c.id, c]));
    const done = c => practiceState(c.id, passed(c.id)).complete;

    // Where you are
    const where = document.querySelector('.me-courses');
    for (const c of courses) {
      const have = passed(c.id), li = el('li', 'me-course');
      li.append(link(`${c.id}/`, c.title));
      const practice = practiceState(c.id, have);
      const bar = el('progress');
      bar.max = c.puzzles.length + practice.items.length;
      bar.value = have.size + practice.checked.size;
      bar.setAttribute('aria-label', `${c.title}: ${bar.value} of ${bar.max} activities`);
      const progress = practice.started ? `${practice.complete ? 'Complete · ' : ''}${have.size} passed of ${c.puzzles.length} puzzles · ${practiceLabel(practice)}` : 'Not started';
      li.append(bar, el('span', 'small', progress));
      where.append(li);
    }

    // Learn next: the next puzzle whose building blocks you have, in courses you've started;
    // then courses whose prerequisite you've finished; then starting points.
    const next = [];
    for (const c of courses) {
      const have = passed(c.id);
      const last = unfinishedVisit(c.id, have);
      const practice = practiceState(c.id, have);
      if (practice.resume) {
        next.push({ c, p: practice.resume, why: 'Continue the practice work you self-check against the worked answers.' });
        continue;
      }
      const saved = c.puzzles.find(p => p.n === last);
      if (saved) {
        next.push({ c, p: saved, why: 'Continue the puzzle you last opened in this course.' });
        continue;
      }
      if (!practice.started || have.size === c.puzzles.length) continue;
      const ready = c.puzzles.find(p => !have.has(p.n) && p.blocks.every(b => have.has(b)));
      const p = ready || c.puzzles.find(p => !have.has(p.n));
      const why = !ready ? 'Start by checking the building blocks listed in this puzzle.'
        : p.blocks.length ? `You have its building blocks: ${p.blocks.map(b => c.puzzles[b].title).join(', ')}.` : `Next in ${c.title}.`;
      next.push({ c, p, why });
    }
    for (const c of courses) {
      if (next.some(item => item.c === c) || passed(c.id).size || !c.assumes || !byId[c.assumes] || !done(byId[c.assumes])) continue;
      next.push({ c, p: c.puzzles[0], why: `It builds on ${byId[c.assumes].title}, which you've finished.` });
    }
    if (!next.length) for (const id of ['android', 'sysdesign', 'security']) if (byId[id] && !passed(id).size) next.push({ c: byId[id], p: byId[id].puzzles[0], why: 'A course that starts from zero.' });
    const ol = document.querySelector('.me-next'); ol.textContent = '';
    for (const { c, p, why } of next.slice(0, 4)) {
      const li = el('li', 'me-suggestion');
      li.append(link(`${c.id}/${p.href || p.slug}`, p.title), el('span', 'small me-course-name', ` · ${c.title}`), el('p', 'small', why));
      ol.append(li);
    }

    // Go back to: questions first answered wrong
    const weak = document.querySelector('.me-weak'); let any = false;
    for (const c of courses) for (const m of store.missed(c.id)) {
      const p = c.puzzles[m.n]; if (!p) continue; any = true;
      const li = el('li'); li.append(link(`${c.id}/${p.slug}`, m.q), el('span', 'small', ` · ${p.title}`)); weak.append(li);
    }
    if (!any) weak.append(el('li', 'small', 'Nothing yet: wrong answers you give in a quiz show up here.'));

    // Export / import
    const status = document.querySelector('.me-status');
    document.querySelector('[data-export]').addEventListener('click', () => {
      const dump = {};
      try { for (let i = 0; i < localStorage.length; i++) { const k = localStorage.key(i); if (/^course:/.test(k)) dump[k] = localStorage.getItem(k); } } catch {}
      const a = document.createElement('a');
      a.href = URL.createObjectURL(new Blob([JSON.stringify({ site: 'pachulski.dev', saved: new Date().toISOString(), progress: dump }, null, 1)], { type: 'application/json' }));
      a.download = 'pachulski-progress.json'; document.body.append(a); a.click(); a.remove();
      status.textContent = 'Saved. Load this file on your other device.';
      count('progress export', true, 'Saved progress to a file');
    });
    document.querySelector('[data-import]').addEventListener('change', async e => {
      const file = e.target.files[0]; if (!file) return;
      try {
        const d = JSON.parse(await file.text());
        const entries = Object.entries(d.progress || {}).filter(([k, v]) => /^course:[\w:-]+$/.test(k) && typeof v === 'string' && v.length < 20000);
        for (const [k, v] of entries) localStorage.setItem(k, v);
        status.textContent = `Loaded ${entries.length} saved items.`; setTimeout(() => location.reload(), 600);
      } catch { status.textContent = "That file isn't a progress file from this site."; }
    });
  }
})();
