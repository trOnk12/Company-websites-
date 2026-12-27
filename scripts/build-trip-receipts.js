'use strict';

module.exports = function tripPage() {
  const {render} = require('./design-system');
  const {page, esc, SITE} = require('./build-learning');
  const {opening,trips} = require('./trip-example');
  const meta = {title:'Why did the AI miss a duplicate?',
    summary:'You drove 7 km once. Your expense report shows 14 km. You ask the assistant to check.'};
  // Tuesday is the positive control for the same response rejected on Monday.
  const data = [...trips.slice(1,3),trips[0],...trips.slice(3)];
  const matrix = trips.map(d => {
    const value = d.error ? 'Failed' : trips.find(x=>x.id===d.reply.op).name+' · '+(d.reply.count??'blank');
    return '<tr><th scope="row">'+esc(d.name)+'<br><code>'+esc(d.id)+'</code></th><td>'+esc(value)+'</td><td>'+d.rows+'</td><td>'+
      (d.before ?? '?')+'</td><td>'+(d.after ?? '?')+'</td></tr>';
  }).join('\n');
  const action = (text,kind='secondary') => render('action',kind,{text});
  const more = (labelHtml,bodyHtml) => render('disclosure','plain',{labelHtml,bodyHtml});
  const article='../../learning/ai-agent-mcp-queue.html';
  return page({base:'../../',canonical:SITE+'/labs/trip-receipts/',feed:false,analyticsImage:false,
    title:meta.title+' A mileage app in six examples · Mateusz Pachulski',
    description:'You drove 7 km once. Your expense report shows 14 km. The AI says it found one entry. Trace the mistake, then try the same check on six trips.',
    image:SITE+'/labs/trip-receipts/og.png?v=4',imageAlt:'The mileage report lists Monday’s 7 km drive twice. The AI assistant says it found one entry for Monday.',
    portalHeader:render('site-header','menu',{base:'../../',current:'courses'}),styles:['story.css?v=4','tickets.css?v=5','lookup.css?v=7'],script:'receipts.js?v=6',
    body:`    <article class="wrap trip-lab">
    <nav class="lesson-context" aria-label="Breadcrumb"><a href="../../course/">Courses</a><span aria-hidden="true">/</span><a href="../../course/#labs">Practice labs</a></nav>
  ${opening(meta)}
  <div class="lab-steps">
    <section id="practice" aria-labelledby="turn">
      <h2 id="turn">Check six replies</h2>
      <p>Each 7 km drive has a trip ID, like <b>ash</b>. Some replies in this test are deliberately wrong. What can you safely tell the AI?</p>
      <p>Use the count only if the IDs match and you see a whole number. <b>Zero counts. A blank doesn’t.</b></p>
      <div id="play" hidden data-cases="${esc(JSON.stringify(data))}">
        <div class="board">
          <div class="topline"><span id="round">Trip 1 of 6</span><div class="track" aria-hidden="true">${'<i></i>'.repeat(6)}</div></div>
          <div class="tickets">
            <div class="pass"><div><span>AI asks about</span><b id="asked"></b><small id="asked-id"></small></div></div>
            <div class="pass receipt"><div><span>Search result</span><b id="returned"></b><small id="returned-id"></small><strong id="copies"></strong></div></div>
          </div>
          <div id="decision">
            <h3 tabindex="-1" id="question">Can the AI use this count?</h3>
            <div class="options">${action('Use the count')}${action('Check again')}</div>
          </div>
          ${render('status','idle',{id:'answer'})}
          <div id="step" hidden>
            <dl class="trip-comparison" id="trip-comparison">
              <div><dt>Old app sent</dt><dd id="received"></dd></div>
              <div><dt>After checks</dt><dd id="checked"></dd></div>
              <div><dt>In the log</dt><dd id="actual"></dd></div>
            </dl>
            <div id="advance">${action('Next trip →','primary')}</div>
          </div>
          <div class="bottomline"><span>Practice trips</span><span id="score"></span></div>
        </div>
        <div id="finish" hidden>
          <h2 id="result" tabindex="-1">Six trips checked</h2>
          <p>Tuesday, Wednesday and Friday gave us usable counts. Monday’s answer was for a different trip. Thursday’s count was missing. Saturday’s search failed.</p>
          <div id="recap"></div>
          <div id="follow">
            <a href="#twist-title">Can the right trip still have the wrong count?</a>
            <a href="../still-green/#trip">Can one tap save 14 km? Play Still Green →</a>
            <a href="../../learning/one-tap-two-trips.html#the-gap">See how the retry test works</a>
            <a href="../missing-trip/?utm_source=lab&amp;utm_campaign=rides-lab1">Try another case with a missing drive →</a>
          </div>
          <div id="again">${action('Play again')}</div>
        </div>
      </div>
      <noscript><p>Open the comparison below to check each of the six replies against the mileage log.</p></noscript>
    </section>
    <p class="article-link"><a href="${article}">See the same bug in a shop’s chatbot →</a></p>
    <div id="replay">
      ${more('Compare all six trips with the log',`<p>Each day represents a trip ID. The log shows what the database held. “Old” and “Fixed” show the counts passed to the AI before and after the code change. A question mark means the client withheld the count.</p>
      <table><caption>Six recorded searches</caption><thead><tr><th>Trip</th><th>Search result</th><th>Log</th><th>Old</th><th>Fixed</th></tr></thead><tbody>${matrix}</tbody></table>
      <p>Each case was chosen to test the code. These results tell us little about how often an AI gets things wrong in real apps.</p>`)}
    </div>
    <section class="twist" aria-labelledby="twist-title">
      <p class="kicker">One more test</p>
      <h2 id="twist-title" tabindex="-1">Can the right trip still have the wrong count?</h2>
      <p>Start a new example. The app saved Monday’s trip once and kept a copy of the answer. Add another entry to the log. Watch what happens to the saved answer.</p>
      <div id="snapshot" hidden>
        <div class="versions"><span>Saved answer<b>Monday · 1 entry</b></span><span>Current log<b id="version">Monday · 1 entry</b></span></div>
        <div id="change">${action('Add another entry','primary')}</div>
        ${render('status','idle',{id:'stale'})}
      </div>
      ${more('How to detect an old answer',`<p>In this separate test, every write increases the trip’s version number. The old answer has version 1. Adding a second entry raises the current version to 2. Compare the saved version with the current one or read the count again. Another change can still happen after the check.</p>
      <p>Download <a href="replay.py" download>replay.py</a> and run <code>python3 replay.py</code> with Python 3.10 or later. This example uses SQLite in memory. It requires no API key or external packages.</p>`)}
    </section>
    <section class="sources" aria-labelledby="sources"><h2 id="sources">Try the original test</h2>
      <p>The six searches replay an earlier Python test. I deliberately made the lookup for Monday (cedar) return Tuesday (ash) in that test. The separate replay above shows how a shared cache key can cause that same mismatch. The earlier test used the Model Context Protocol (MCP) to connect the AI’s client to a local trip lookup. You can run the test without an AI account. Your choices stay in the browser.</p>
      <p><a href="${article}">Trace two orders through Python</a> · <a href="../../course/llm/chapter-tools-reusable-teaching-routines-and-production-behavior#lesson-1">Learn how a tool looks up an order</a> · <a href="https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp">Run the Python client</a></p>
      <p class="small">Built with AI assistance. This lab counts visits, starts, completed rounds of six, the extra test and outbound clicks in aggregate. <a id="quiet" href="?analytics=off">Open without analytics</a>.</p>
    </section>
    <div class="visits"><span id="pref-status"></span><a id="privacy" href="../../visits/#en">Exclude my visits</a></div>
  </div>
</article>`,
    footer:'      <p class="small"><a href="../../">Mateusz Pachulski</a> · <a href="../../measured/">More experiments</a> · <a href="../../#contact">Contact</a></p>'
  });
};
