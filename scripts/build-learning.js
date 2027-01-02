#!/usr/bin/env node
'use strict';

// Builds the learning log from _learning/*.md into learning/*.html and updates sitemap.xml.
// Deliberately small Markdown parser; Highlight.js colours code at build time. It fails
// loudly on anything it would get wrong.
//
//   node scripts/build-learning.js           write the pages
//   node scripts/build-learning.js --check   exit 1 if the pages are out of date (used by the tests)

const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const SRC = path.join(ROOT, '_learning');
const OUT = path.join(ROOT, 'learning');
const SITE = 'https://pachulski.dev';
// Anonymous, cookie-free visit counts (goatcounter.com). The no-JS pages load a 1×1 image; course.js sends its own.
const GOATCOUNTER = 'https://tronk12.goatcounter.com';
const STATUSES = ['seedling', 'budding', 'evergreen'];
const REQUIRED = ['The gap', 'The click', 'How I checked it', 'Check yourself', 'Sources'];

// The site is public, the notes it comes from are not. Anything that looks like a ticket key
// stops the build. Add your own terms, one per line, to _learning/.private-terms (git-ignored).
const TICKET_KEY = /\b[A-Z][A-Z0-9]{1,9}-\d{1,6}\b/g;
const NOT_TICKETS = new Set(['UTF', 'SHA', 'ISO', 'RFC', 'WCAG', 'ES', 'JSR', 'JEP', 'KT', 'CVE', 'MD', 'HTTP']);

const esc = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

function fail(file, msg) {
  console.error(`${path.relative(ROOT, file)}: ${msg}`);
  process.exitCode = 1;
}

// ─── Parsing ──────────────────────────────────────────────────────────────

function parseFrontmatter(text, file) {
  const m = text.match(/^---\n([\s\S]*?)\n---\n/);
  if (!m) throw new Error(`${file}: missing --- frontmatter ---`);
  const meta = {};
  for (const line of m[1].split('\n')) {
    if (!line.trim()) continue;
    const kv = line.match(/^(\w+):\s*(.*)$/);
    if (!kv) throw new Error(`${file}: cannot read frontmatter line "${line}"`);
    let v = kv[2].trim();
    if (v.startsWith('[') && v.endsWith(']')) v = v.slice(1, -1).split(',').map(s => s.trim()).filter(Boolean);
    meta[kv[1]] = v;
  }
  return { meta, body: text.slice(m[0].length) };
}

function inline(s, ctx) {
  const codes = [];
  s = s.replace(/`([^`]+)`/g, (_, c) => { codes.push(c); return `\u0000${codes.length - 1}\u0000`; });
  s = esc(s);
  s = s.replace(/\[\[([a-z0-9-]+)(?:\|([^\]]+))?\]\]/g, (_, slug, label) => {
    const target = ctx.cards.get(slug);
    if (!target) { fail(ctx.file, `links to unknown card [[${slug}]]`); return label || slug; }
    ctx.links.add(slug);
    return `<a href="${slug}.html">${label || esc(target.meta.title)}</a>`;
  });
  s = s.replace(/\[([^\]]+)\]\((https?:\/\/[^)\s]+)\)/g, (_, t, u) => `<a href="${u.replace(/^https:\/\/pachulski\.dev(?=\/labs\/)/, '')}">${t}</a>`);
  s = s.replace(/\*\*([^*]+)\*\*/g, '<b>$1</b>').replace(/(^|[^*])\*([^*\s][^*]*)\*/g, '$1<em>$2</em>');
  return s.replace(/\u0000(\d+)\u0000/g, (_, i) => `<code>${esc(codes[i])}</code>`);
}

// Splits the body into ## sections, each a list of blocks.
function parseBody(body, ctx) {
  const sections = [];
  let cur = null;
  const lines = body.split('\n');
  for (let i = 0; i < lines.length; i++) {
    const line = lines[i];
    if (/^#\s/.test(line) || /^#{4,}\s/.test(line)) throw new Error(`${ctx.file}: only ## and ### headings are supported`);
    if (/^\|/.test(line)) {
      // A simple table: header row, a |---| row, then body rows. No alignment, no nesting.
      const rows = [line];
      while (i + 1 < lines.length && /^\|/.test(lines[i + 1])) rows.push(lines[++i]);
      const cells = r => r.trim().replace(/^\||\|$/g, '').split('|').map(c => c.trim());
      if (rows.length < 3 || !/^\|[\s:|-]+\|$/.test(rows[1].trim())) throw new Error(`${ctx.file}: a table needs a header row and a |---| row`);
      if (!cur) throw new Error(`${ctx.file}: text before the first ## heading`);
      cur.blocks.push({ type: 'table', head: cells(rows[0]), rows: rows.slice(2).map(cells) });
      continue;
    }
    const h2 = line.match(/^##\s+(.+)$/);
    if (h2) { cur = { title: h2[1].trim(), blocks: [] }; sections.push(cur); continue; }
    if (!line.trim()) continue;
    if (!cur) throw new Error(`${ctx.file}: text before the first ## heading`);
    if (line.startsWith('```')) {
      const lang = line.slice(3).trim();
      const code = [];
      while (++i < lines.length && !lines[i].startsWith('```')) code.push(lines[i]);
      if (i >= lines.length) throw new Error(`${ctx.file}: unclosed code fence`);
      cur.blocks.push({ type: 'code', lang, text: code.join('\n') });
      continue;
    }
    const h3 = line.match(/^###\s+(.+)$/);
    if (h3) { cur.blocks.push({ type: 'h3', text: h3[1] }); continue; }
    const li = line.match(/^(-|\d+\.)\s+(.*)$/);
    if (li) {
      const ordered = li[1] !== '-';
      const items = [li[2]];
      while (i + 1 < lines.length && /^(-|\d+\.)\s+/.test(lines[i + 1])) items.push(lines[++i].replace(/^(-|\d+\.)\s+/, ''));
      cur.blocks.push({ type: ordered ? 'ol' : 'ul', items });
      continue;
    }
    if (/^\s+\S/.test(line)) throw new Error(`${ctx.file}: nested lists and indented blocks are not supported`);
    const para = [line];
    while (i + 1 < lines.length && lines[i + 1].trim() && !/^(#|```|-\s|\d+\.\s|\|)/.test(lines[i + 1])) para.push(lines[++i]);
    cur.blocks.push({ type: 'p', text: para.join(' ') });
  }
  return sections;
}

function renderBlocks(blocks, ctx, { recall = false } = {}) {
  return blocks.map(b => {
    if (b.type === 'p') return `<p>${inline(b.text, ctx)}</p>`;
    if (b.type === 'h3') return `<h3>${inline(b.text, ctx)}</h3>`;
    if (b.type === 'code') return require('./code-snippet').renderSnippet(b.text, b.lang);
    if (b.type === 'table') return `<div class="table-wrap"><table><thead><tr>${b.head.map(h => `<th scope="col">${inline(h, ctx)}</th>`).join('')}</tr></thead><tbody>${b.rows.map(r => `<tr>${r.map((c, k) => k === 0 ? `<th scope="row">${inline(c, ctx)}</th>` : `<td>${inline(c, ctx)}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
    if (recall) {
      // "Question::Answer" — the same syntax Obsidian's Spaced Repetition plugin reads.
      return b.items.map(it => {
        const [q, a] = it.split('::');
        if (!a) { fail(ctx.file, `"Check yourself" item needs Question::Answer: ${it}`); return ''; }
        return `<details class="recall"><summary>${inline(q.trim(), ctx)}</summary><p>${inline(a.trim(), ctx)}</p></details>`;
      }).join('\n');
    }
    return `<${b.type}>${b.items.map(it => `<li>${inline(it, ctx)}</li>`).join('')}</${b.type}>`;
  }).join('\n');
}

// ─── Checks ───────────────────────────────────────────────────────────────

function privateTerms() {
  const f = path.join(SRC, '.private-terms');
  if (!fs.existsSync(f)) return [];
  return fs.readFileSync(f, 'utf8').split('\n').map(s => s.trim()).filter(s => s && !s.startsWith('#'));
}

function checkCard(card, terms) {
  const { meta, sections, file, raw } = card;
  for (const k of ['title', 'date', 'status', 'summary']) if (!meta[k]) fail(file, `frontmatter needs ${k}`);
  if (meta.date && !/^\d{4}-\d{2}-\d{2}$/.test(meta.date)) fail(file, 'date must be YYYY-MM-DD');
  if (meta.status && !STATUSES.includes(meta.status)) fail(file, `status must be one of ${STATUSES.join(', ')}`);
  if (!Array.isArray(meta.tags) || !meta.tags.length) fail(file, 'frontmatter needs tags: [a, b]');
  if (meta.review && !/^F[0-9]{2,3}$/.test(meta.review)) fail(file, 'invalid review campaign code');
  const titles = sections.map(s => s.title);
  for (const r of REQUIRED) if (!titles.includes(r)) fail(file, `missing section "## ${r}"`);
  const sources = sections.find(s => s.title === 'Sources');
  if (sources && !sources.blocks.some(b => b.items && b.items.some(i => /\]\(https:\/\//.test(i)))) {
    fail(file, 'Sources needs at least one https link');
  }
  for (const m of raw.matchAll(TICKET_KEY)) {
    if (!NOT_TICKETS.has(m[0].split('-')[0])) fail(file, `looks like a ticket key, keep it out of public notes: ${m[0]}`);
  }
  for (const t of terms) if (raw.toLowerCase().includes(t.toLowerCase())) fail(file, `contains a private term from .private-terms: ${t}`);
}

// ─── Pages ────────────────────────────────────────────────────────────────

const FAVICON = `data:image/svg+xml,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'><rect width='32' height='32' rx='4' fill='%231B1F24'/><text x='16' y='21.5' font-family='Georgia,serif' font-size='14' font-weight='700' fill='%23F6F3EC' text-anchor='middle'>MP</text></svg>`;

function page({ alternates = {}, archive = false, title, description, canonical, body, imageWidth = 1200, imageHeight = 630, image = `${SITE}/og-image.png`, imageAlt = 'Mateusz Pachulski – Senior Android &amp; KMP Engineer', base = '../', current = 'learning', feed = true, footer, script, styles = [], styleVersion, portalHeader, lang = 'en', analyticsImage = true }) {
  const snippets = body.includes('data-code-snippet');
  const scripts = [...(script ? [].concat(script) : []), ...(snippets ? [base + 'snippets.js'] : [])];
  if (body.includes('data-cache-replay=')) scripts.push(base + 'labs/trip-receipts/cache.js?v=7');
  if (lang === 'en') scripts.push('/menu.js');
  const header = portalHeader || require('./design-system').render('site-header', 'menu', { base, current });
  return `<!DOCTYPE html>
<!-- Generated by scripts/build-learning.js from _learning/. Edit the Markdown, not this file. -->
<html lang="${esc(lang)}">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <meta name="description" content="${esc(description)}">
  <meta name="author" content="Mateusz Pachulski">${archive ? '\n  <meta name="robots" content="noindex,follow">' : ''}
  <meta property="og:title" content="${esc(title)}">
  <meta property="og:description" content="${esc(description)}">
  <meta property="og:type" content="article">
  <meta property="og:url" content="${canonical}">
  <meta property="og:site_name" content="Mateusz Pachulski">
  <meta property="og:image" content="${image}">
  <meta property="og:image:width" content="${imageWidth}">
  <meta property="og:image:height" content="${imageHeight}">
  <meta property="og:image:alt" content="${imageAlt}">
  <meta name="twitter:card" content="summary_large_image">
  <meta http-equiv="X-Content-Type-Options" content="nosniff">
  <meta name="referrer" content="strict-origin-when-cross-origin">
  <meta http-equiv="Content-Security-Policy" content="default-src 'self'; script-src ${(scripts.length || analyticsImage) ? "'self'" : "'none'"}; style-src 'self'; font-src 'self'; img-src 'self' data: ${GOATCOUNTER}; connect-src 'none'; base-uri 'self'; object-src 'none'; form-action 'none'">
  <title>${esc(title)}</title>
  <link rel="canonical" href="${canonical}">${Object.entries(alternates).map(([code, url]) => `\n  <link rel="alternate" hreflang="${esc(code)}" href="${esc(url)}">`).join('')}
${feed ? `  <link rel="alternate" type="application/atom+xml" title="Mateusz Pachulski – Articles" href="${base}learning/feed.xml">\n` : ''}  <link rel="icon" href="${FAVICON}">
  <link rel="preload" as="font" type="font/woff2" href="${base}fonts/atkinson-hyperlegible-next-var.woff2" crossorigin>
  <link rel="preload" as="font" type="font/woff2" href="${base}fonts/literata-600.woff2" crossorigin>
  <link rel="stylesheet" href="${base}style.css${lang === 'en' ? '?v=nav-1' : styleVersion ? `?v=${encodeURIComponent(styleVersion)}` : ''}">${styles.map(href => `\n  <link rel="stylesheet" href="${esc(href)}">`).join('')}${scripts.map(src => `\n  <script src="${src}" defer></script>`).join('')}
</head>
<body${portalHeader || lang === 'en' ? ' class="portal-ui"' : ''}>
  <a class="skip-link" href="#main">${lang === 'pl' ? 'Przejdź do treści' : lang === 'nl' ? 'Naar de inhoud' : 'Skip to content'}</a>

  ${header}

  <main id="main">
${body}
  </main>${analyticsImage ? `\n  ${script ? '' : '<script src="/count-views.js" defer></script>'}<noscript><img class="gc" src="${GOATCOUNTER}/count?p=${encodeURIComponent(new URL(canonical).pathname)}" alt="" width="1" height="1"></noscript>` : ''}

  <footer class="site-footer">
    <div class="wrap footer-inner">
${footer || `      <p class="small">Drafted with AI from my own learning sessions. Each article says what I checked myself.</p>
      <p class="small"><a href="./">All articles</a> · <a href="feed.xml">Feed</a> · <a href="../">pachulski.dev</a></p>`}${['pl','nl'].includes(lang) && !analyticsImage ? `
      <details id="statystyki" class="course-extras small" data-ui="disclosure" data-variant="plain">
        <summary>${lang === 'nl' ? 'Privacy' : 'Prywatność'}</summary>
        ${lang === 'nl' ? '<p>Met <a href="https://www.goatcounter.com/help/privacy" rel="noreferrer">GoatCounter</a> meet ik hoe bezoekers hier komen, welke links ze openen en hoe ze het voorbeeld gebruiken. Ik zie ook de regio bij benadering, taal, browser en schermbreedte. De statistieken bevatten geen berichttekst en gebruiken geen cookies.</p>' : '<p>W <a href="https://www.goatcounter.com/help/privacy" rel="noreferrer">GoatCounter</a> widzę źródła odwiedzin, kliknięcia i użycie przykładów, a także przybliżony region, język, przeglądarkę i szerokość ekranu. Statystyki działają bez plików cookie. Nie obejmują treści wiadomości.</p>'}
        <span id="services-control" hidden><button type="button" class="button" data-ui="action" data-variant="secondary" id="services-optout">${lang === 'nl' ? 'Statistieken uitschakelen' : 'Wyłącz statystyki'}</button> <span id="services-opt-status" role="status"></span></span>
      </details>` : ''}
    </div>
  </footer>
</body>
</html>
`;
}

function relatedLessons(slug) {
  const { articles, lessonDetails } = require('./content-map');
  const { lessons } = articles.find(item => item.href === 'learning/' + slug);
  if (!lessons.length) return '';
  const list = lessons.map(href => {
    const { title, course } = lessonDetails(href);
    return `<li><a href="../${esc(href)}">${esc(title)}</a> <span class="small">· ${esc(course)}</span></li>`;
  });
  return `      <section class="article-lessons" aria-labelledby="related-lessons">
        <h2 id="related-lessons">Related lessons</h2>
        <ul>${list.join('')}</ul>
      </section>`;
}

function cardPage(card, ctx, backlinks) {
  const { meta, sections } = card;
  const orders = meta.example === 'orders';
  const parking = card.slug === 'the-901st-second';
  const guide = card.slug === 'review-a-coding-agent';
  const handoff = card.slug === 'agent-handoff';
  const agentReview = (parking || guide || handoff) && require('./agent-review');
  const body = sections.map(s => {
    const id = s.title.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
    const headline = handoff && s.title === 'The gap' ? 'Would you follow the previous note?' :
      handoff && s.title === 'The click' ? 'Where did the two runs diverge?' :
      parking && s.title === 'The gap' ? 'Would you accept this change?' :
      parking && s.title === 'The click' ? 'Where did the second go?' :
      orders && s.title === 'The gap' ? 'The line that never ran for the shoes' :
      orders && s.title === 'The click' ? 'How the jacket’s status ended up on the shoes' : s.title;
    const supplement = s.title === 'Check yourself' && guide ? agentReview.tools() :
      s.title === 'Check yourself' && parking ? agentReview.chaptersHtml() :
      '';
    return supplement + `      <section aria-labelledby="${id}"${guide && id === 'from-request-to-release' ? ' id="photo-files"' : ''}>
        <h2 id="${id}">${inline(headline, ctx)}</h2>
${guide && id === 'a-15-minute-practice-interview' ? require('./mock-interview')() : ''}${renderBlocks(s.blocks, ctx, { recall: s.title === 'Check yourself' })}${guide && id === 'a-15-minute-practice-interview' ? agentReview.workedInterview() : guide && id === 'from-request-to-release' ? agentReview.featureJourney() : ''}
      </section>`;
  }).join('\n');
  const back = backlinks.length
    ? `      <section aria-labelledby="linked">
        <h2 id="linked">Linked from</h2>
        <ul>${backlinks.map(c => `<li><a href="${c.slug}.html">${esc(c.meta.title)}</a></li>`).join('')}</ul>
      </section>\n` : '';
  return page({
    title: `${meta.title} – Articles – Mateusz Pachulski`,
    description: meta.summary,
    canonical: `${SITE}/learning/${card.slug}`,
    image: `${SITE}/learning/og/${card.slug}.png`,
    imageAlt: esc(meta.title),
    script: guide ? ['../labs/agent-review/study.js','../labs/agent-review/interview.js','/count-views.js'] : parking || handoff ? [handoff ? '../labs/agent-review/handoff.js' : '../labs/agent-review/clock.js','/count-views.js'] : undefined,
    styles: agentReview ? ['../labs/agent-review/article.css',...(guide ? ['../labs/agent-review/interview.css'] : [])] : orders ? ['../labs/trip-receipts/story.css?v=4','../labs/trip-receipts/lookup.css?v=7'] : [],
    body: `    <article class="card wrap engineering-article ${orders ? 'example-note' : 'narrow'}${guide ? ' agent-guide' : agentReview ? ' agent-example' : ''}">
      <nav class="lesson-context" aria-label="Breadcrumb"><a href="../">Home</a><span aria-hidden="true">/</span><a href="./">Articles</a></nav>${orders ? '\n      ' + require('./shop-example')(meta) : ''}
      <p class="eyebrow"><time datetime="${meta.date}">${meta.date}</time> · <span class="status status-${meta.status}">${meta.status}</span> · ${meta.tags.map(esc).join(', ')}</p>
${orders ? '' : `      <h1>${esc(meta.title)}</h1>
      <p class="lede">${inline(meta.summary, ctx)}</p>` }
${guide ? agentReview.intro(true) + require('./agent-workshop').workshop() : handoff ? agentReview.receiveHandoff() : parking ? agentReview.replay() + agentReview.intro(false) : ''}${body}
${relatedLessons(card.slug)}
${back}${meta.review ? `      <section aria-labelledby="more-notes">
        <h2 id="more-notes">Follow new articles</h2>
        <p>Get new <a href="./">articles</a> in your reader with the <a href="feed.xml" type="application/atom+xml">Atom feed</a>, or <a href="https://github.com/trOnk12">follow Mateusz on GitHub</a>.</p>
        <p>Need a second pair of eyes on one flow in your app? <a href="../#contact">Describe the failing step in English</a> or see the review in <a hreflang="pl" href="../automatyzacja/?utm_content=${meta.review}">Polish</a> or <a hreflang="nl" href="../automatyzacja/nl/?utm_content=${meta.review}">Dutch</a>.</p>
      </section>
` : ''}    </article>`,
  });
}

function indexPage() {
  const { render } = require('./design-system');
  const { articles, experiments, topics } = require('./content-map');
  const rows = entries => entries.map(item => {
    const href = item.type === 'article' ? item.href.slice('learning/'.length) : '../' + item.href;
    const date = new Date(item.date).toLocaleDateString('en-GB', {
      day: 'numeric', month: 'short', year: 'numeric', timeZone: 'UTC',
    });
    return `        <li class="log-entry" data-topics="${esc(item.topics.join(' '))}" data-format="${item.type}">
          <p class="log-date"><time datetime="${item.date}">${date}</time></p>
          <div class="log-body">
            <h3><a href="${esc(href)}">${esc(item.title)}</a></h3>
            <p>${esc(item.summary)}</p>
            <p class="small">${item.tags.map(esc).join(' · ')}</p>
          </div>
        </li>`;
  }).join('\n');
  return page({
    title: 'Articles and experiments – Mateusz Pachulski',
    description: 'Engineering articles and experiments on Android, Kotlin, accessibility, AI tools and backend systems. Follow a bug, inspect the evidence and test the fix.',
    canonical: `${SITE}/learning/`,
    script: ['filter.js', '/count-views.js'],
    body: `    <div class="wrap article-index">
      <h1>Articles</h1>
      <p class="lede">Trace a bug from the first symptom to the fix. Compare AI tools in <a href="../measured/">Measured experiments</a> or try a <a href="../course/#labs">hands-on lab</a>.</p>
      <noscript>${render('section-nav', 'links', {label: 'Browse by format', links: [
        { text: 'Articles', href: '#articles' }, { text: 'Experiments', href: '#experiments' },
      ]})}</noscript>
      <div id="article-filters" role="search" aria-label="Articles and experiments" hidden>
        ${render('search-field', 'search', { id: 'article-search', label: 'Search articles and experiments', placeholder: 'Try MCP, TalkBack or Gradle', maxLength: 100 })}
        <label>Topic<select id="article-topic">
          <option value="">All topics</option>
          ${Object.entries(topics).map(([id, name]) => `<option value="${id}">${esc(name)}</option>`).join('\n          ')}
        </select></label>
        <label>Format<select id="article-format">
          <option value="">All formats</option>
          <option value="article">Articles</option>
          <option value="experiment">Experiments</option>
        </select></label>
        ${render('action', 'secondary', { text: 'Clear filters' })}
      </div>
      ${render('status', 'idle', { id: 'article-status' })}
      <section id="articles" aria-labelledby="articles-heading">
        <h2 id="articles-heading">Engineering articles</h2>
        <ol class="log">
${rows(articles)}
        </ol>
      </section>
      <section id="experiments" aria-labelledby="experiments-heading">
        <h2 id="experiments-heading">Measured experiments</h2>
        <ol class="log">
${rows(experiments)}
        </ol>
      </section>
      <p class="small">Follow new articles with the <a href="feed.xml" type="application/atom+xml">Atom feed</a> or <a href="https://github.com/trOnk12">follow me on GitHub</a>.</p>
    </div>`,
  });
}

function sitemap(cards) {
  const urls = [
    { loc: `${SITE}/`, freq: 'monthly', prio: '1.0' },
    { loc: `${SITE}/pl/`, freq: 'monthly', prio: '1.0' },
    { loc: `${SITE}/nl/`, freq: 'monthly', prio: '1.0' },
    { loc: `${SITE}/learning/`, freq: 'weekly', prio: '0.8' },
    { loc: `${SITE}/korepetycje/`, freq: 'monthly', prio: '0.9' },
    { loc: `${SITE}/automatyzacja/`, freq: 'monthly', prio: '0.9' },
    ...(require('./build-automation').BRAND_PAGE_PUBLIC ? [{ loc: `${SITE}/automatyzacja/marka/`, freq: 'monthly', prio: '0.8' }] : []),
    { loc: `${SITE}/automatyzacja/nl/`, freq: 'monthly', prio: '0.9' },
    { loc: `${SITE}/measured/`, freq: 'weekly', prio: '0.8' },
    ...fs.readdirSync(path.join(ROOT, 'measured'), { withFileTypes: true })
      .filter(d => d.isDirectory() && fs.existsSync(path.join(ROOT, 'measured', d.name, 'index.html')))
      .map(d => d.name).sort().reverse().map(name => ({ loc: `${SITE}/measured/${name}/`, freq: 'monthly', prio: '0.7' })),
    // Standalone pages outside the course list and the Measured index pages.
    ...[
      'design-system/',
      'measured/004-ai-written-tests/trace-mutation.html',
      'measured/004-ai-written-tests/trace-spec.html',
    ].map(route => ({ loc: SITE + '/' + route, freq: 'monthly', prio: '0.6' })),
    ...cards.map(c => ({ loc: `${SITE}/learning/${c.slug}`, freq: 'monthly', prio: '0.6', mod: c.meta.date })),
    ...require('./build-course').courseUrls().map(loc => ({ loc, freq: 'monthly', prio: '0.7' })),
    // Include public lab pages only. The labs directory also contains exercise files.
    ...[
      'backend-workbench/',
      'jvm-workbench/',
      'kafka-replay/handoff.html',
      'kafka-replay/broker-outbox.html',
      'kafka-replay/replica-failover.html',
      'kafka-replay/rebuild.html',
      'sql/bookmark-feed-snapshot.html',
      'sql/bookmark-vacuum.html',
      'sql/bookmark-feed-contention.html',
      'transport/quic-flow-control.html',
      'read-path/top-three.html',
      'kafka-replay/receipt.html',
      'offline-sync/',
      'parking-design/',
      'parking-design/cases.html',
      'tls-pinning/',
      'still-green/',
      'trip-receipts/',
      'missing-trip/',
    ].map(route => ({ loc: `${SITE}/labs/${route}`, freq: 'monthly', prio: '0.7' })),
  ];
  return `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
${urls.map(u => `  <url>
    <loc>${u.loc}</loc>${u.mod ? `\n    <lastmod>${u.mod}</lastmod>` : ''}
    <changefreq>${u.freq}</changefreq>
    <priority>${u.prio}</priority>
  </url>`).join('\n')}
</urlset>
`;
}

function feed(cards) {
  const updated = cards.length ? cards[0].meta.date : '2026-01-01';
  return `<?xml version="1.0" encoding="utf-8"?>
<feed xmlns="http://www.w3.org/2005/Atom">
  <title>Mateusz Pachulski – Articles</title>
  <subtitle>Engineering articles on Android, Kotlin, backend systems and AI tools.</subtitle>
  <link href="${SITE}/learning/feed.xml" rel="self"/>
  <link href="${SITE}/learning/"/>
  <id>${SITE}/learning/</id>
  <updated>${updated}T00:00:00Z</updated>
  <author><name>Mateusz Pachulski</name></author>
${cards.map(c => `  <entry>
    <title>${esc(c.meta.title)}</title>
    <link href="${SITE}/learning/${c.slug}"/>
    <id>${SITE}/learning/${c.slug}</id>
    <updated>${c.meta.date}T00:00:00Z</updated>
    <summary>${esc(c.meta.summary)}</summary>
${c.meta.tags.map(t => `    <category term="${esc(t)}"/>`).join('\n')}
  </entry>`).join('\n')}
</feed>
`;
}

// ─── Main ─────────────────────────────────────────────────────────────────

function build() {
  const files = fs.readdirSync(SRC).filter(f => f.endsWith('.md') && f !== 'README.md').sort();
  const cards = new Map();
  for (const f of files) {
    const file = path.join(SRC, f);
    const raw = fs.readFileSync(file, 'utf8');
    const slug = f.replace(/\.md$/, '');
    if (!/^[a-z0-9-]+$/.test(slug)) throw new Error(`${f}: file name must be lowercase-with-dashes`);
    const { meta, body } = parseFrontmatter(raw, f);
    cards.set(slug, { slug, file, raw, meta, body });
  }
  const terms = privateTerms();
  const out = new Map();
  const linksFrom = new Map();
  const ctxs = new Map();
  for (const card of cards.values()) {
    const ctx = { file: card.file, cards, links: new Set() };
    card.sections = parseBody(card.body, ctx);
    checkCard(card, terms);
    ctxs.set(card.slug, ctx);
  }
  // Render once to collect [[links]], then again with backlinks known.
  for (const card of cards.values()) cardPage(card, ctxs.get(card.slug), []);
  for (const [slug, ctx] of ctxs) for (const to of ctx.links) {
    if (!linksFrom.has(to)) linksFrom.set(to, []);
    linksFrom.get(to).push(cards.get(slug));
  }
  const sorted = [...cards.values()].sort((a, b) => b.meta.date.localeCompare(a.meta.date) || a.slug.localeCompare(b.slug));
  for (const card of sorted) {
    const ctx = { file: card.file, cards, links: new Set() };
    out.set(path.join(OUT, `${card.slug}.html`), cardPage(card, ctx, linksFrom.get(card.slug) || []));
  }
  out.set(path.join(OUT, 'index.html'), indexPage());
  out.set(path.join(OUT, 'feed.xml'), feed(sorted));
  out.set(path.join(ROOT, 'sitemap.xml'), sitemap(sorted));
  out.set(path.join(ROOT, 'labs/trip-receipts/lookup.py'),
    fs.readFileSync(path.join(SRC,'experiments/order-cache/lookup.py'), 'utf8'));
  out.set(path.join(ROOT, 'labs/still-green/index.html'), require('./build-still-green')());
  const trips = require('./build-trip-receipts')().replace('from _learning/. Edit the Markdown, not this file.', 'with scripts/build-trip-receipts.js. Edit the generator.');
  out.set(path.join(ROOT, 'labs/trip-receipts/index.html'), trips);
  const missing = require('./build-missing-trip')().replace('from _learning/. Edit the Markdown, not this file.', 'with scripts/build-missing-trip.js. Edit the generator.');
  out.set(path.join(ROOT, 'labs/missing-trip/index.html'), missing);
  return require('./canonical-links').normalizePages(out, SITE);
}

function main() {
  const check = process.argv.includes('--check');
  let out;
  try { out = build(); } catch (e) { console.error(e.message); process.exit(1); }
  if (process.exitCode) process.exit(1);

  const stale = fs.existsSync(OUT)
    ? fs.readdirSync(OUT).map(f => path.join(OUT, f)).filter(f => /\.(html|xml)$/.test(f) && !out.has(f))
    : [];
  const changed = [...out].filter(([f, html]) => !fs.existsSync(f) || fs.readFileSync(f, 'utf8') !== html).map(([f]) => f);

  if (check) {
    if (changed.length || stale.length) {
      console.error('learning/ is out of date. Run: npm run build:learning');
      [...changed, ...stale].forEach(f => console.error(`  ${path.relative(ROOT, f)}`));
      process.exit(1);
    }
    console.log(`learning/ is up to date (${out.size - 6} cards).`);
    return;
  }
  fs.mkdirSync(OUT, { recursive: true });
  for (const [f, html] of out) {
    fs.mkdirSync(path.dirname(f), { recursive: true });
    fs.writeFileSync(f, html);
  }
  for (const f of stale) fs.unlinkSync(f);
  console.log(`Built ${out.size - 6} cards into learning/.`);
}

module.exports = { build, SRC, ROOT, SITE, GOATCOUNTER, parseFrontmatter, parseBody, renderBlocks, inline, esc, page, privateTerms, TICKET_KEY, NOT_TICKETS };

if (require.main === module) main();
