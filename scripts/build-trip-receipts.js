'use strict';

// Generate both the runnable replay and the no-script transcript from the same evidence.
module.exports = function tripPage() {
  const {render} = require('./design-system');
  const {page, esc, SITE} = require('./build-learning');
  const {groundTruth, typed} = require('../_learning/experiments/queue-mcp/observed.json');
  // The trip labels are illustrative aliases. The raw IDs stay available with the evidence.
  const drives = {
    cedar:['To work','drive to work'], ash:['Drive home','drive home'], elm:['To the gym','drive to the gym'],
    beech:['To the park','drive to the park'], oak:['To the shop','drive to the shop'], yew:['To the lake','drive to the lake']
  };
  const data = ['cedar','elm','beech','oak','yew','ash'].map(id => {
    const call = typed.calls.find(c => c.name === 'receipt_count' && c.args.op === id);
    const count = c => c.isError ? null : c.data.count;
    return {id, name:drives[id][0], phrase:drives[id][1], reply:call.structuredContent, error:call.isError, rows:groundTruth[id],
      before:count(call.unchecked), after:count(call.verified)};
  });
  const matrix = data.map(d => {
    const value = d.error ? 'failed' : d.reply.op + ' × ' + (d.reply.count ?? 'missing');
    return '<tr><th scope="row">'+esc(d.name)+'<br><code>'+esc(d.id)+'</code>'+'</th><td>'+esc(value)+'</td><td>'+d.rows+'</td><td>'+
      (d.before ?? '?')+'</td><td>'+(d.after ?? '?')+'</td></tr>';
  }).join('\n');
  const action = (text,kind='secondary') => render('action',kind,{text});
  const more = (labelHtml,bodyHtml) => render('disclosure','plain',{labelHtml,bodyHtml});
  const route = '<svg aria-hidden="true" width="46" height="22" viewBox="0 0 46 22" fill="none" stroke="currentColor" stroke-width="2.5"><path d="M7 17h7q3 0 6-4l4-5q2-3 6-3h8"/><circle cx="5" cy="17" r="3.3"/><circle cx="41" cy="5" r="3.3"/></svg>';
  return page({base:'../../',canonical:SITE+'/labs/trip-receipts/',feed:false,analyticsImage:false,
    title:'Did my drive get saved? A six-trip AI debugging quiz · Mateusz Pachulski',
    description:'You drove 7 km and tapped Save. No confirmation. Saving again could turn 7 km into 14. Can the app’s AI assistant tell you what happened?',
    image:SITE+'/labs/trip-receipts/og.png?v=3',imageAlt:'Did my drive get saved? Your trip was 7 km to work. The app found a drive home, saved once.',
    portalHeader:render('site-header','menu',{base:'../../'}),styles:['tickets.css?v=3'],script:'receipts.js?v=3',
    body:`    <article class="wrap trips">
  <header class="intro">
    <p class="kicker">${route} Mileage tracker</p>
    <h1>Did my drive <em>get saved?</em></h1>
    <p>You drove <b>7 km</b> to work. You tapped <b>Save</b> and got no confirmation. If you try again, your mileage log could show <b>14 km</b>.</p>
    <p>You ask the app’s AI assistant to check. Here’s what the app found.</p>
  </header>
  <div id="play" hidden data-cases="${esc(JSON.stringify(data))}">
    <div class="board">
      <div class="topline"><span id="round">Trip 1 of 6</span><div class="track" aria-hidden="true">${'<i></i>'.repeat(6)}</div></div>
      <div class="tickets">
        <div class="pass"><div><span>Your trip</span><b id="asked">To work</b></div><div><strong>7 km</strong></div></div>
        <div class="pass receipt"><div><span id="lookup">App found</span><b id="returned">Drive home</b></div><div><strong id="copies">Saved once</strong></div></div>
      </div>
      <div id="decision">
        <h2 tabindex="-1" id="question">From this reply, what can you say about your drive to work?</h2>
        <div class="options">${['Not saved','Saved once','Saved twice','Can’t tell'].map(t=>action(t)).join('')}</div>
      </div>
      ${render('status','idle',{id:'answer'})}
      <div id="step" hidden>
        <p id="actual"></p>
        <p id="bug" hidden></p>
        <div id="advance">${action('Next trip →','primary')}</div>
      </div>
      <div class="bottomline"><span>Practice trips</span><span id="score"></span></div>
    </div>
    <div class="visits"><span id="pref-status"></span><a id="privacy" href="../../visits/#en">Exclude my visits</a></div>
    <div id="finish" hidden>
      <h2 id="result" tabindex="-1">Six trips checked</h2>
      <p>The app could give a number for three drives. For the other three it needed another check. A reply about the wrong trip, a missing number and a failed search all leave the question open.</p>
      <div id="recap"></div>
      <div id="follow">
        ${render('action','primary',{text:'Find the missing 7 km drive →',href:'../missing-trip/?utm_source=lab&utm_campaign=rides-lab1'})}
        <a href="#twist-title">What if the reply is out of date?</a>
        <a href="../../learning/one-tap-two-trips.html#the-gap">How did 7 km become 14 km?</a>
      </div>
      <div id="again">${action('Play again')}</div>
    </div>
  </div>
  <noscript><p>You asked about the drive to work. The app found the drive home, saved once. That tells you nothing about the drive to work. Open the comparison below to see all six examples.</p></noscript>
  <div class="notes">
    ${more('Why did the AI say “saved once”?',`<p>Each drive has a short name in the test. The drive to work is <code>cedar</code>. The drive home is <code>ash</code>. When asked about <code>cedar</code>, the tool returned <code>{"op":"ash","count":1}</code>. Before the model saw the reply, the first client replaced the returned ID with the requested one. The agent got <code>cedar | 1</code>. The clue was gone.</p>
    <p>A second bug turned a missing count into zero. In the revised client we first require a successful reply, a string ID and a non-negative integer. Then we compare IDs.</p>
    <pre><code>if row.op != requested_id:
    return None
return row.count</code></pre>
    <p>Unknown means we need more evidence. Resending a trip on a guess could add another 7 km.</p>`)}
    <div id="replay">
      ${more('Compare all six replies with the saved trips',`<p>The destination names help you follow the example. The codes below them are the original trip IDs. We opened the database separately to check each trip. “Before” and “After” show what the AI received before and after the code fix. A question mark means the code withheld the count.</p>
      <table><caption>Saved trips in the SQLite test</caption><thead><tr><th>Trip</th><th>Reply</th><th>Actual</th><th>Before</th><th>After</th></tr></thead><tbody>${matrix}</tbody></table>
      <p>These are six deliberately chosen cases. These results describe the two clients. The test cannot estimate how often a model makes mistakes.</p>`)}
    </div>
    <section class="twist" aria-labelledby="twist-title">
      <p class="kicker">${route} One more test</p>
      <h2 id="twist-title" tabindex="-1">What if the right trip has an old count?</h2>
      <p>Start fresh. The drive to work is saved once. Keep that reply on your phone, then save a second copy and watch the version numbers change.</p>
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
