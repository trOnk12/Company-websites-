#!/usr/bin/env node
// Build-time syntax highlighting for static pages. The site's CSP forbids scripts, so pages ship the
// highlighted HTML and never load a highlighter. Usage: node scripts/highlight-code.js <file.html>...
// Only <pre><code class="language-X"> blocks are touched; a block already marked "hljs" is skipped,
// so the script can run again on the same file.
const fs = require('fs');
const hljs = require('highlight.js');

const unescape = s => s.replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/&#x27;|&#39;/g, "'").replace(/&amp;/g, '&');
let total = 0;
for (const file of process.argv.slice(2)) {
  const html = fs.readFileSync(file, 'utf8');
  const out = html.replace(/<pre><code class="language-([\w-]+)">([\s\S]*?)<\/code><\/pre>/g, (m, lang, body) => {
    if (!hljs.getLanguage(lang)) return m;
    total++;
    const { value } = hljs.highlight(unescape(body), { language: lang, ignoreIllegals: true });
    return `<pre class="code"><code class="hljs language-${lang}">${value}</code></pre>`;
  });
  fs.writeFileSync(file, out);
}
console.log(`highlighted ${total} code blocks`);
