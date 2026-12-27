'use strict';

const path = require('node:path');
const root = path.resolve(__dirname, '..');

// Pages serves two spellings of each lesson. Keep .html files for old links,
// but point readers and crawlers at the same URLs as the sitemap.
// Only rewrite anchor paths in our HTML, never code, downloads or other hosts.
function canonicalLinks(file, html, site) {
  const base = new URL(path.relative(root, file).split(path.sep).join('/'), site);
  return html.replace(/(<a\s[^<>]*?\shref=|<a href=)(["'])([^"'<>]+)\2/gi,
    (tag, start, quote, href) => {
      if (!/^[^?#]+\.html(?:[?#]|$)/.test(href)) return tag;
      const target = new URL(href, base);
      if (target.origin !== base.origin || !/^\/(course|learning)\//.test(target.pathname)) return tag;
      const next = href.replace(/(^[^?#]+)\.html(?=[?#]|$)/, '$1');
      return start + quote + next + quote;
    });
}

function normalizePages(out, site) {
  for (const [file, html] of out) {
    if (file.endsWith('.html')) out.set(file, canonicalLinks(file, html, site));
  }
  return out;
}

module.exports = { canonicalLinks, normalizePages };
