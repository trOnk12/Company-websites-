'use strict';

const hljs = require('highlight.js');
const labels = {
  kotlin: 'Kotlin', java: 'Java', swift: 'Swift', python: 'Python', sql: 'SQL',
  javascript: 'JavaScript', js: 'JavaScript', sh: 'Shell', bash: 'Shell',
  json: 'JSON', xml: 'XML', properties: 'Properties', markdown: 'Markdown',
  diff: 'Diff', text: 'Plain text', plaintext: 'Plain text',
};
const escape = text => text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

function renderSnippet(text, language = '') {
  // A fence without a known language is literal text, never guessed.
  const requested = language.toLowerCase();
  const known = /^[a-z0-9_+-]+$/.test(requested) && hljs.getLanguage(requested);
  const lang = known ? requested : 'plaintext';
  const label = Object.hasOwn(labels, lang) ? labels[lang] : lang;
  const html = lang === 'plaintext' || lang === 'text' ? escape(text)
    : hljs.highlight(text, { language: lang, ignoreIllegals: true }).value;
  const DS = require('./design-system');
  return `<div class="code-snippet" data-code-snippet>
<div class="snippet-toolbar"><span class="snippet-language">${escape(label)}</span><span class="snippet-copy" hidden>${DS.render('action', 'secondary', { text: 'Copy code' })}</span></div>
<pre class="code" tabindex="0" aria-label="${escape(label)} code"><code class="hljs language-${lang}">${html}</code></pre>
${DS.render('status', 'idle', {})}</div>`;
}

module.exports = { renderSnippet };
