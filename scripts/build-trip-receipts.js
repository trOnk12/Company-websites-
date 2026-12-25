'use strict';

// Generate both the runnable replay and the no-script transcript from the same evidence.
module.exports = function tripPage() {
  const {render} = require('./design-system');
  const {page, esc, SITE} = require('./build-learning');
  const {groundTruth, typed} = require('../_learning/experiments/queue-mcp/observed.json');
  const data = ['cedar','elm','beech','oak','yew','ash'].map(id => {
    const call = typed.calls.find(c => c.name === 'receipt_count' && c.args.op === id);
    const count = c => c.isError ? null : c.data.count;
    return {id, reply:call.structuredContent, error:call.isError, rows:groundTruth[id],
      before:count(call.unchecked), after:count(call.verified)};
  });
  const matrix = data.map(d => {
    const value = d.error ? 'failed' : d.reply.op + ' × ' + (d.reply.count ?? 'missing');
    return '<tr><th scope="row">'+esc(d.id)+'</th><td>'+esc(value)+'</td><td>'+d.rows+'</td><td>'+
      (d.before ?? '?')+'</td><td>'+(d.after ?? '?')+'</td></tr>';
  }).join('\n');
  const action = (text,kind='secondary') => render('action',kind,{text});
  const more = (labelHtml,bodyHtml) => render('disclosure','plain',{labelHtml,bodyHtml});
  const route = '<svg aria-hidden="true" width="46" height="22" viewBox="0 0 46 22" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M7 17h7q3 0 6-4l4-5q2-3 6-3h8"/><circle cx="5" cy="17" r="3.3"/><circle cx="41" cy="5" r="3.3"/></svg>';
  return page({base:'../../',canonical:SITE+'/labs/trip-receipts/',feed:false,analyticsImage:false,
    title:'Was this trip saved once? An interactive MCP debugging exercise · Mateusz Pachulski',
    description:'A phone times out while saving a trip. Check six replies from an MCP tool, spot two client bugs and try the case where even a matching ID can mislead you.',
    image:SITE+'/labs/trip-receipts/og.png',imageAlt:'An MCP request for cedar receives a reply for ash with a count of 1.',
    portalHeader:render('site-header','menu',{base:'../../'}),styles:['tickets.css?v=2'],script:'receipts.js?v=2',
    body:`    <article class="wrap trips">
  <header class="intro">
    <p class="kicker">${route} MCP debugging lab</p>
    <h1>Was this trip saved <em>once?</em></h1>
    <p>A phone timed out while saving a 7 km trip. An AI agent asked a tool how many copies reached the server. What can you tell the driver?</p>
  </header>
  <div id="play" hidden data-cases="${esc(JSON.stringify(data))}">
    <div class="board">
      <div class="topline"><span id="round">Trip 1 of 6</span><div class="track" aria-hidden="true">${'<i></i>'.repeat(6)}</div></div>
      <div class="tickets">
        <div class="pass"><div><span>Requested ID</span><b id="asked">cedar</b></div><div><span>Distance</span><strong>7 km</strong></div></div>
        <div class="pass receipt"><div><span>Reply ID</span><b id="returned">ash</b></div><div><span>Saved copies</span><strong id="copies">1</strong></div></div>
      </div>
      <div id="decision">
        <h2 tabindex="-1" id="question">What count can you report for cedar?</h2>
        <div class="options">${['0','1','2','Unknown'].map(t=>action(t)).join('')}</div>
      </div>
      ${render('status','idle',{id:'answer'})}
      <div id="step" hidden>
        <div id="diff"><span>First client <b id="before"></b></span><span>Checked client <b id="after"></b></span><span>Database <b id="truth"></b></span></div>
        <div id="advance">${action('Next trip →','primary')}</div>
      </div>
      <div class="bottomline"><span>Recorded replies · synthetic trips</span><span id="score"></span></div>
    </div>
    <div id="finish" hidden>
      <h2 id="result" tabindex="-1">Six trips checked</h2>
      <p>The first client gave two wrong counts. The checked client kept the three reliable counts, including a real zero. It returned “unknown” for the other three.</p>
      <div id="recap"></div>
      <div id="follow">
        ${render('action','primary',{text:'Find the missing 7 km drive →',href:'../missing-trip/?utm_source=lab&utm_campaign=rides-lab1'})}
        <a href="#twist-title">Try a stale receipt</a>
        <a href="../../learning/one-tap-two-trips.html#the-gap">How did 7 km become 14 km?</a>
      </div>
      <div id="again">${action('Play again')}</div>
    </div>
  </div>
  <noscript><p>Read the six receipts below. For each one, decide what the agent can know before looking at the database.</p></noscript>
  <div class="notes">
    ${more('What did the agent actually see?',`<p>For <code>cedar</code>, the tool returned <code>{"op":"ash","count":1}</code>. Before the model saw the reply, the first client replaced the returned ID with the requested one. The agent got <code>cedar | 1</code>. The clue was gone.</p>
    <p>A second bug turned a missing count into zero. In the revised client we first require a successful reply, a string ID and a non-negative integer. Then we compare IDs.</p>
    <pre><code>if row.op != requested_id:
    return None
return row.count</code></pre>
    <p>Unknown means we need more evidence. Resending a trip on a guess could add another 7 km.</p>`)}
    <div id="replay">
      ${more('Compare all six replies with SQLite',`<p>The database is the answer key. Neither client could read it directly. A question mark means the client withheld a count.</p>
      <table><caption>Original MCP replay · saved copies</caption><thead><tr><th>Trip</th><th>Tool reply</th><th>DB</th><th>First</th><th>Checked</th></tr></thead><tbody>${matrix}</tbody></table>
      <p>These are six deliberately chosen cases. These results describe the two clients. The test cannot estimate how often a model makes mistakes.</p>`)}
    </div>
    <section class="twist" aria-labelledby="twist-title">
      <p class="kicker">${route} One more test</p>
      <h2 id="twist-title" tabindex="-1">Same ID. Can it still be wrong?</h2>
      <p>A separate SQLite test starts with one saved copy of <code>cedar</code>. We cache the reply, then save the trip again.</p>
      <div id="snapshot" hidden>
        <div class="versions"><span>Receipt <b>cedar · v1</b></span><span>Database <b id="version">cedar · v1</b></span></div>
        <div id="change">${action('Save a second copy','primary')}</div>
        ${render('status','idle',{id:'stale'})}
      </div>
      ${more('Why a matching ID can fail',`<p>The cached receipt still says one. The database now holds two. Both ID and count type pass, so a client checking just those fields would confidently report one.</p><p>Here each write also advances a version in the same transaction. Compare the receipt’s version with a trusted current version for that trip, or read the count again. A new write could still race the next action. This check only describes the snapshot you just read.</p>
      <p>Download <a href="replay.py" download>replay.py</a> and run <code>python3 replay.py</code> with Python 3.10 or later. This separate example uses SQLite in memory. It requires no API key or external packages.</p>`)}
    </section>
    <section class="sources" aria-labelledby="sources"><h2 id="sources">Try the original test</h2>
      <p>The first six cases replay recorded results from a local Model Context Protocol (MCP) server. The extra test illustrates a separate SQLite run. Your choices stay in the browser. The demo never sends a trip or calls a model.</p>
      <p><a href="../../learning/ai-agent-mcp-queue.html">Trace the first agent’s answer</a> · <a href="https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp">Run the Python client</a></p>
      <p class="small">Built with AI assistance. This lab counts visits, starts, completed rounds of six, the extra test and outbound clicks in aggregate. <a id="quiet" href="?analytics=off">Open without analytics</a>.</p>
    </section>
  </div>
</article>`,
    footer:'      <p class="small"><a href="../../">Mateusz Pachulski</a> · <a href="../../measured/">More experiments</a> · <a href="../../#contact">Contact</a></p>'
  });
};
