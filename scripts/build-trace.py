#!/usr/bin/env python3
"""Turn an agent transcript (Claude Code subagent JSONL) into a readable trace page for Measured.

Usage: build-trace.py <transcript.jsonl> <steps.json> <article index.html> <out.html>
steps.json: {"title", "lede", "steps": {"<n>": {"what": "...", "flag": "...", "key": true}}, "replace": {"<long path>": "<short>"}}
Each tool call becomes one <details> row: step number, tool, one-sentence summary, time. Key steps are open and marked.
No JavaScript: the site's CSP forbids scripts, and <details> works without them.
"""
import json, sys, html, re, textwrap
from datetime import datetime

src, steps_path, article, out = sys.argv[1:5]
cfg = json.load(open(steps_path))
rep = cfg.get('replace', {})

def clean(t):
    for a, b in rep.items(): t = t.replace(a, b)
    t = re.sub(r'Picked up (JAVA_TOOL_OPTIONS|_JAVA_OPTIONS):[^\n]*\n?', '', t)
    return t

def cap(t, n):
    lines = t.split('\n')
    if len(lines) <= n: return t
    return '\n'.join(lines[:n]) + f'\n… {len(lines) - n} more lines'

calls, results, t0 = [], {}, None
for line in open(src):
    e = json.loads(line); m = e.get('message') or {}
    ts = e.get('timestamp')
    if ts and t0 is None: t0 = datetime.fromisoformat(ts.replace('Z', '+00:00'))
    if e.get('type') == 'assistant':
        for c in m.get('content') or []:
            if c.get('type') == 'tool_use':
                i = c['input']
                body = i.get('command') or i.get('message') or i.get('file_path') or json.dumps(i)
                mins = (datetime.fromisoformat(ts.replace('Z', '+00:00')) - t0).total_seconds() / 60
                calls.append((c['id'], c['name'], body, mins))
    if e.get('type') == 'user':
        for c in m.get('content') or []:
            if isinstance(c, dict) and c.get('type') == 'tool_result':
                t = c.get('content')
                t = t if isinstance(t, str) else '\n'.join(x.get('text', '') for x in t if isinstance(x, dict))
                results[c['tool_use_id']] = t

LANG = {'.kt': 'kotlin', '.kts': 'kotlin', '.py': 'python', '.xml': 'xml', '.json': 'json', '.java': 'java', '.sh': 'bash'}
HEREDOC = re.compile(r"(cat\s*>\s*(\S+)|python3\s+-)\s*<<\s*'?(\w+)'?\n(.*?)\n\3(?=\n|$|\s)", re.S)

def code(text, lang, limit):
    return f'<pre><code class="language-{lang}">{html.escape(cap(text, limit))}</code></pre>'

def render_command(body):
    """Split a shell command into the shell part and the files or scripts it writes through heredocs."""
    parts, shell = [], body
    for m in HEREDOC.finditer(body):
        content = m.group(4)
        if m.group(2):
            path = m.group(2).strip('"\'')
            ext = '.' + path.rsplit('.', 1)[-1] if '.' in path else ''
            parts.append((f'Writes <code>{html.escape(path.rsplit("/", 1)[-1])}</code> ({content.count(chr(10)) + 1} lines)', LANG.get(ext, 'plaintext'), content))
        else:
            parts.append(('Runs this Python script', 'python', content))
        shell = shell.replace(m.group(0), m.group(0).split('\n', 1)[0] + '  # shown below')
    out = [f'<p class="trace-label">Shell</p>', code(shell.strip(), 'bash', 15)]
    for label, lang, content in parts:
        out += [f'<p class="trace-label">{label}</p>', code(content, lang, 45)]
    return '\n'.join(out)

NOISE = re.compile(r'^(Skipping task|> Task|> Configure|Daemon will|To honour|w: |Enhanced functionality|Build messages|\* Project uses kotlin|\s*$)')

rows = []
for n, (cid, name, body, mins) in enumerate(calls, 1):
    s = cfg['steps'].get(str(n), {})
    tool = {'Bash': 'Shell', 'Read': 'Read', 'SubagentHandback': 'Report'}.get(name, name)
    flag = f' <span class="trace-flag">{html.escape(s["flag"])}</span>' if s.get('flag') else ''
    key = s.get('key')
    res = '\n'.join(l for l in clean(results.get(cid, '')).split('\n') if not NOISE.match(l)).strip()
    if '\n' in res:  # Gradle's -i output indents every line after the first: drop that shared indent
        first, rest = res.split('\n', 1)
        res = first + '\n' + textwrap.dedent(rest)
    if name == 'Bash':
        ran = render_command(clean(body))
    elif name == 'SubagentHandback':
        ran = '<p class="trace-label">Its final report</p>' + code(clean(body), 'plaintext', 40)
        res = ''
    else:
        ran = f'<p class="trace-label">Reads</p><p><code>{html.escape(clean(body))}</code></p>'
    back = f'<p class="trace-label">What came back</p>' + code(res, 'plaintext', 25) if res else ''
    if s.get('excerpt'):
        lead = code(s['excerpt'], s.get('excerpt_lang', 'plaintext'), 12) + (f'<p class="trace-note">{html.escape(s["note"])}</p>' if s.get('note') else '')
        rest = f'<details class="trace-full"><summary>Full command and output</summary>{ran}{back}</details>'
    else:
        lead, rest = ran, back
    rows.append(f'''        <li class="trace-step{' trace-key' if key else ''}" id="step-{n}">
          <details{' open' if key else ''}>
            <summary><span class="trace-n">{n}</span> <span class="trace-tool">{tool}</span> <span class="trace-what">{html.escape(s.get('what', ''))}</span>{flag} <span class="trace-t">{mins:.1f} min</span></summary>
            {lead}
            {rest}
          </details>
        </li>''')

a = open(article).read()
head = a[:a.index('<main id="main">')]
foot = a[a.index('</main>'):]
head = re.sub(r'<title>[^<]*</title>', f'<title>{html.escape(cfg["page_title"])} – Mateusz Pachulski</title>', head)
head = re.sub(r'(<link rel="canonical" href=")[^"]*', r'\g<1>' + cfg['url'], head)
head = re.sub(r'(<meta property="og:url" content=")[^"]*', r'\g<1>' + cfg['url'], head)
for k in ('name="description"', 'property="og:description"'):
    head = re.sub(r'(<meta ' + k + r' content=")[^"]*', r'\g<1>' + html.escape(cfg['lede']), head)
head = re.sub(r'(<meta property="og:title" content=")[^"]*', r'\g<1>' + html.escape(cfg['title']), head)
foot = re.sub(r'p=%2Fmeasured%2F004-ai-written-tests%2F', 'p=' + cfg['url'].replace('https://pachulski.dev', '').replace('/', '%2F'), foot)
keys = ''.join(f'<li><a href="#step-{n}">Step {n}: {html.escape(s.get("flag") or s["what"])}</a></li>' for n, s in cfg['steps'].items() if s.get('key'))
page = f'''{head}<main id="main">
    <div class="section"><article class="wrap narrow report">
      <p class="eyebrow">{cfg['eyebrow']}</p>
      <h1>{html.escape(cfg['title'])}</h1>
      <p class="lede">{cfg['lede_html']}</p>
      <p><b>Key moments:</b></p>
      <ul class="checks">{keys}</ul>
      <p class="small">Each row is one tool call. Open a row to see the exact command and what came back (long ones are shortened). The agent's hidden thinking isn't recorded, only what it did.</p>
      <ol class="trace">
{chr(10).join(rows)}
      </ol>
      {cfg.get('after_html', '')}
    </article></div>
  {foot}'''
open(out, 'w').write(page)
print(out, len(calls), 'steps')
