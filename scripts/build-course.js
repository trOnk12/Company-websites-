#!/usr/bin/env node
'use strict';

// Builds the course from _course/<course>/ into course/.
//
//   _course/android/course.json      title, intro, modules (puzzle file names), upcoming modules
//   _course/android/NN-slug.md        one puzzle: frontmatter + ## sections (same Markdown as the learning cards)
//   _course/android/diagrams/X.html   a step-through diagram: one <svg> plus <ol class="caps"> with one <li> per step
//
// In a puzzle, a fenced block ```diagram X``` inserts diagram X. SVG parts with class "step sN" appear from
// step N on; "step only-N" shows only at step N. Steps are hidden radio buttons, so it works without JavaScript.
//
//   node scripts/build-course.js           write the pages
//   node scripts/build-course.js --check   exit 1 if the pages are out of date (used by the tests)

const fs = require('fs');
const path = require('path');
const L = require('./build-learning');
const DS = require('./design-system');

const SRC = path.join(L.ROOT, '_course');
const OUT = path.join(L.ROOT, 'course');
const X = require('./export-course');
const binder = require('./binder-budget');
const REQUIRED = ['The problem', 'Check yourself', 'Sources'];

function fail(file, msg) { console.error(`${path.relative(L.ROOT, file)}: ${msg}`); process.exitCode = 1; }

const blocksOf = {};
const blocks = id => blocksOf[id] || (blocksOf[id] = require('./lint-course').blocks(id));

function loadChapters(dir) {
  const file = path.join(dir, 'topics.json');
  if (!fs.existsSync(file)) return [];
  const chapters = JSON.parse(fs.readFileSync(file, 'utf8'));
  if (!Array.isArray(chapters)) throw new Error(`${file}: expected a list of chapters`);
  const slugs = new Set();
  return chapters.map((chapter, i) => {
    if (typeof chapter.title !== 'string' || !chapter.title.trim() || !Array.isArray(chapter.lessons) || !chapter.lessons.length) {
      throw new Error(`${file}: chapter ${i + 1} needs a title and lessons`);
    }
    if (chapter.intro !== undefined && (typeof chapter.intro !== 'string' || !chapter.intro.trim())) {
      throw new Error(`${file}: ${chapter.title} needs a nonempty intro`);
    }
    const slug = 'chapter-' + sectionId(chapter.title);
    if (slugs.has(slug) || slug === 'chapter-') throw new Error(`${file}: invalid or duplicate chapter title ${chapter.title}`);
    slugs.add(slug);
    const lessonIds = new Set();
    const diagrams = new Set();
    for (const lesson of chapter.lessons) {
      for (const key of ['title', 'explanation', 'example', 'exercise', 'answer', 'source', 'sourceTitle']) {
        if (typeof lesson[key] !== 'string' || !lesson[key].trim()) throw new Error(`${file}: ${chapter.title} needs a nonempty ${key}`);
      }
      if (lesson.kotlin !== undefined && (typeof lesson.kotlin !== 'string' || !lesson.kotlin.trim())) {
        throw new Error(`${file}: ${lesson.title} needs a nonempty Kotlin solution`);
      }
      if (lesson.sql !== undefined && (typeof lesson.sql !== 'string' || !lesson.sql.trim())) {
        throw new Error(`${file}: ${lesson.title} needs a nonempty SQL example`);
      }
      if (lesson.hints !== undefined && (!Array.isArray(lesson.hints) || lesson.hints.length === 0 ||
          lesson.hints.some(hint => typeof hint !== 'string' || !hint.trim()))) {
        throw new Error(`${file}: ${lesson.title} needs nonempty hints`);
      }
      if (lesson.diagram !== undefined) {
        const name = lesson.diagram;
        if (typeof name !== 'string' || !/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(name) ||
            diagrams.has(name) || !lesson.prediction) {
          throw new Error(`${file}: invalid or duplicate practice diagram for ${lesson.title}`);
        }
        diagrams.add(name);
      }
      lesson.queries = preparedQueries(lesson, file);
      if (lesson.transfer !== undefined && (!lesson.transfer ||
          ['prompt', 'answer'].some(key => typeof lesson.transfer[key] !== 'string' || !lesson.transfer[key].trim()))) {
        throw new Error(`${file}: ${lesson.title} needs a transfer prompt and answer`);
      }
      // A corrected heading must still resolve to the original browser and backup ID.
      if (lesson.progressSlug !== undefined && (typeof lesson.progressSlug !== 'string' ||
          !/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(lesson.progressSlug))) {
        throw new Error(`${file}: invalid progress slug for ${lesson.title}`);
      }
      lesson.key = slug + ':' + (lesson.progressSlug || sectionId(lesson.title));
      if (lessonIds.has(lesson.key) || lesson.key.endsWith(':')) throw new Error(`${file}: invalid or duplicate lesson title ${lesson.title}`);
      lessonIds.add(lesson.key);
      if (new URL(lesson.source).protocol !== 'https:') throw new Error(`${file}: expected an HTTPS source for ${lesson.title}`);
    }
    return { ...chapter, slug };
  });
}

function loadCourse(id) {
  const dir = path.join(SRC, id);
  const meta = JSON.parse(fs.readFileSync(path.join(dir, 'course.json'), 'utf8'));
  const files = meta.modules.flatMap(m => m.puzzles);
  const predictionFile = path.join(dir, 'predictions.json');
  const predictions = fs.existsSync(predictionFile) ? JSON.parse(fs.readFileSync(predictionFile, 'utf8')) : null;
  const puzzles = files.map((f, i) => {
    const file = path.join(dir, f);
    const raw = fs.readFileSync(file, 'utf8');
    const { meta: fm, body } = L.parseFrontmatter(raw, f);
    const slug = f.replace(/\.md$/, '');
    if (predictions && !predictions[slug]) throw new Error(`${file}: missing diagram prediction`);
    return { id, n: i, slug, file, raw, meta: fm, body, prediction: predictions?.[slug] ?? meta.diagramPredictions?.[slug] };
  });
  const gf = path.join(dir, 'glossary.json');
  const glossary = fs.existsSync(gf) ? JSON.parse(fs.readFileSync(gf, 'utf8')) : { terms: {} };
  const project = JSON.parse(fs.readFileSync(path.join(dir, 'practicum.json'), 'utf8'));
  const c = { id, dir, meta, puzzles, glossary, project, chapters: loadChapters(dir) };
  c.projectLabel = project.module ? `Module ${project.module} project` : 'Final project';
  c.practice = practiceItems(c);
  return c;
}

function courses() {
  if (!fs.existsSync(SRC)) return [];
  return fs.readdirSync(SRC).filter(d => fs.existsSync(path.join(SRC, d, 'course.json'))).sort().map(loadCourse);
}

function courseUrls() {
  return courses().flatMap(c => [`${L.SITE}/course/`, `${L.SITE}/course/how-its-made`, `${L.SITE}/course/me`, `${L.SITE}/course/${c.id}/`, `${L.SITE}/course/${c.id}/final-project`, ...c.chapters.map(ch => `${L.SITE}/course/${c.id}/${ch.slug}`), ...c.meta.modules.map((_, k) => `${L.SITE}/course/${c.id}/check-${k + 1}`), ...c.puzzles.map(p => `${L.SITE}/course/${c.id}/${p.slug}`)])
    .filter((u, i, a) => a.indexOf(u) === i);
}

// Inline code that names a real source location ("Looper.loop()") becomes a popover with the
// excerpt and a link pinned to a commit. Works on hover, keyboard focus and tap, without JavaScript.
function linkRefs(course, html) {
  const f = path.join(course.dir, 'refs.json');
  if (!fs.existsSync(f)) return html;
  const { refs } = JSON.parse(fs.readFileSync(f, 'utf8'));
  let n = 0;
  return html.replace(/(<pre>)?<code>([^<]+)<\/code>/g, (m, pre, text) => {
    const r = refs[text.replace(/&amp;/g, '&')];
    if (pre || !r) return m;
    const id = `ref-${++n}`;
    return `<span class="ref" tabindex="0" aria-describedby="${id}"><code>${text}</code><span class="pop" role="tooltip" id="${id}"><span class="pop-what">${L.esc(r.what)}</span><span class="pop-code">${L.esc(r.code)}</span><a href="${r.url}">${L.esc(r.where)} · ${L.esc(r.repo)} ↗</a></span></span>`;
  });
}

function gifLink(course, name) {
  return fs.existsSync(path.join(OUT, course.id, 'gifs', `${name}.gif`))
    ? `<p class="gif-link"><a href="gifs/${name}.gif" download>Save this diagram as a GIF</a></p>` : '';
}

function diagramPrediction(prediction) {
  const changed = prediction.changed;
  const alternate = changed ? ` data-changed-hint="${L.esc(changed.hint)}" data-changed-reason="${L.esc(changed.why)}"` : '';
  const options = prediction.options.map((option, index) =>
    `<button type="button" class="button"${index === prediction.answer ? ' data-answer' : ''}${index === changed?.answer ? ' data-changed-answer' : ''}>${L.esc(option)}</button>`).join('');
  return `<fieldset class="diagram-prediction" data-hint="${L.esc(prediction.hint)}" data-reason="${L.esc(prediction.why)}"${alternate}>
<legend>${L.esc(prediction.question)}</legend>
<div class="actions" data-prediction-controls hidden>${options}</div><p class="small" role="status"></p></fieldset>`;
}

function diagram(course, name, file, prediction) {
  const f = path.join(course.dir, 'diagrams', `${name}.html`);
  if (!fs.existsSync(f)) { fail(file, `unknown diagram ${name}`); return ''; }
  const src = require('./course-shapes').expand(fs.readFileSync(f, 'utf8'), name);
  const choice = src.match(/<label class="diagram-choice">[\s\S]*?<\/label>/)?.[0] || '';
  const svg = src.match(/<svg[\s\S]*<\/svg>/);
  const caps = [...src.matchAll(/<li>([\s\S]*?)<\/li>/g)].map(m => m[1].trim());
  const label = (src.match(/<!--\s*label:\s*(.*?)\s*-->/) || [])[1] || name;
  if (!svg || !caps.length || caps.length > 8) { fail(f, 'needs one <svg> and 1–8 <li> captions'); return ''; }
  // A portrait drawing uses the same radios, checkpoints and captions as the wide one.
  const portraitPath = path.join(course.dir, 'diagrams', name + '.mobile.svg');
  const portrait = fs.existsSync(portraitPath) ? fs.readFileSync(portraitPath, 'utf8').trim() : '';
  const id = `st-${name}`;
  const n = caps.length;
  if (prediction && (!Number.isInteger(prediction.step) || prediction.step < 1 || prediction.step >= n ||
      !Array.isArray(prediction.options) || prediction.options.length !== 2 || ![0, 1].includes(prediction.answer) ||
      ![prediction.question, prediction.why, prediction.hint, prediction.bridge, ...prediction.options]
        .every(value => typeof value === 'string' && value.trim()))) {
    throw new Error(`${file}: incomplete diagram prediction`);
  }
  const radios = caps.map((_, i) => `<input type="radio" name="${id}" id="${id}-${i + 1}"${i === 0 ? ' checked' : ''} aria-label="Step ${i + 1} of ${n}">`).join('');
  const items = caps.map((c, i) => `<li>${c}${prediction?.step === i + 1 ? diagramPrediction(prediction) : ''}<div class="stepnav">${i > 0 ? `<label for="${id}-${i}">← Back</label>` : '<span class="spacer"></span>'}<span class="count">Step ${i + 1} of ${n}</span>${i < n - 1 ? `<label class="next" for="${id}-${i + 2}">Next →</label>` : `<label for="${id}-1">↺ Again</label>`}</div></li>`).join('\n');
  const dots = caps.map((_, i) => `<label for="${id}-${i + 1}" title="Step ${i + 1}"></label>`).join('');
  return `<figure class="stepper" aria-label="${L.esc(label)}">${radios}${choice}
<div class="stage" tabindex="0" aria-label="Diagram">${svg[0]}${portrait}</div>
<p class="diagram-scroll-hint small">Scroll sideways to see the full diagram.</p>
<ol class="caps">
${items}
</ol>
<div class="dots" aria-hidden="true">${dots}</div>
</figure>`;
}

// "Question::*Right||Wrong >> the mismatch behind it >> s3||…::Why the right one is right"
// Each wrong option names its own misconception and points back to the diagram step (sN) or section
// that fixes it. Grades itself with CSS; course.js adds the unlock.
function quiz(p, items, ctx, diagramName, learnAt, offset = 0) {
  const { parseQuestion } = require('./lint-course');
  return items.map((it, qi) => {
    const q = parseQuestion(it);
    if (q.parts !== 3 || q.opts.length < 2 || q.opts.filter(o => o.ok).length !== 1) {
      fail(p.file, `question needs "Question::*Right||Wrong >> mismatch >> pointer::Why": ${it}`); return '';
    }
    // Stable shuffle, so the right answer isn't always first but the page doesn't change between builds.
    let h = 0; for (const ch of q.q) h = (h * 31 + ch.charCodeAt(0)) >>> 0;
    const order = q.opts.map((o, i) => ({ o, k: (h + i * 2654435761) >>> 0 })).sort((a, b) => a.k - b.k).map(x => x.o);
    const name = `q-${p.slug}-${offset + qi + 1}`;
    const inputs = order.map((o, i) => `<input type="radio" name="${name}" id="${name}-${i + 1}"${o.ok ? ' data-ok' : ''}><label for="${name}-${i + 1}"><span>${L.inline(o.text, ctx)}</span></label>`).join('\n');
    const pointer = ptr => {
      const step = (ptr || '').match(/^s(\d)$/);
      if (step && diagramName && !learnAt) return `<label class="show-me" for="st-${diagramName}-${step[1]}" data-goto="st-${diagramName}">Show me step ${step[1]} again ↑</label>`;
      if (learnAt) return `<a class="show-me" href="${learnAt.href}">Learn it in puzzle ${learnAt.n} →</a>`;
      return ptr ? `<a class="show-me" href="#${ptr}">Re-read that part ↑</a>` : '';
    };
    const fbs = order.map((o, i) => o.ok
      ? `<p class="fb ok opt-${i + 1}"><b>Right.</b> ${L.inline(q.why, ctx)}</p>`
      : `<p class="fb no opt-${i + 1}"><b>Not quite.</b> ${L.inline(o.mismatch || 'Step back through the diagram above, then try again.', ctx)} ${pointer(o.pointer)}</p>`).join('\n');
    return `<fieldset class="quiz"${learnAt ? ` data-n="${learnAt.n}"` : ''}>
<legend>${L.inline(q.q, ctx)}</legend>
${inputs}
${fbs}
</fieldset>`;
  }).join('\n');
}

// Support link: shown only once course.json has a real support.url.
function support(course, where) {
  const sp = course.meta.support || {};
  if (!sp.url) return '';
  return `<p class="support support-${where}">${L.esc(sp.line)} <a class="button" href="${sp.url}" rel="noopener">☕ ${L.esc(sp.label)}</a></p>`;
}

function diagramOf(p) {
  const m = p.body.match(/```diagram\s*(\S*)\s*\n\s*(\S*)/);
  return m ? (m[1] || m[2]) : '';
}

// "Builds on": the puzzles this one stands on, each with what it gives you, and the shortest path from zero.
// Terms this puzzle borrows from other courses (glossary "from"), linked to the puzzle that teaches each.
function fromOther(course, p) {
  const from = (course.glossary && course.glossary.from) || {};
  const esc = s => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const used = Object.entries(from).filter(([t, v]) => [t, ...(v.aliases || [])].some(nm => new RegExp(`(?<![\\w-])${esc(nm)}s?(?![\\w-])`, /[A-Z]/.test(nm) ? '' : 'i').test(p.body)));
  if (!used.length) return '';
  const items = used.map(([t, v]) => {
    let href = `../${v.course}/`, title = v.course;
    try { const oc = loadCourse(v.course); const op = oc.puzzles[Number(v.in)]; href = `../${v.course}/${op.slug}.html`; title = `${oc.meta.title}, puzzle ${v.in}: ${op.meta.title}`; } catch {}
    return `<li><a href="${href}"><b>${L.esc(t)}</b></a> <span class="small">${L.esc(title)}</span></li>`;
  }).join('');
  return `      <aside class="builds-on from-other" aria-label="From other courses"><p><b>New to these?</b> This puzzle uses ideas another course teaches:</p><ul>${items}</ul></aside>`;
}

function buildsOn(course, p) {
  return buildsOnHere(course, p) + fromOther(course, p);
}

function buildsOnHere(course, p) {
  const b = blocks(course.id);
  const need = b[p.n] || [];
  const assumes = course.meta.assumes;
  if (!need.length) return assumes && p.n > 0 ? `      <aside class="builds-on" aria-label="Building blocks"><p><b>Builds on</b> what you already know from <a href="${assumes.href}">${L.esc(assumes.title)}</a>, not on an earlier puzzle here: you can start with this one.</p></aside>` : '';
  const path = new Set();
  const walk = n => { for (const d of b[n] || []) if (!path.has(d)) { path.add(d); walk(d); } };
  walk(p.n);
  const ordered = [...path].sort((x, y) => x - y);
  const q = n => course.puzzles[n];
  const items = need.map(n => `<li data-block="${n}"><details><summary>Puzzle ${n}: ${L.esc(q(n).meta.title)}</summary><p>${L.esc(q(n).meta.takeaway)}</p><p><a href="${q(n).slug}.html">Review puzzle ${n}</a></p></details></li>`).join('');
  const review = DS.render('disclosure', 'plain', {
    labelHtml: `<span id="builds-on-${p.n}">Building blocks</span>`,
    bodyHtml: `<ul>${items}</ul>
        <p class="small">Starting from zero? Follow these puzzles in order.</p>
        <p class="block-path">${ordered.map(n => `<a href="${q(n).slug}.html" aria-label="Puzzle ${n}">${n}</a>`).join(' → ')}</p>`,
  });
  return `      <aside class="builds-on" aria-labelledby="builds-on-${p.n}">${review}</aside>`;
}

const sectionId = title => title.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');

// A practice lesson may offer short edits to the starter query. Compile them
// at build time so an edited example cannot leave a stale or ambiguous patch.
function preparedQueries(lesson, file) {
  const versions = lesson.sqlVariants;
  if (versions === undefined) return [];
  const failVariant = () => { throw new Error(`${file}: invalid SQL variant in ${lesson.title}`); };
  if (!lesson.sql || !versions || Array.isArray(versions) || typeof versions !== 'object' ||
      !Object.keys(versions).length) failVariant();
  return Object.entries(versions).map(([label, edits]) => {
    if (!label.trim() || !Array.isArray(edits) || !edits.length) failVariant();
    let sql = lesson.sql;
    for (const edit of edits) {
      if (!Array.isArray(edit) || edit.length !== 2 || !edit[0] ||
          edit.some(value => typeof value !== 'string') || sql.split(edit[0]).length !== 2) failVariant();
      sql = sql.replace(edit[0], () => edit[1]);
    }
    if (!sql.trim() || sql === lesson.sql) failVariant();
    return { label, sql };
  });
}

function sqlExercise(block, ctx, versions = []) {
  const picker = versions.length ? `<div class="diagram-choice" data-sql-picker hidden>
<label>Query to try <select autocomplete="off">
<option>Original report</option>
${versions.map(v => `<option data-query="${L.esc(v.sql)}">${L.esc(v.label)}</option>`).join('\n')}
</select></label></div>\n` : '';
  return `<div class="lesson-sql" data-sql-exercise>
${picker}${L.renderBlocks([{ ...block, lang: 'sql' }], ctx)}
<label hidden>SQL to run<textarea rows="12" spellcheck="false" autocapitalize="off" autocomplete="off"></textarea></label>
<div class="actions" data-sql-controls hidden>
<button type="button" class="button" data-run>Run SQL</button>
<button type="button" class="button" data-edit>Edit SQL</button>
<button type="button" class="button" data-reset hidden>Restore original SQL</button>
</div>
<p class="small" role="status"></p><div data-output></div></div>`;
}

// A lesson links back to the same articles that refer to it in the archive.
function relatedReading(route, overview = false) {
  const { relatedTo, labs } = require('./content-map');
  const links = relatedTo(route);
  if (overview) links.push(...labs.filter(lab => lab.lessons.some(href => href.startsWith(route))));
  if (!links.length) return '';
  const labels = { article: 'Article', experiment: 'Measured', lab: 'Lab' };
  const rows = links.map(item =>
    `<li><span class="small">${labels[item.type]}</span><a href="../../${L.esc(item.href)}">${L.esc(item.title)}</a></li>`);
  return `\n      <aside class="related-reading" aria-label="Related reading"><strong>See it in practice</strong><ul>${rows.join('')}</ul></aside>`;
}

function renderPuzzle(course, p, terms) {
  const ctx = { file: p.file, cards: new Map(course.puzzles.map(q => [q.slug, q])), links: new Set() };
  const sections = L.parseBody(p.body, ctx);
  const titles = sections.map(s => s.title);
  for (const r of REQUIRED) if (!titles.includes(r)) fail(p.file, `missing section "## ${r}"`);
  for (const k of ['title', 'summary', 'takeaway']) if (!p.meta[k]) fail(p.file, `frontmatter needs ${k}`);
  for (const m of p.raw.matchAll(L.TICKET_KEY)) if (!L.NOT_TICKETS.has(m[0].split('-')[0])) fail(p.file, `looks like a ticket key: ${m[0]}`);
  for (const t of terms) if (p.raw.toLowerCase().includes(t.toLowerCase())) fail(p.file, `contains a private term: ${t}`);

  const sqlSection = sections.find(s => s.blocks.some(b => b.type === 'code' && b.lang === 'sql run'));
  const modelSection = sections.find(s => s.blocks.some(b => b.type === 'code' && b.lang.startsWith('read-path ')));
  const codeSection = modelSection || sqlSection || (course.id === 'system-design' && sections.find(s =>
    s.blocks.some(b => b.type === 'code' && b.lang === 'python')));
  const depth = sections.filter(s => s.title.startsWith('Go deeper: '));
  let questionCount = 0;
  let diagramCount = 0;
  const body = sections.map(s => {
    const sid = sectionId(s.title);
    const html = s.title === 'Check yourself'
      ? s.blocks.map(b => {
        if (b.type !== 'ul') return L.renderBlocks([b], ctx);
        const html = quiz(p, b.items, ctx, diagramOf(p), null, questionCount);
        questionCount += b.items.length;
        return html;
      }).join('\n')
      : s.blocks.map(b => b.type === 'code' && b.lang.startsWith('diagram')
      ? diagram(course, b.text.trim() || b.lang.split(/\s+/)[1], p.file, diagramCount++ === 0 ? p.prediction : null) + gifLink(course, b.text.trim() || b.lang.split(/\s+/)[1])
      : b.type === 'code' && b.lang.startsWith('read-path ') ? require('./read-path-example').render(b.lang.slice(10))
      : b.type === 'code' && b.lang === 'sql run' ? sqlExercise(b, ctx)
      : L.renderBlocks([b], ctx, { recall: depth.includes(s) && b.type === 'ul' })).join('\n');
    if (depth.includes(s)) {
      return `      <details class="depth-puzzle" id="${sid}">
        <summary><span class="depth-label">Go deeper</span>${L.inline(s.title.slice('Go deeper: '.length), ctx)}</summary>
        <div class="depth-content">
${html}
          <p class="small"><a href="#the-building-block">Back to the main puzzle</a></p>
        </div>
      </details>`;
    }
    if (s.title === 'Compare your result') {
      return `      <details class="course-extras" id="${sid}"><summary>${p.meta.experiment === 'binder' ? 'Compare 500 and 750 kB' : 'Compare your result'}</summary>${html}</details>`;
    }
    if (s.title === 'Sources') {
      return `      <details class="puzzle-sources" id="${sid}"><summary>Sources</summary>${html}</details>`;
    }
    return `      <section aria-labelledby="${sid}">
        <h2 id="${sid}">${L.inline(s.title, ctx)}</h2>
${html}${s.title === 'Try it' && p.meta.experiment === 'binder' ? binder.experiment() : ''}
      </section>`;
  }).join('\n');

  const all = course.puzzles;
  const linked = linkRefs(course, body);
  const prev = all[p.n - 1], next = all[p.n + 1];
  const progress = all.map(q => `<li><a href="${q.slug}.html"${q === p ? ' aria-current="page"' : ''} title="${L.esc(q.meta.title)}">${q.n}</a></li>`).join('');
  const label = `Puzzle ${p.n} · ${p.n + 1} of ${all.length}`;
  const practice = course.practice.filter(item => item.after === p.n);
  const onward = next && DS.render('action', practice.length ? 'secondary' : 'primary', {
    href: next.slug + '.html', text: `Puzzle ${next.n}: ${next.meta.short || next.meta.title} →`,
  });
  return L.page({
    title: `${p.meta.title} – ${course.meta.title} – Mateusz Pachulski`,
    description: p.meta.summary,
    canonical: `${L.SITE}/course/${course.id}/${p.slug}`,
    base: '../../', current: 'courses', feed: false, script: ['../progress-index.js', '../course.js', ...(sqlSection ? ['../../labs/sql/lesson.js'] : []),
      ...(modelSection ? ['../../labs/read-path/experiments.js', '../../labs/read-path/lesson.js'] : [])],
    footer: `      <p class="small">Written with AI from my own learning sessions, and checked against the sources on each page.</p>
      <p class="small"><a href="./">Course overview</a> · <a href="../">All courses</a> · <a href="../me">My progress</a> · <a href="../../learning/">Articles</a> · <a href="../../">pachulski.dev</a></p>`,
    body: `    <article class="puzzle course-top wrap narrow" data-support="${L.esc((course.meta.support || {}).url || '')}" data-course="${course.id}" data-n="${p.n}">
      <p class="lesson-context"><a href="../">Courses</a><span aria-hidden="true">/</span><a href="./">${L.esc(course.meta.title)}</a></p>
      <div class="lesson-header">
        <p class="eyebrow">${label}</p>
        <h1>${L.esc(p.meta.title)}</h1>
        <p class="lede">${L.inline(p.meta.summary, ctx)}</p>
      </div>
      <details class="lesson-outline">
        <summary>All puzzles in this course</summary>
        <nav aria-label="Puzzles"><ol class="progress">${progress}</ol></nav>
      </details>
      <nav class="lesson-jumps" aria-label="In this puzzle">
        ${titles.includes('See it') ? '<a href="#see-it">Diagram</a>' : ''}
        ${titles.includes('The building block') ? '<a href="#the-building-block">Mechanism</a>' : ''}
${codeSection ? `        <a href="#${sectionId(codeSection.title)}">${modelSection ? 'Run code' : sqlSection ? 'Run SQL' : 'Worked code'}</a>\n` : ''}${depth.length ? `        <a href="#${sectionId(depth[0].title)}">Go deeper</a>\n` : ''}${titles.includes('Try it') ? '        <a href="#try-it">Try it</a>\n' : ''}        <a href="#check-yourself">Check your understanding</a>
      </nav>
${buildsOn(course, p)}
${linked}
      <section aria-labelledby="takeaway"><h2 id="takeaway">What you now know</h2><div class="takeaway"><p>${L.inline(p.meta.takeaway, ctx)}</p></div>${p.meta.experiment === 'binder' ? binder.invite() : ''}</section>
${practice.length && (next || course.id !== 'android') ? renderPracticeStep(course, practice) : ''}${support(course, 'puzzle')}      <template data-lesson-action>${DS.render('action', 'secondary', { text: '' })}</template>
      <p class="gate-msg" role="status" hidden></p>
${p.prediction ? `      <p class="puzzle-bridge">${L.esc(p.prediction.bridge)}</p>\n` : ''}      <nav class="pager" aria-label="Previous and next puzzle">
        ${prev ? `<a class="button" href="${prev.slug}.html">← ${prev.n === 0 ? 'Start' : `Puzzle ${prev.n}`}</a>` : '<a class="button" href="./">← Overview</a>'}
        ${next ? `<span class="next-puzzle">${onward}</span>` : '<a class="button" href="./">Back to the overview →</a>'}
      </nav>
${next ? '' : `      <section class="finish" aria-labelledby="finish-heading">
        <h2 id="finish-heading">Apply what you learned</h2>
        <p>${course.project.module ? 'Revisit the first module’s investigation or finish any exercises you skipped.' : L.esc(course.project.brief)}</p>
        <p class="actions">${DS.render('action', practice.length && course.id !== 'android' ? 'secondary' : 'primary', { href: 'final-project', text: course.project.module ? `Review the ${course.projectLabel} →` : 'Start the final project →' })}${course.chapters.length ? ' ' + DS.render('action', 'text', { href: './#practice', text: 'All exercises' }) : ''}</p>
      </section>${course.id === 'android' && practice.length ? renderPracticeStep(course, practice) : ''}`}${relatedReading(`course/${course.id}/${p.slug}`)}
      <p class="small fix-link">Found a mistake? <a href="../../#contact">Contact me</a> with the puzzle title and the step that caused trouble.</p>
    </article>`,
  });
}

function practiceItems(c) {
  const lessons = c.chapters.flatMap(ch => ch.lessons.map((lesson, i) => ({
    id: lesson.key, title: lesson.title, href: `${ch.slug}#lesson-${i + 1}`
  })));
  const plan = require('../_course/practice-plan.json')[c.id] || {};
  const exercises = new Map(lessons.map(item => [item.id, item]));
  // Match by stable progress keys so inserting a lesson cannot silently move an exercise.
  for (const [slug, ids] of Object.entries(plan)) {
    const puzzle = c.puzzles.find(p => p.slug.replace(/^\d+-/, '') === slug);
    if (!puzzle) throw new Error(`${c.id}: no puzzle for ${slug}`);
    for (const id of ids) {
      const item = exercises.get(id);
      if (!item || item.after !== undefined) throw new Error(`${c.id}: missing or repeated exercise ${id}`);
      item.after = puzzle.n;
    }
  }
  const project = { id: 'final-project', title: c.project.title, href: 'final-project' };
  if (c.project.module) {
    const module = c.meta.modules[c.project.module - 1];
    if (!module) throw new Error(`${c.id}: invalid project module`);
    project.after = c.puzzles.find(p => path.basename(p.file) === module.puzzles.at(-1)).n;
  }
  return [...lessons, project];
}

function practiceTitle(c, item) {
  const kind = item.id === 'final-project' ? c.projectLabel : c.meta.lab ? 'Kotlin exercise' : 'Exercise';
  return `${kind} · ${item.title}`;
}

function renderPracticeStep(c, items) {
  const projectFirst = c.id === 'android' && items[0].after === c.puzzles.length - 1;
  const links = items.map((item, i) => {
    const action = DS.render('action', i === 0 && !projectFirst ? 'primary' : 'text',
      { href: item.href, text: practiceTitle(c, item) });
    return `<div data-activity="${item.id}">${action}<span class="small" data-self-check></span></div>`;
  });
  return `      <section class="lesson-practice" aria-labelledby="practice-heading">
        <h2 id="practice-heading">${projectFirst ? 'More practice' : 'Put it to work'}</h2>
        ${links.join('\n        ')}
      </section>\n`;
}

function returnToLesson(c, id) {
  const item = c.practice.find(entry => entry.id === id);
  if (item.after === undefined) return '';
  const from = c.puzzles[item.after], next = c.puzzles[item.after + 1];
  const target = next ? { href: next.slug, text: `Continue to puzzle ${next.n} · ${next.meta.title} →` }
    : { href: 'final-project', text: `Continue to the project · ${c.project.title} →` };
  return `<div class="practice-return actions" data-after="${from.n}">${DS.render('action', 'primary', target)}
        ${DS.render('action', 'text', { href: from.slug + '#practice-heading', text: `Back to puzzle ${from.n}` })}</div>`;
}

const courseContents = c => [
  `${c.puzzles.length} puzzles`,
  ...(c.chapters.length ? [`${c.chapters.length} practice chapter${c.chapters.length === 1 ? '' : 's'}`] : []),
  c.projectLabel
].join(' · ');

// "Know this already?": one question per puzzle of a module. A right answer marks that puzzle passed;
// a wrong one points to the puzzle that teaches it. course/<id>/check-<k>.html.
function renderCheck(c, k) {
  const m = c.meta.modules[k];
  const first = c.meta.modules.slice(0, k).reduce((a, x) => a + x.puzzles.length, 0);
  const ps = m.puzzles.map((_, j) => c.puzzles[first + j]);
  const qs = ps.map(p => {
    const ctx = { file: p.file, cards: new Map(), links: new Set() };
    const check = L.parseBody(p.body, ctx).find(s => s.title === 'Check yourself');
    const item = check.blocks.find(b => b.type === 'ul').items[0];
    return `<section aria-label="Puzzle ${p.n}"><p class="eyebrow">Puzzle ${p.n}: ${L.esc(p.meta.title)}</p>\n${quiz(p, [item], ctx, null, { n: p.n, href: `${p.slug}.html` })}</section>`;
  }).join('\n');
  return L.page({
    title: `Check: ${m.title} – ${c.meta.title} – Mateusz Pachulski`,
    description: `Already know ${m.title}? Answer one question per puzzle; each right answer marks that puzzle as passed.`,
    canonical: `${L.SITE}/course/${c.id}/check-${k + 1}`,
    base: '../../', current: 'courses', feed: false, script: ['../progress-index.js', '../course.js'],
    footer: `      <p class="small"><a href="./">Course overview</a> · <a href="../">All courses</a> · <a href="../../">pachulski.dev</a></p>`,
    body: `    <article class="module-check course-top wrap narrow" data-course="${c.id}">
      <p class="eyebrow"><a href="./">${L.esc(c.meta.title)}</a> · check</p>
      <h1>Quick check · ${L.esc(m.title.replace(/^Module \d+:\s*/, ''))}</h1>
      <p class="lede">One question for each of the ${ps.length} puzzles in this module. A right answer marks that puzzle as passed, so you can jump ahead. A wrong one tells you which puzzle to start with. Nothing is sent anywhere: it's saved in this browser.</p>
${qs}
      <p class="check-result" aria-live="polite"></p>
      <p class="actions"><a class="button" href="./">Back to the overview →</a></p>
    </article>`,
  });
}

// One course's overview: course/<id>/index.html.
function renderOverview(c) {
  const plan = c.meta.modules.length > 1 ? DS.render('section-nav', 'links', {
    label: 'Jump to a module',
    links: c.meta.modules.map((m, k) => ({
      href: `#module-${k + 1}`, text: `${k + 1}. ${m.title.replace(/^Module \d+: /, '')}`,
    })),
  }) : '';
  let i = 0;
  const modules = c.meta.modules.map((m, k) => {
    const first = i;
    const tasks = c.practice.filter(item => item.after >= first && item.after < first + m.puzzles.length);
    const count = tasks.filter(t => t.id !== 'final-project').length;
    const totals = [`${m.puzzles.length} ${m.puzzles.length === 1 ? 'puzzle' : 'puzzles'}`];
    if (count) totals.push(`${count} ${count === 1 ? 'exercise' : 'exercises'}`);
    if (c.project.module === k + 1) totals.push('1 project');
    const items = m.puzzles.map(() => c.puzzles[i++]).map(p => {
      const links = tasks.filter(t => t.after === p.n).map(t =>
        `<span class="outline-task" data-activity="${t.id}"><a href="${t.href}">${L.esc(practiceTitle(c, t))}</a><span class="small" data-self-check></span></span>`);
      if (c.id === 'testing' && p.slug === '01-mutation-testing') {
        links.push('<span class="outline-task"><a href="../../labs/still-green/#search">Lab · Still Green · Search</a></span>');
      }
      return `<li data-course="${c.id}" data-n="${p.n}"><a href="${p.slug}.html">${L.esc(p.meta.title)}</a> <span class="puzzle-state"></span><span class="small puzzle-summary">${L.esc(p.meta.summary)}</span>${links.join('')}</li>`;
    }).join('');
    return `<li>${DS.render('disclosure', 'module', {
      open: k === 0,
      labelHtml: `<span class="module-title">${L.esc(m.title)}</span><span class="module-count small">${totals.join(' · ')}</span>`,
      bodyHtml: `<div class="module-body" id="module-${k + 1}" tabindex="-1"><p>${L.esc(m.blurb || '')}</p>
        <p class="module-test"><a class="module-check-link" href="check-${k + 1}">Check what you already know</a> <span class="small">Optional. Skip the puzzles you pass.</span></p>
        <ol start="${first}">${items}</ol></div>`
    })}</li>`;
  }).join('\n');
  const soon = (c.meta.upcoming || []).map((m, k) => `<li class="soon"><h3>${L.esc(m.title)} <span class="small">(${k === 0 ? 'next' : 'later'})</span></h3><p class="small">${L.esc(m.topics)}</p></li>`).join('\n');
  const also = { android: ['jvm', 'sysdesign', 'ble'], jvm: ['android', 'backend-ops'], testing: ['structures'] };
  const related = [...new Set([...(c.meta.relatedCourses || []), ...(also[c.id] || [])])].map(id => {
    const target = loadCourse(id);
    return `          <li><a href="../${target.id}/">${L.esc(target.meta.title)}</a></li>`;
  }).join('\n');
  const ai = c.id === 'llm';
  const workshop = ai ? `<div class="agent-entry">
          <h2>Work with a coding agent</h2>
          <p>Two phones show different photos. An agent blames the cache. Decide what to check before it changes the code.</p>
          ${DS.render('action','primary',{href:'../../learning/review-a-coding-agent#from-request-to-release',text:'Ship a feature with an agent'})}
          <p class="small">10 decisions · Try it on your phone</p>
          ${DS.render('disclosure','plain',{labelHtml:'More ways to practise',bodyHtml:[
            ['Try the AI code review','the-901st-second'],['Take over an agent’s work','agent-handoff'],
            ['15-minute interview','review-a-coding-agent#a-15-minute-practice-interview'],
            ['Practise all seven skills','review-a-coding-agent#practice-path']
          ].map(([text,url])=>DS.render('action','text',{text,href:'../../learning/'+url})).join('')})}
        </div>` : '';
  const body = `    <section class="hero course-intro${ai ? ' agent-course' : ''}" aria-labelledby="course-heading">
      <div class="wrap narrow">
        <p class="eyebrow"><a href="../">Free courses</a> · ${courseContents(c)}</p>
        <h1 id="course-heading">${L.esc(c.meta.title)}</h1>
${ai ? '        <p class="lede">Follow a prompt from its first token to an answer in a mobile app.</p>' : `        <p class="lede">${L.esc(c.meta.intro)}</p>
${c.meta.assumes ? `        <p class="small">Builds on <a href="${L.esc(c.meta.assumes.href)}">${L.esc(c.meta.assumes.title)}</a>.</p>\n` : ''}`}
        <p class="actions"><a class="button primary" href="${c.puzzles[0].slug}.html" data-resume="${c.id}">Start learning</a> <a class="button" href="#modules-heading">Browse modules</a></p>
        <p class="course-links">${DS.render('action', 'text', { href: '#practice', text: c.chapters.length ? 'Exercises' : 'Final project' })} <a class="text-action" href="../me">My progress</a></p>${workshop}${ai && c.meta.assumes ? `<p class="small">Builds on <a href="${L.esc(c.meta.assumes.href)}">${L.esc(c.meta.assumes.title)}</a>.</p>` : ''}
      </div>
    </section>
    <section class="section curriculum" aria-labelledby="modules-heading">
      <div class="wrap narrow${plan ? ' has-module-plan' : ''}">
        <h2 id="modules-heading">Course outline</h2>
        <p class="small">To finish, pass all ${c.puzzles.length} puzzles${c.chapters.length ? `, check your work on ${c.practice.length - 1} exercises,` : ''} and complete the ${c.projectLabel.toLowerCase()}.</p>
        ${plan ? `<div class="module-plan"><h3>Jump to a module</h3>${plan}</div>` : ''}
        <ul class="modules">
${modules}
        </ul>
        <section id="practice" aria-label="Course exercises and project">
        <p class="small"><a href="#modules-heading">${L.esc(c.meta.title)} · Course outline</a></p>
        ${c.chapters.length ? `<h3 id="practice-chapters">Practice chapters</h3>
        <ol>${c.chapters.map(ch => `<li><a href="${ch.slug}.html"><span>${L.esc(ch.title)}</span> <span class="small" data-chapter-status="${ch.slug}"></span></a></li>`).join('')}</ol>` : ''}
        ${c.chapters.length ? '<p class="small">Open a chapter to work through its exercises in order. From a puzzle, the exercise takes you back to the course. Both routes save the same progress.</p>' : ''}
        ${c.meta.lab ? `<h3>Run the Kotlin exercises</h3>
        <p>Try the problems above on your phone. On a computer, use the <a href="${L.esc(c.meta.lab)}">starter code and tests on GitHub</a> to check your own implementation before opening the reference code. The <a href="#take-heading">offline download</a> includes the Kotlin files.</p>
        ` : ''}<h3>${c.projectLabel}</h3>
        <p><a href="final-project.html">${L.esc(c.project.title)}</a> · ${L.esc(c.project.brief)} <span class="small" data-project-status></span></p>
        </section>
${soon ? `        <details class="course-extras"><summary>Planned modules</summary><ul class="modules">${soon}</ul></details>\n` : ''}${related ? `        <nav aria-label="Related courses"><h3>Related courses</h3><ul>\n${related}\n        </ul></nav>\n` : ''}${relatedReading('course/' + c.id + '/', true)}
        <details class="course-extras"><summary>How the course works</summary>
          <p>${L.esc(c.meta.how)}</p>
          <p>Every puzzle is open from this outline. The check at the end of a puzzle unlocks its next button and saves your progress in this browser.</p>
          <p><a href="../how-its-made.html">How lessons are written and checked</a></p>
${support(c, 'overview')}        </details>
      </div>
    </section>
    <section class="section take-it" aria-labelledby="take-heading">
      <div class="wrap narrow">
        <h2 id="take-heading">Take it with you</h2>
        <div class="take-grid">
          <div>
            <h3>Continue with Claude</h3>
            <p class="small">Copies a prompt that turns Claude into your tutor for this course: what you've passed, the words you know, the questions you slipped on, and how to teach you, one small block at a time. Paste it into Claude, or any AI assistant. Built in your browser from your progress; nothing is sent anywhere.</p>
            <p><button type="button" class="button primary" data-tutor="${c.id}">Copy my tutor prompt</button> <a class="button" href="https://claude.ai/new" rel="noopener">Open Claude →</a></p>
            <p class="tutor-status small" aria-live="polite"></p>
            <textarea class="tutor-prompt" readonly hidden aria-label="Your tutor prompt" rows="10"></textarea>
          </div>
          <div>
            <h3>Download for Obsidian</h3>
            <p class="small">The Obsidian vault includes a course map, one note per puzzle, ${c.chapters.length ? 'practice chapters with worked cases, ' : ''}the ${c.projectLabel.toLowerCase()}, a glossary and flashcards for the Spaced Repetition plugin.</p>
            <p><a class="button" href="${c.id}-obsidian.zip" download>Download the vault (.zip) ↓</a></p>
          </div>
        </div>
        <script type="application/json" id="tutor-data">${JSON.stringify(X.tutor(c)).replace(/</g, '\\u003c')}</script>
      </div>
    </section>`;
  return L.page({
    title: `${c.meta.title}: a free course – Mateusz Pachulski`,
    description: c.meta.intro,
    canonical: `${L.SITE}/course/${c.id}/`,
    styles: ai ? ['../../labs/agent-review/article.css'] : [],
    base: '../../', current: 'courses', feed: false, styleVersion: 'portal-11', script: ['../progress-index.js', '../course.js?v=portal-4'],
    footer: `      <p class="small">Written with AI from my own learning sessions, and checked against the sources on each page. Your progress is saved only in this browser.</p>
      <p class="small"><a href="../">All courses</a> · <a href="../me">My progress</a> · <a href="../../learning/">Articles</a> · <a href="../../">pachulski.dev</a></p>`,
    body,
  });
}

// How the courses are made: _course/how-its-made.md → course/how-its-made.html.
function renderMethod(file) {
  const raw = fs.readFileSync(file, 'utf8');
  const { meta, body } = L.parseFrontmatter(raw, file);
  const ctx = { file, cards: new Map(), links: new Set() };
  const html = L.parseBody(body, ctx).map(s => `      <section><h2>${L.inline(s.title, ctx)}</h2>\n${L.renderBlocks(s.blocks, ctx)}</section>`).join('\n');
  return L.page({
    title: `${meta.title} – Mateusz Pachulski`, description: meta.summary, canonical: `${L.SITE}/course/how-its-made`,
    base: '../', current: 'courses', feed: false,
    footer: `      <p class="small"><a href="./">All courses</a> · <a href="../learning/">Articles</a> · <a href="../">pachulski.dev</a></p>`,
    body: `    <article class="course-top wrap narrow">\n      <p class="eyebrow"><a href="./">Free courses</a></p>\n      <h1>${L.esc(meta.title)}</h1>\n      <p class="lede">${L.esc(meta.summary)}</p>\n${html}\n    </article>`,
  });
}

// The catalog: course/index.html. Live courses as cards, then the ones on the way.
// "Your learning": progress across every course, what to learn next (from the building-block graph), weak spots,
// and export/import of progress. Everything comes from this browser's storage; nothing is sent anywhere.
function renderMe(cs) {
  const data = cs.map(c => ({
    id: c.id, title: c.meta.title, assumes: c.meta.assumes ? (c.meta.assumes.href.match(/\.\.\/([a-z0-9-]+)\//) || [])[1] : null,
    puzzles: c.puzzles.map(p => ({ n: p.n, slug: p.slug, title: p.meta.title, short: p.meta.short || '', blocks: blocks(c.id)[p.n] || [] })),
  }));
  return L.page({
    title: 'My progress – Mateusz Pachulski',
    description: 'Your progress across every course, what to learn next, and the questions you slipped on. Saved only in your browser.',
    canonical: `${L.SITE}/course/me`,
    base: '../', current: 'courses', feed: false, script: ['progress-index.js', 'course.js'],
    footer: `      <p class="small"><a href="./">All courses</a> · <a href="../">pachulski.dev</a></p>`,
    body: `    <article class="me course-top wrap narrow">
      <p class="eyebrow"><a href="./">Free courses</a> · My progress</p>
      <h1>My progress</h1>
      <p class="lede">Where you are in every course, what to learn next, and what to go back to. Your progress stays in this browser. You don’t need an account.</p>
      <noscript><p>Turn on JavaScript to see your progress on this device. You can still <a href="./">browse all courses</a> and read the lessons.</p></noscript>
${binder.review()}
      <section aria-labelledby="next-heading"><h2 id="next-heading">Learn next</h2><p class="small" role="status" data-review-confirmation></p><ol class="me-next"><li class="small">Loading…</li></ol></section>
      <section aria-labelledby="where-heading"><h2 id="where-heading">Where you are</h2><ul class="me-courses"></ul></section>
      <section aria-labelledby="weak-heading"><h2 id="weak-heading">Go back to</h2><p class="small">Questions you got wrong at first. Re-read the puzzle; it's the fastest way to make it stick.</p><ul class="me-weak"></ul></section>
      <section aria-labelledby="move-heading"><h2 id="move-heading">Take your progress to another device</h2>
        <p class="small">Your progress lives in this browser. Save it as a file, then load it on your other phone or laptop.</p>
        <p class="actions"><button type="button" class="button" data-export>Save my progress</button> <label class="button"><input type="file" accept="application/json" data-import hidden>Load a progress file</label> <span class="me-status small" aria-live="polite"></span></p>
      </section>
      <script type="application/json" id="me-data">${JSON.stringify(data).replace(/</g, '\\u003c')}</script>
    </article>`,
  });
}

function catalogCard(c, intro, base = '') {
  return { title: c.meta.title, href: `${base}${c.id}/`, intro, contents: courseContents(c), slugs: c.puzzles.map(p => p.slug) };
}

function renderIndex(cs) {
  const cat = require('../_course/catalog.json');
  const { courseGroups, exerciseDirectory, labDirectory, searchRows } = require('./catalogue');
  const { articles, experiments, labs } = require('./content-map');
  const byId = new Map(cs.map(c => [c.id, c]));
  const groups = courseGroups(byId.keys());
  const coursePaths = groups.map(g => ({ href: `#${g.id}`, text: g.title }));
  const card = id => {
    const c = byId.get(id);
    const prerequisite = c.meta.assumes && { title: c.meta.assumes.title, href: c.meta.assumes.href.replace(/^\.\.\//, '') };
    return DS.render('course-card', 'new', {
      prerequisite, ...catalogCard(c, cat.descriptions[id] || c.meta.intro), id, anchor: cat.legacyAnchors[id],
    });
  };
  const soon = cat.upcoming.filter(m => !byId.has(m.id)).map(m => `<li class="soon"><h3>${L.esc(m.title)}</h3><p class="small">${L.esc(m.topics)}</p></li>`).join('\n');
  const searchResults = searchRows(cs, [...articles, ...experiments, ...labs]);
  const reservation = DS.render('feature-panel', 'dark', {
    title: 'Two requests. One space.', titleId: 'reservation-preview-title',
    bodyHtml: `<p>Ada and Ben ask for the last parking space. Choose whose request reaches the database first.</p>
      <form class="reservation-actions" data-reservation-demo hidden>
        <input type="hidden" name="spaces" value="1">
        ${DS.render('action', 'secondary', { text: 'Ada first', submitValue: 'Ada' })}
        ${DS.render('action', 'secondary', { text: 'Ben first', submitValue: 'Ben' })}
      </form>
      ${DS.render('status', 'idle', { id: 'reservation-result' })}
      ${DS.render('action', 'text', { text: 'Open the reservation lab', href: '../labs/parking-design/#race' })}`,
  });
  const related = {
    foundations: [{ href: '../labs/still-green/', text: 'Play Still Green · Break the app, then catch the bug' }],
    mobile: [{ href: 'sysdesign/', text: 'Mobile networking and offline sync' }],
    backend: [{ href: 'structures/', text: 'Data structures' }, { href: 'jvm/', text: 'JVM internals' }],
    'ai-mobile': [
      { href: '../learning/word-matching-vs-embeddings', text: 'Article · Keyword matching and embeddings' },
      { href: '../measured/006-mcp-preview/', text: 'Experiment · What an MCP preview missed' },
    ],
  };
  const sections = groups.map(g => {
    const links = (related[g.id] || []).map(link => DS.render('action', 'text', link));
    return `<section class="catalog-group" id="${L.esc(g.id)}" aria-labelledby="${L.esc(g.id)}-heading">
        <h2 id="${L.esc(g.id)}-heading">${L.esc(g.title)}</h2>
        ${g.intro ? `<p>${L.esc(g.intro)}</p>` : ''}
        <ul class="courses">${g.courses.map(card).join('\n')}</ul>${links.length ? `\n        <p class="actions">${links.join(' ')}</p>` : ''}${g.id === 'backend' ? `\n        <div class="reservation-preview">${reservation}</div>` : ''}
      </section>`;
  }).join('\n');
  const body = `    <div class="wrap catalog-opening" aria-labelledby="courses-heading">
      <div class="catalog-heading">
        <h1 id="courses-heading">Engineering courses</h1>
        <div class="catalog-tools">
          ${DS.render('action', 'text', { text: 'My progress', href: 'me' })}
          ${DS.render('action', 'text', { text: 'Practice labs', href: '#labs' })}
        </div>
      </div>
      <section hidden aria-label="Search" class="catalog-search">
        ${DS.render('search-field', 'search', { id: 'puzzle-search', label: 'Search courses, articles and labs', placeholder: 'Try KMP exercises or TalkBack' })}
        ${DS.render('status', 'idle', {})}
        <ul hidden>${searchResults}</ul>
        ${DS.render('disclosure', 'plain', { labelHtml: 'More results', bodyHtml: '<ul></ul>' })}
      </section>
      ${exerciseDirectory(cs)}
      ${DS.render('section-nav', 'links', { label: 'Course paths', links: coursePaths })}
    </div>
    <div class="wrap catalog-body" id="browse-courses">
      ${sections}
      ${labDirectory(labs)}
${soon ? `      ${DS.render('disclosure', 'plain', { labelHtml: L.esc(cat.title), bodyHtml: `<ul class="modules">${soon}</ul>` })}\n` : ''}      <p class="catalog-method"><a href="how-its-made.html">How the puzzles are written and checked</a></p>
    </div>`;
  return L.page({
    title: 'Free courses – Mateusz Pachulski',
    description: 'Learn Android, Kotlin Multiplatform, backend systems, networking, AI and testing through short lessons and hands-on labs.',
    canonical: `${L.SITE}/course/`,
    base: '../', feed: false, styleVersion: 'portal-11', portalHeader: DS.render('site-header', 'menu', { base: '../', current: true }),
    script: ['progress-index.js', 'course.js?v=portal-4', '../labs/parking-design/reservations.js', 'reservation-preview.js?v=portal-2'],
    footer: `      <p class="small">Written with AI from my own learning sessions, and checked against primary sources. Your progress is saved only in this browser.</p>
      <p class="small"><a href="../learning/">Articles</a> · <a href="../design-system/">Design system</a> · <a href="../">pachulski.dev</a></p>`,
    body,
  });
}

function designSystemPage(course) {
  return L.page({
    title: 'Design system – Mateusz Pachulski',
    description: 'The available pachulski.dev components, variants and live examples.',
    canonical: `${L.SITE}/design-system/`, base: '../', feed: false, styleVersion: 'portal-4',
    portalHeader: DS.render('site-header', 'menu', { base: '../' }),
    body: DS.guide(catalogCard(course, course.meta.intro, '../course/')),
    footer: '<p class="small"><a href="../course/">Engineering courses</a></p>',
  });
}

function renderChapter(c, chapter, index) {
  const ctx = { file: path.join(c.dir, 'topics.json'), cards: new Map(), links: new Set() };
  const paragraphs = value => value.trim().split(/\n\s*\n/).map(s => `<p>${L.inline(s, ctx)}</p>`).join('\n');
  const reveal = (labelHtml, value) => DS.render('disclosure', 'plain', { labelHtml, bodyHtml: paragraphs(value) });
  const next = c.chapters[index + 1];
  const nav = chapter.lessons.map((lesson, i) => `<li><a href="#lesson-${i + 1}">${L.esc(lesson.title)}</a> <span class="small" data-practice-nav="${lesson.key}"></span></li>`).join('');
  const chooser = chapter.reviewPath && DS.render('disclosure', 'plain', {
    labelHtml: `<span data-exercise-position>All ${chapter.lessons.length} exercises</span>`,
    bodyHtml: `<nav aria-label="In this chapter"><ol>${nav}</ol></nav>
          <p>${L.esc(chapter.intro)}</p>
          <p class="small">Practice chapter ${index + 1} of ${c.chapters.length} · <a href="./#practice-chapters">Course outline</a></p>`
  });
  const move = i => {
    const last = i === chapter.lessons.length - 1;
    const back = i ? { text: '← Previous', href: '#lesson-' + i } : { text: 'Course outline', href: './#practice-chapters' };
    const forward = !last ? { text: 'Next exercise →', href: '#lesson-' + (i + 2) }
      : next ? { text: 'Next chapter →', href: next.slug + '.html' } : { text: 'Final project →', href: 'final-project.html' };
    return `<nav class="exercise-nav" aria-label="Exercise ${i + 1} navigation">
        ${DS.render('action', 'text', back)}
        ${DS.render('action', 'primary', forward)}
      </nav>`;
  };
  const lessons = chapter.lessons.map((lesson, i) => `<section aria-labelledby="lesson-${i + 1}"${lesson.hints ? ' data-coached' : ''}>
      <h2 id="lesson-${i + 1}" data-practice-heading="${lesson.key}">${L.esc(lesson.title)}</h2>
      ${paragraphs(lesson.explanation)}${lesson.diagram ? diagram(c, lesson.diagram, ctx.file, lesson.prediction) : ''}
      ${chapter.reviewPath ? `<div class="exercise-task"><h3>Your turn</h3>${paragraphs(lesson.exercise)}</div>` : `<h3>Worked example</h3>${paragraphs(lesson.example)}${lesson.sql ? sqlExercise({ type: 'code', text: lesson.sql }, ctx, lesson.queries) : ''}
      <h3>Try it</h3>${paragraphs(lesson.exercise)}`}${(lesson.hints || []).map((hint, n) => `\n      ${reveal(lesson.hints.length === 1 && chapter.reviewPath ? 'Get a hint' : `Hint ${n + 1}`, hint)}`).join('')}${chapter.reviewPath ? reveal('See a worked example', lesson.example) : ''}
      <details class="recall"><summary>Compare your answer</summary>${paragraphs(lesson.answer)}${lesson.kotlin ? require('./code-snippet').renderSnippet(lesson.kotlin, 'kotlin') : ''}${lesson.selfCheck ? `<p class="retry"><strong>Check your answer.</strong> ${L.esc(lesson.selfCheck)}</p>` : ''}</details>${lesson.transfer ? `\n      <h3>Change one thing</h3>${paragraphs(lesson.transfer.prompt)}${reveal('Check your reasoning', lesson.transfer.answer)}` : ''}
      <label class="small" hidden data-practice-control><input type="checkbox" data-practice-item="${lesson.key}"> I attempted the exercise and compared my answer</label>${chapter.reviewPath ? move(i) : ''}${relatedReading(`course/${c.id}/${chapter.slug}#lesson-${i + 1}`)}
      <p class="small">Source · <a href="${L.esc(lesson.source)}">${L.esc(lesson.sourceTitle)}</a></p>${returnToLesson(c, lesson.key)}
    </section>`).join('\n');
  return L.page({
    title: `${chapter.title} · ${c.meta.title}`, description: chapter.intro || chapter.lessons[0].explanation.split('\n')[0],
    canonical: `${L.SITE}/course/${c.id}/${chapter.slug}`, base: '../../', current: 'courses', feed: false,
    styles: chapter.reviewPath ? ['../../labs/agent-review/article.css', '../../labs/agent-review/chapters.css'] : [],
    script: ['../progress-index.js', '../course.js', ...(chapter.lessons.some(l => l.sql) ? ['../../labs/sql/lesson.js'] : [])],
    footer: '<p class="small"><a href="./">Course outline</a> · <a href="../">All courses</a></p>',
    body: `<article class="puzzle course-top wrap narrow" data-practice-course="${c.id}"${chapter.reviewPath ? ' data-review-path' : ''}>
      ${chapter.reviewPath ? `<header class="exercise-header">
        <h1>${L.esc(chapter.title)}</h1>
        <a href="./">LLM course</a>
        ${chooser}
        <p class="small" role="status" data-practice-status></p>
      </header>` : `<p class="lesson-context"><a href="../">Courses</a><span aria-hidden="true">/</span><a href="./">${L.esc(c.meta.title)}</a></p>
      <p class="eyebrow">Practice chapter ${index + 1} of ${c.chapters.length}</p><h1>${L.esc(chapter.title)}</h1>${chapter.intro ? `<p class="lede">${L.esc(chapter.intro)}</p>` : ''}
      <p class="small" role="status" data-practice-status></p>
      <nav aria-label="In this chapter"><ol>${nav}</ol></nav>`}
      ${lessons}${chapter.reviewPath ? '' : `
      <nav class="pager" aria-label="Chapter navigation"><a class="button" href="./#practice-chapters">Course outline</a>
        <a class="button primary" href="${next ? next.slug + '.html' : 'final-project.html'}">${next ? L.esc(next.title) : c.project.module ? 'Review the ' + c.projectLabel : 'Start the final project'} →</a></nav>`}
    </article>`
  });
}

function renderProject(c) {
  const p = c.project;
  const list = items => items.map(item => `<li>${L.esc(item)}</li>`).join('\n');
  return L.page({
    title: `${p.title} · ${c.projectLabel} · ${c.meta.title}`, description: p.brief,
    canonical: `${L.SITE}/course/${c.id}/final-project`, base: '../../', current: 'courses', feed: false, script: ['../progress-index.js', '../course.js'],
    footer: '<p class="small"><a href="./">Course outline</a> · <a href="../">All courses</a></p>',
    body: `<article class="wrap narrow section" data-practice-course="${c.id}">
      <p class="eyebrow"><a href="./">${L.esc(c.meta.title)}</a> · ${c.projectLabel}</p>
      <h1>${L.esc(p.title)}</h1>
      <p class="lede">${L.esc(p.brief)}</p>
      <h2>Before you start</h2><p>${L.esc(p.prerequisites)}</p><p>${L.esc(p.setup)}</p>
      <h2>Run the investigation</h2><ol>${list(p.steps)}</ol>
      <h2>Evidence to keep</h2><ul>${list(p.evidence)}</ul>
      <details class="course-extras"><summary>Compare with a worked review</summary>
        ${p.worked.map(example => `<p>${L.esc(example)}</p>`).join('\n')}
      </details>
      <h2>Change one assumption</h2><p>${L.esc(p.variation)}</p>
      <details class="course-extras"><summary>Check your reasoning</summary><p>${L.esc(p.solution)}</p></details>
      <label hidden data-practice-control><input type="checkbox" data-practice-item="final-project"> I completed the project and compared my evidence with the worked review</label>
      <p class="small" role="status" data-practice-status></p>
      ${returnToLesson(c, 'final-project')}<p class="actions"><a class="button" href="./">Return to course outline</a></p>
    </article>`
  });
}

function build() {
  const out = new Map();
  const terms = L.privateTerms();
  const cs = courses();
  for (const c of cs) for (const p of c.puzzles) out.set(path.join(OUT, c.id, `${p.slug}.html`), renderPuzzle(c, p, terms));
  for (const c of cs) out.set(path.join(OUT, c.id, 'index.html'), renderOverview(c));
  for (const c of cs) out.set(path.join(OUT, c.id, `${c.id}-obsidian.zip`), X.zip(X.vault(c, blocks(c.id))));
  for (const c of cs) c.meta.modules.forEach((_, k) => out.set(path.join(OUT, c.id, `check-${k + 1}.html`), renderCheck(c, k)));
  for (const c of cs) {
    c.chapters.forEach((ch, i) => out.set(path.join(OUT, c.id, ch.slug + '.html'), renderChapter(c, ch, i)));
    out.set(path.join(OUT, c.id, 'final-project.html'), renderProject(c));
  }
  for (const [file, html] of require('./build-labs').labPages()) out.set(file, html);
  const made = path.join(SRC, 'how-its-made.md');
  if (fs.existsSync(made)) out.set(path.join(OUT, 'how-its-made.html'), renderMethod(made));
  if (cs.length) out.set(path.join(OUT, 'index.html'), renderIndex(cs));
  if (cs.length) out.set(path.join(OUT, 'me.html'), renderMe(cs));
  const sample = cs.find(c => c.id === 'system-design');
  if (sample) out.set(path.join(L.ROOT, 'design-system', 'index.html'), designSystemPage(sample));
  out.set(path.join(L.ROOT, 'automatyzacja', 'index.html'), require('./build-automation').automationPage());
  out.set(path.join(L.ROOT, 'automatyzacja', 'nl', 'index.html'), require('./build-automation').automationPage('nl'));
  out.set(path.join(L.ROOT, 'automatyzacja', 'case-study', 'index.html'), require('./build-automation').casePage());
  const { WORKSHOP_PATH, workshopPage } = require('./build-workshop');
  out.set(path.join(L.ROOT, WORKSHOP_PATH, 'index.html'), workshopPage());
  if (require('./build-automation').BRAND_PAGE_PUBLIC) out.set(path.join(L.ROOT, 'automatyzacja', 'marka', 'index.html'), require('./build-automation').brandPage());
  const home = path.join(L.ROOT, 'index.html');
  const source = fs.readFileSync(home, 'utf8');
  const header = /<!-- Design system header -->[\s\S]*?<!-- End design system header -->/g;
  if ([...source.matchAll(header)].length !== 1) throw new Error('The homepage needs one design system header section.');
  const paths = /<!-- Course paths -->[\s\S]*?<!-- End course paths -->/g;
  if ([...source.matchAll(paths)].length !== 1) throw new Error('Missing course paths in homepage.');
  const { html, count } = require('./catalogue').homeCoursePaths();
  const panel = `<!-- Course paths -->
          <nav aria-label="Course paths">
            <ul class="home-course-paths">
              ${html}
            </ul>
          </nav>
          <a class="home-course-all" href="course/">All ${count} courses</a>
          <!-- End course paths -->`;
  // Keep the portfolio translations hand-written, with one common header and reciprocal language metadata.
  const variants = { en: '/', pl: '/pl/', nl: '/nl/', 'x-default': '/' };
  const alternates = Object.entries(variants).map(([code, route]) =>
    `  <link rel="alternate" hreflang="${code}" href="${L.SITE}${route}">`).join('\n');
  for (const lang of ['en', 'pl', 'nl']) {
    const file = lang === 'en' ? home : path.join(L.ROOT, lang, 'index.html');
    const page = lang === 'en' ? source.replace(paths, () => panel) : fs.readFileSync(file, 'utf8');
    const canonical = `  <link rel="canonical" href="${L.SITE}${variants[lang]}">`;
    if (!page.includes(canonical) || [...page.matchAll(header)].length !== 1) throw new Error('Invalid homepage markup in ' + file);
    const menu = DS.render('site-header', 'menu', { base: lang === 'en' ? '' : '../', home: true, lang });
    out.set(file, page.replace(/^  <link rel="alternate" hreflang="[^"]+" [^>]+>\n/gm, '')
      .replace(canonical, () => canonical + '\n' + alternates)
      .replace(header, () => `<!-- Design system header -->\n  ${menu}\n  <!-- End design system header -->`));
  }
  // Static studies and lab pages share the header without rewriting their evidence or scripts.
  for (const route of [
    'measured/index.html', 'measured/findings/index.html', 'measured/001-caveman/index.html',
    'measured/004-ai-written-tests/index.html', 'measured/004-ai-written-tests/trace-spec.html',
    'measured/004-ai-written-tests/trace-mutation.html', 'labs/tls-pinning/index.html',
    'labs/kafka-replay/handoff.html', 'labs/kafka-replay/rebuild.html', 'labs/kafka-replay/receipt.html',
  ]) {
    const file = path.join(L.ROOT, route);
    const original = fs.readFileSync(file, 'utf8');
    const base = '../'.repeat(route.split('/').length - 1);
    const current = route.startsWith('measured/') ? 'articles' : 'courses';
    const match = /<header class="site-header[^>]*>[\s\S]*?<\/header>/g;
    if ([...original.matchAll(match)].length !== 1) throw new Error('Missing or repeated header in ' + route);
    out.set(file, original.replace(match, () => DS.render('site-header', 'menu', { base, current })));
  }
  // Every course page loads this first: each course's puzzle slugs in order, so progress is saved by slug and
  // survives puzzles being inserted; plus the old orders, to migrate progress saved by number.
  const legacyFile = path.join(L.ROOT, '_course', 'progress-legacy.json');
  const legacy = fs.existsSync(legacyFile) ? JSON.parse(fs.readFileSync(legacyFile, 'utf8')).courses : {};
  if (cs.length) out.set(path.join(OUT, 'progress-index.js'), `// Generated by scripts/build-course.js.\nwindow.COURSE_INDEX = ${JSON.stringify({ cur: Object.fromEntries(cs.map(c => [c.id, c.puzzles.map(p => p.slug.replace(/^\d+-/, ''))])), practice: Object.fromEntries(cs.map(c => [c.id, c.practice])), legacy })};\n`);
  return require('./canonical-links').normalizePages(out, L.SITE);
}

function main() {
  const check = process.argv.includes('--check');
  const out = build();
  if (process.exitCode) process.exit(1);
  const existing = fs.existsSync(OUT) ? fs.readdirSync(OUT, { recursive: true }).map(f => path.join(OUT, f)).filter(f => f.endsWith('.html')) : [];
  const stale = existing.filter(f => !out.has(f));
  const changed = [...out].filter(([f, h]) => !fs.existsSync(f) || !fs.readFileSync(f).equals(Buffer.isBuffer(h) ? h : Buffer.from(h))).map(([f]) => f);
  if (check) {
    if (changed.length || stale.length) {
      console.error('course/ is out of date. Run: npm run build:course');
      [...changed, ...stale].forEach(f => console.error(`  ${path.relative(L.ROOT, f)}`));
      process.exit(1);
    }
    console.log(`course/ is up to date (${out.size} pages).`);
    return;
  }
  for (const [f, h] of out) { fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, h); }
  for (const f of stale) fs.unlinkSync(f);
  console.log(`Built ${[...out.keys()].filter(f => f.endsWith('.html')).length} course pages and ${[...out.keys()].filter(f => f.endsWith('.zip')).length} Obsidian vaults.`);
}

module.exports = { courseUrls, build };
if (require.main === module) main();
