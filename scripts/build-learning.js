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

// "Builds on": a card can name the course puzzles that teach the blocks it stands on (frontmatter
// `blocks: [course/slug, …]`, slug without the NN- prefix), so a reader can go one step down before reading on.
function buildsOn(blocks, file) {
  if (!blocks || !blocks.length) return '';
  const list = [].concat(blocks).map(ref => {
    const [course, slug] = ref.split('/');
    const dir = path.join(ROOT, '_course', course);
    const f = fs.existsSync(dir) && fs.readdirSync(dir).find(x => x.replace(/^\d+-/, '') === `${slug}.md`);
    if (!f) throw new Error(`${file}: blocks entry "${ref}" is not a course puzzle`);
    const t = (fs.readFileSync(path.join(dir, f), 'utf8').match(/^title:\s*(.+)$/m) || [])[1] || slug;
    const ct = JSON.parse(fs.readFileSync(path.join(dir, 'course.json'), 'utf8')).title;
    return `<li><a href="../course/${course}/${f.replace(/\.md$/, '.html')}">${esc(t)}</a> <span class="small">· ${esc(ct)}</span></li>`;
  });
  return `<aside class="builds-on-card" aria-label="Builds on"><p><b>Builds on.</b> New to this? These puzzles teach the blocks this card stands on.</p><ul>${list.join('')}</ul></aside>`;
}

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

function renderBlocks(blocks, ctx, { recall = false, focusTables = false } = {}) {
  return blocks.map(b => {
    if (b.type === 'p') return `<p>${inline(b.text, ctx)}</p>`;
    if (b.type === 'h3') return `<h3>${inline(b.text, ctx)}</h3>`;
    if (b.type === 'code') return require('./code-snippet').renderSnippet(b.text, b.lang);
    if (b.type === 'table') {
      const region = focusTables ? ` role="region" aria-label="${esc(b.head.join(', '))}" tabindex="0"` : '';
      return `<div class="table-wrap"${region}><table><thead><tr>${b.head.map(h => `<th scope="col">${inline(h, ctx)}</th>`).join('')}</tr></thead><tbody>${b.rows.map(r => `<tr>${r.map((c, k) => k === 0 ? `<th scope="row">${inline(c, ctx)}</th>` : `<td>${inline(c, ctx)}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
    }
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

function page({ alternates = {}, archive = false, title, description, canonical, body, imageWidth = 1200, imageHeight = 630, image = `${SITE}/og-image.png`, imageAlt = 'Mateusz Pachulski – Senior Android &amp; KMP Engineer', base = '../', current = 'articles', feed = true, footer, script, styles = [], styleVersion = 'navigation-1', portalHeader, lang = 'en', analyticsImage = true }) {
  const snippets = body.includes('data-code-snippet');
  const scripts = [...(script ? [].concat(script) : []), ...(snippets ? [base + 'snippets.js'] : [])];
  if (body.includes('data-cache-replay=')) scripts.push(base + 'labs/trip-receipts/cache.js?v=5');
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
  <link rel="stylesheet" href="${base}style.css${styleVersion ? `?v=${encodeURIComponent(styleVersion)}` : ''}">${styles.map(href => `\n  <link rel="stylesheet" href="${esc(href)}">`).join('')}${scripts.map(src => `\n  <script src="${src}" defer></script>`).join('')}
</head>
<body class="portal-ui">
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

// Group by the primary subject. New tags still get a visible home.
const topics = [
  { id: 'ai-mcp', title: 'AI & MCP', tags: ['mcp', 'ai tools', 'retrieval'] },
  { id: 'android-kmp', title: 'Android & KMP', tags: ['android', 'kmp', 'ios', 'mobile'] },
  { id: 'gradle-testing', title: 'Gradle & testing', tags: ['gradle', 'testing'] },
  { id: 'more-articles', title: 'More articles', tags: [] },
];

function topicFor(card) {
  const tags = card.meta.tags.map(tag => tag.toLowerCase());
  return topics.find(topic => topic.tags.some(tag => tags.includes(tag))) || topics.at(-1);
}

function cardPage(card, ctx, backlinks) {
  const topic = topicFor(card);
  const { meta, sections } = card;
  const orders = meta.example === 'orders';
  const body = sections.map(s => {
    const id = s.title.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
    const headline = orders && s.title === 'The gap' ? 'The line that never ran for the shoes' :
      orders && s.title === 'The click' ? 'How the jacket’s status ended up on the shoes' : s.title;
    return `      <section aria-labelledby="${id}">
        <h2 id="${id}">${inline(headline, ctx)}</h2>
${renderBlocks(s.blocks, ctx, { recall: s.title === 'Check yourself', focusTables: true })}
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
    styles: orders ? ['../labs/trip-receipts/story.css?v=4','../labs/trip-receipts/lookup.css?v=5'] : [],
    body: `    <article class="card wrap ${orders ? 'example-note' : 'narrow'}">
      <nav class="article-trail" aria-label="Breadcrumb">
        <a href="./">Articles</a> <span aria-hidden="true">/</span> <a href="./#${topic.id}">${esc(topic.title)}</a>
      </nav>${orders ? '\n      ' + require('./shop-example')(meta) : ''}
      <p class="eyebrow"><time datetime="${meta.date}">${meta.date}</time> · ${meta.tags.map(esc).join(', ')}</p>
${orders ? '' : `      <h1>${esc(meta.title)}</h1>
      <p class="lede">${inline(meta.summary, ctx)}</p>` }
      ${buildsOn(meta.blocks, card.file)}
${body}
${back}${meta.review ? `      <section aria-labelledby="more-notes">
        <h2 id="more-notes">Follow the experiments</h2>
        <p>Get new <a href="./">articles</a> in your reader with the <a href="feed.xml" type="application/atom+xml">Atom feed</a>, or <a href="https://github.com/trOnk12">follow Mateusz on GitHub</a>.</p>
        <p>Need a second pair of eyes on one flow in your app? <a href="../#contact">Describe the failing step in English</a> or see the review in <a hreflang="pl" href="../automatyzacja/?utm_content=${meta.review}">Polish</a> or <a hreflang="nl" href="../automatyzacja/nl/?utm_content=${meta.review}">Dutch</a>.</p>
      </section>
` : ''}    </article>`,
  });
}

function indexPage(cards) {
  const {render} = require('./design-system');
  const groups = topics.map(topic => ({
    ...topic, entries: cards.filter(card => topicFor(card) === topic),
  })).filter(group => group.entries.length);
  // The protocol example leads its topic. Preserve chronology in the Atom feed.
  const ai = groups.find(group => group.id === 'ai-mcp');
  const hasMcp = card => card.meta.tags.some(tag => tag.toLowerCase() === 'mcp');
  ai?.entries.sort((a, b) => Number(hasMcp(b)) - Number(hasMcp(a)));
  const links = groups.map(group => ({ href: '#' + group.id, text: group.title }));
  const sections = groups.map(({id, title, entries}) => {
    const items = entries.map(({slug, meta}) => `        <li class="log-entry">
          <h3><a href="${slug}.html">${esc(meta.title)}</a></h3>
          <p>${esc(meta.summary)}</p>
          <p class="small"><time datetime="${meta.date}">${meta.date}</time> · ${meta.tags.map(esc).join(', ')}</p>
        </li>`).join('\n');
    return `    <section class="article-topic" id="${id}" tabindex="-1" aria-labelledby="${id}-heading">
      <div class="topic-title">
        <h2 id="${id}-heading">${esc(title)}</h2>
        <span class="small">${entries.length} ${entries.length === 1 ? 'article' : 'articles'}</span>
      </div>
      <div>
        <ul class="log">
${items}
        </ul>${id === 'ai-mcp' ? `
        <p class="related-study">Related experiment · <a href="../measured/006-mcp-preview/">My MCP tool made a fixed button look broken</a></p>` : ''}
      </div>
    </section>`;
  }).join('\n');
  return page({
    title: 'Articles – Mateusz Pachulski',
    description: 'Hands-on engineering articles about AI tools, MCP, Android, Kotlin and testing. Reproduce the failure, inspect the evidence and test the fix.',
    canonical: `${SITE}/learning/`,
    portalHeader: render('site-header', 'menu', { base: '../', current: 'articles', landing: true }),
    body: `    <div class="wrap article-index">
    <div id="learning-heading" class="article-opening">
      <h1>Articles</h1>
      <p>Follow a bug through the code, then run the test that catches it.</p>
      ${render('section-nav', 'links', {label: 'Article topics', links})}
    </div>
    <div id="cards-heading">
${sections}
    </div>
    <p class="article-more">Looking for model comparisons? <a href="../measured/">Browse AI experiments</a> or <a href="../measured/findings/">see the findings</a>.</p>
    <p>Follow new articles with the <a href="feed.xml" type="application/atom+xml">Atom feed</a> or <a href="https://github.com/trOnk12">on GitHub</a>.</p>
    </div>`,
  });
}

function sitemap(cards) {
  const urls = [
    { loc: `${SITE}/`, freq: 'monthly', prio: '1.0' },
    { loc: `${SITE}/learning/`, freq: 'weekly', prio: '0.8' },
    { loc: `${SITE}/korepetycje/`, freq: 'monthly', prio: '0.9' },
    { loc: `${SITE}/automatyzacja/`, freq: 'monthly', prio: '0.9' },
    ...(require('./build-automation').BRAND_PAGE_PUBLIC ? [{ loc: `${SITE}/automatyzacja/marka/`, freq: 'monthly', prio: '0.8' }] : []),
    { loc: `${SITE}/automatyzacja/nl/`, freq: 'monthly', prio: '0.9' },
    { loc: `${SITE}/measured/`, freq: 'weekly', prio: '0.8' },
    ...fs.readdirSync(path.join(ROOT, 'measured'), { withFileTypes: true })
      .filter(d => d.isDirectory() && fs.existsSync(path.join(ROOT, 'measured', d.name, 'index.html')))
      .map(d => d.name).sort().reverse().map(name => ({ loc: `${SITE}/measured/${name}/`, freq: 'monthly', prio: '0.7' })),
    ...cards.map(c => ({ loc: `${SITE}/learning/${c.slug}`, freq: 'monthly', prio: '0.6', mod: c.meta.date })),
    ...require('./build-course').courseUrls().map(loc => ({ loc, freq: 'monthly', prio: '0.7' })),
    // Include public lab pages only. The labs directory also contains exercise files.
    ...[
      'backend-workbench/',
      'jvm-workbench/',
      'kafka-replay/handoff.html',
      'kafka-replay/rebuild.html',
      'kafka-replay/receipt.html',
      'offline-sync/',
      'parking-design/',
      'parking-design/cases.html',
      'tls-pinning/',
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
  <subtitle>Engineering articles on AI tools, Android, Kotlin and testing.</subtitle>
  <link href="${SITE}/learning/feed.xml" rel="self"/>
  <link href="${SITE}/learning/"/>
  <id>${SITE}/learning/</id>
  <updated>${updated}T00:00:00Z</updated>
  <author><name>Mateusz Pachulski</name></author>
${cards.map(c => `  <entry>
    <title>${esc(c.meta.title)}</title>
    <link href="${SITE}/learning/${c.slug}.html"/>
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
  out.set(path.join(OUT, 'index.html'), indexPage(sorted));
  out.set(path.join(OUT, 'feed.xml'), feed(sorted));
  out.set(path.join(ROOT, 'sitemap.xml'), sitemap(sorted));
  out.set(path.join(ROOT, 'labs/trip-receipts/lookup.py'),
    fs.readFileSync(path.join(SRC,'experiments/order-cache/lookup.py'), 'utf8'));
  const trips = require('./build-trip-receipts')().replace('from _learning/. Edit the Markdown, not this file.', 'with scripts/build-trip-receipts.js. Edit the generator.');
  out.set(path.join(ROOT, 'labs/trip-receipts/index.html'), trips);
  const missing = require('./build-missing-trip')().replace('from _learning/. Edit the Markdown, not this file.', 'with scripts/build-missing-trip.js. Edit the generator.');
  out.set(path.join(ROOT, 'labs/missing-trip/index.html'), missing);
  return out;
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
