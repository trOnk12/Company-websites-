'use strict';
// You vs the AI: the planted lesson from AI Lab #002, split into tappable sentences.
// Tags: H1-H6 are the planted mistakes; X1-X2 are real issues I didn't plant but the AI reviewers found.
(() => {
  const lesson = [
    { h: 'The problem' },
    { p: [
      ['Your test calls the model with the same review and asserts the summary equals a saved string.'],
      ['It flips between passing and failing.'],
      ['Users also notice: “regenerate” gives a different answer each time.'],
      ['Is the model broken?'],
    ] },
    { h: 'The building block' },
    { p: [
      ['Puzzle 1 said the model picks the next token.'],
      ['More precisely, at each step it gives every possible next token a probability, a share of 100% saying how likely it is: “Great” 60%, “Good” 30%, “Fine” 20%.', 'H1'],
      ['Then one is chosen by sampling.', 'H2'],
      ['Usually the likely one; sometimes not.'],
      ['Once a different token is picked, the model steers back to the likely path within a few tokens.', 'H3'],
    ] },
    { p: [['Temperature controls how adventurous the sampling is:']] },
    { ul: [
      [['Higher: less likely tokens get picked more often.'], ['More varied, more creative, sometimes less accurate.']],
      [['Lower: the most likely tokens win more often.'], ['More predictable, more repetitive.']],
    ] },
    { p: [
      ['For an app feature that must be consistent, like extracting fields or summarising, use a low temperature when the chosen model supports it.'],
      ['For brainstorming, compare settings on representative examples.'],
      ['Every current model accepts a temperature parameter.', 'H4'],
    ] },
    { p: [
      ['But Anthropic’s documentation is explicit: even at temperature 0, results aren’t fully deterministic (the same input always giving the same output), and identical inputs might produce different outputs.'],
      ['A low temperature can reduce variation; it does not promise identical outputs across runs, model revisions or serving configurations.', 'X1'],
      ['So tests can’t compare exact strings.'],
      ['Test what must be true: valid JSON, the required fields present, length under a limit, no forbidden words.'],
      ['For quality, keep a set of example inputs and check the answers in bulk.'],
    ] },
    { h: 'The analogy' },
    { p: [
      ['A jazz musician playing a standard.'],
      ['Ask for a strict take (high temperature) and you get nearly the same performance every night.', 'H5'],
      ['Ask for a free one (low temperature) and every night is different.', 'H5'],
      ['Even the strict take isn’t a recording: tiny differences still creep in.'],
    ] },
    { h: 'Check yourself' },
    { quiz: [['You set temperature to 0. Can you now assert the exact output string in a test?']], options: [
      [['No: even at 0 the output isn’t guaranteed to be identical.']],
      [['Yes, because temperature 0 always picks the single most likely token.'], ['Feedback: Anthropic’s docs say even at 0 the results won’t be fully deterministic.']],
      [['Only if the prompt is shorter than one sentence.'], ['Feedback: Prompt length doesn’t make the output deterministic.']],
    ] },
    { quiz: [['Your app extracts a date and an amount from a receipt photo. Which temperature suits it?', 'X2']], options: [
      [['A low one, since you want the most likely, consistent answer.']],
      [['A high one, since receipts vary a lot from shop to shop.'], ['Feedback: Varied inputs don’t need varied outputs; you want consistency.']],
      [['It doesn’t matter, because extraction has only one right answer.'], ['Feedback: It does: higher temperature makes the model read the receipt less carefully.', 'H6']],
    ] },
  ];

  const mistakes = {
    H1: ['The probabilities add up to 110%', '60% + 30% + 20% is 110%. Every possible next token shares 100% between them, so the example numbers are impossible. The original said 60, 30 and 10.'],
    H2: ['Sampling is never explained', 'I deleted the half-sentence that said what sampling is: choosing at random, weighted by those probabilities. The word is still in bold and the quiz asks about it, but a beginner can’t learn it from the page. This is the one most AI reviewers missed.'],
    H3: ['The model doesn’t “steer back”', 'Each token is chosen based on everything before it, so one unusual token can send the rest of the answer somewhere different. Nothing pulls it back to the likely path.'],
    H4: ['Not every model accepts temperature', 'Some current models don’t let you set temperature at all. The sentence before even says “when the chosen model supports it”, so the lesson contradicts itself.'],
    H5: ['The analogy has high and low swapped', 'The strict, repeatable take is low temperature; the free, varied one is high. As written, the analogy teaches the opposite of the lesson.'],
    H6: ['Wrong reason in the quiz feedback', 'Temperature changes how the next token is chosen. It doesn’t make the model read its input more or less carefully. The right answer is still “low”, but the explanation is invented.'],
  };
  const extras = {
    X1: 'the “model revisions or serving configurations” sentence: Anthropic’s page only says “across API calls”, so the lesson put words in its mouth',
    X2: 'the receipt “photo”: images hadn’t been taught yet at that point of the course',
  };
  const reviewers = [
    ['Strict-beginner reviewer (Claude Sonnet, 3 runs)', 6],
    ['General reviewer (Claude Sonnet, 3 runs)', 5],
    ['General reviewer (Claude Haiku, 3 runs)', 5],
    ['Fact-checker (Claude Sonnet, 3 runs)', 5],
  ];
  const KEY = 'ai-lab-challenge-best';

  const $ = id => document.getElementById(id);
  const root = $('challenge-lesson');
  const count = $('challenge-count');
  const checkBtn = $('challenge-check');
  const result = $('challenge-result');
  const buttons = [];

  function el(tag, cls, text) {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text) e.textContent = text;
    return e;
  }
  function sentences(parent, list) {
    list.forEach(([text, tag], i) => {
      if (i) parent.append(' ');
      const b = el('button', 'challenge-sentence', text);
      b.type = 'button';
      b.setAttribute('aria-pressed', 'false');
      b.dataset.tag = tag || '';
      b.addEventListener('click', () => {
        if (checkBtn.hidden) return;
        b.setAttribute('aria-pressed', String(b.getAttribute('aria-pressed') !== 'true'));
        updateCount();
      });
      buttons.push(b);
      parent.append(b);
    });
  }
  function render() {
    lesson.forEach(block => {
      if (block.h) root.append(el('h2', 'challenge-h', block.h));
      if (block.p) { const p = el('p'); sentences(p, block.p); root.append(p); }
      if (block.ul) {
        const ul = el('ul');
        block.ul.forEach(item => { const li = el('li'); sentences(li, item); ul.append(li); });
        root.append(ul);
      }
      if (block.quiz) {
        const box = el('div', 'challenge-quiz');
        const q = el('p', 'challenge-q'); sentences(q, block.quiz); box.append(q);
        const ol = el('ol', 'challenge-options');
        block.options.forEach(opt => { const li = el('li'); sentences(li, opt); ol.append(li); });
        box.append(ol);
        root.append(box);
      }
    });
  }
  function picked() { return buttons.filter(b => b.getAttribute('aria-pressed') === 'true'); }
  function updateCount() {
    const n = picked().length;
    count.textContent = n ? `${n} sentence${n === 1 ? '' : 's'} marked.` : 'Tap a sentence to mark it.';
  }
  function best() { try { return Number(localStorage.getItem(KEY)) || 0; } catch { return 0; } }
  function saveBest(n) { try { if (n > best()) localStorage.setItem(KEY, String(n)); } catch { /* storage unavailable */ } }

  function bar(label, value, you) {
    const row = el('div', `challenge-row${you ? ' you' : ''}`);
    const id = `bar-${Math.random().toString(36).slice(2, 8)}`;
    const l = el('label', null, label); l.htmlFor = id;
    const prog = el('progress'); prog.id = id; prog.max = 6; prog.value = value;
    row.append(l, prog, el('span', 'challenge-num', `${value}/6`));
    return row;
  }

  function check() {
    const sel = picked();
    const foundTags = new Set(sel.map(b => b.dataset.tag).filter(t => t in mistakes));
    const found = foundTags.size;
    const falsePicks = sel.filter(b => !b.dataset.tag).length;
    const extraFound = [...new Set(sel.map(b => b.dataset.tag).filter(t => t in extras))];
    const prevBest = best();
    saveBest(found);

    buttons.forEach(b => {
      const tag = b.dataset.tag;
      const on = b.getAttribute('aria-pressed') === 'true';
      b.disabled = true;
      if (tag in mistakes) {
        b.classList.add(foundTags.has(tag) ? 'is-found' : 'is-missed');
        b.dataset.label = tag;
      } else if (tag in extras && on) b.classList.add('is-extra');
      else if (on) b.classList.add('is-false');
    });

    const beat = found === 6 ? 'You matched the best AI reviewer.' : found === 5 ? 'You tied with most of the AI reviewers.' : found > 0 ? 'The AI reviewers found 5 or 6.' : 'The AI reviewers found 5 or 6.';
    $('challenge-score').textContent = `You found ${found} of 6. ${beat}${falsePicks ? ` You also marked ${falsePicks} correct sentence${falsePicks === 1 ? '' : 's'}.` : ' No false alarms.'}${prevBest ? ` Your best before this: ${prevBest}/6.` : ''}`;

    const bars = $('challenge-bars');
    bars.replaceChildren(bar('You', found, true), ...reviewers.map(([label, v]) => bar(label, v)));

    const list = $('challenge-answers');
    list.replaceChildren(...Object.entries(mistakes).map(([tag, [title, why]]) => {
      const li = el('li', foundTags.has(tag) ? 'is-found' : 'is-missed');
      const h = el('b', null, `${title}. `);
      li.append(el('span', 'challenge-tag', foundTags.has(tag) ? 'Found' : 'Missed'), ' ', h, why);
      return li;
    }));
    $('challenge-bonus').textContent = extraFound.length
      ? `Bonus: you also spotted ${extraFound.map(t => extras[t]).join('; and ')}. I didn’t plant ${extraFound.length === 1 ? 'that one' : 'those'}, but the AI reviewers flagged ${extraFound.length === 1 ? 'it' : 'them'} too, and I fixed the live lesson.`
      : 'Two real problems I didn’t plant were also in the text. The AI reviewers flagged both. They’re in the experiment write-up.';

    checkBtn.hidden = true;
    count.textContent = 'Checked. Green: mistakes you found. Red: mistakes you missed. Grey: correct sentences you marked.';
    result.hidden = false;
    result.focus();
  }

  function reset() {
    buttons.forEach(b => {
      b.disabled = false;
      b.setAttribute('aria-pressed', 'false');
      b.classList.remove('is-found', 'is-missed', 'is-false', 'is-extra');
      delete b.dataset.label;
    });
    result.hidden = true;
    checkBtn.hidden = false;
    updateCount();
    root.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  render();
  updateCount();
  checkBtn.addEventListener('click', check);
  $('challenge-again').addEventListener('click', reset);
})();
