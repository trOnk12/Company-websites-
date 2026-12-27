'use strict';

const assert = require('node:assert/strict');
const {render} = require('./design-system');

// Rebuild the transcript and the interactive state from one local run.
// python3 labs/missing-trip/rides.py > labs/missing-trip/rides.json
module.exports = function missingTrip() {
  const {page,esc,SITE} = require('./build-learning');
  const data = require('../labs/missing-trip/rides.json');
  const {cases,expected} = data;
  assert.deepEqual(expected,[{time:'08:00',km:7},{time:'18:00',km:7}]);
  assert.deepEqual(cases.map(c=>[c.keys,c.km,c.exact]),[
    ['ABB',14,false],['AAB',14,true],['AAA',7,false],['ABC',21,false]
  ]);
  const attempts = [expected[0],expected[0],expected[1]];
  for(const c of cases) {
    const rows = new Map(), outcome = [];
    for(const [i,key] of Array.from(c.keys).entries()) {
      const row = rows.get(key);
      outcome.push(!row?'inserted':row.time===attempts[i].time && row.km===attempts[i].km?'replay':'conflict');
      if(!row) rows.set(key,{op:key,...attempts[i]});
    }
    assert.deepEqual(c.rows,[...rows.values()]);
    assert.deepEqual(c.guarded,outcome);
    assert.deepEqual(c.accepted,outcome.map(x=>x==='inserted'));
    assert.equal(c.aggregate,c.rows.length===2 && c.km===14);
  }
  const action=(text,variant='secondary',href)=>render('action',variant,{text,href});
  const more=(labelHtml,bodyHtml)=>render('disclosure','plain',{labelHtml,bodyHtml});
  const resultRows=cases.map(c=>`<tr><th scope="row">${c.keys}</th><td>${c.rows.map(r=>r.time).join(' · ')}</td><td>${c.km}</td><td>${c.exact?'Yes':'No'}</td></tr>`).join('\n');
  const ledger=`
    <div class="dispatch">
      <div class="report-label">App report <span>End of day</span></div>
      <p class="mileage">14 <span>km</span></p>
      <div class="checks"><span>✓ 2 trips</span><span>✓ 14 km</span></div>
    </div>
    <div class="report-actions" hidden>${action('Inspect the saved trips →','primary')}</div>
    <noscript><p>Open “Compare all four runs” below to inspect the saved trips.</p></noscript>`;
  return page({base:'../../',canonical:SITE+'/labs/missing-trip/',feed:false,analyticsImage:false,
    title:'14 km. One trip is missing. An interactive SQLite retry puzzle · Mateusz Pachulski',
    description:'The phone logged two trips and the right distance. Inspect the saved rows, fix a retry key and compare four SQLite runs.',
    image:SITE+'/labs/missing-trip/og.png',imageAlt:'Two drives, 7 km at 08:00 and 7 km at 18:00. The database total is 14 km. One trip is missing.',
    styles:['rides.css'],script:'rides.js?v=4',portalHeader:render('site-header','menu',{base:'../../',current:'courses'}),
    body:`    <article class="wrap rides">
    <nav class="lesson-context" aria-label="Breadcrumb"><a href="../../course/">Courses</a><span aria-hidden="true">/</span><a href="../../course/#labs">Practice labs</a></nav>
  <div class="opening">
    <header>
      <p class="label"><svg aria-hidden="true" width="46" height="22" viewBox="0 0 46 22" fill="none" stroke="currentColor" stroke-width="2.6"><path d="M7 17h7q3 0 6-4l4-5q2-3 6-3h8"/><circle cx="5" cy="17" r="3.3"/><circle cx="41" cy="5" r="3.3"/></svg> SQLite debugging lab</p>
      <h1 id="puzzle-title" tabindex="-1"><em>14 km.</em> One trip is missing.</h1>
      <p>You drove 7 km to work at <b>08:00</b> and 7 km home at <b>18:00</b>. The app tried to save the morning drive twice because the first reply went missing.</p>
    </header>
    <div class="report" role="group" aria-label="Daily mileage report">
      <div class="paper">
        <p class="report-label">Actual drives</p>
        <div class="drive"><span>08:00</span><i></i><span>7 km</span></div>
        <div class="drive"><span>18:00</span><i></i><span>7 km</span></div>
      </div>${ledger}
    </div>
  </div>
  <div class="reading">
    <section id="case" hidden data-runs="${esc(JSON.stringify(cases))}" aria-labelledby="case-title">
      <p class="label">01 / Saved trips</p>
      <h2 tabindex="-1" id="case-title">The app saved the morning drive twice.</h2>
      <div class="pair">${cases[0].rows.map(r=>`<div><span>Key ${r.op}</span><b>${r.time}</b>${r.km} km</div>`).join('')}</div>
      <p>The app sent three requests. Each carried a letter called a <b>key</b>. The database kept the first trip it saw for each letter.</p>
      <p>The first save used <b>A</b>. The retry used <b>B</b>, so the same drive got a second row. At 18:00 the app sent <b>B</b> again. That letter was taken.</p>
      <div id="bench">
        <p class="label">02 / Replay the writes</p>
        <h2>Which sequence saves each drive exactly once?</h2>
        <p>Pick a sequence. Its letters are the keys for the morning save, the retry and the drive home. Each run starts with an empty database.</p>
        <div class="console">
          <div class="presets" role="group" aria-label="Keys for morning, retry and evening">${['AAA','ABB','AAB','ABC'].map(k=>action(k)).join('')}</div>
          <table class="attempts">
            <thead><tr><th scope="col">Request</th><th scope="col">Key</th><th scope="col">Write</th></tr></thead>
            <tbody>${['08:00','08:00 retry','18:00'].map(t=>`<tr><th scope="row">${t}</th><td></td><td></td></tr>`).join('')}</tbody>
          </table>
          <div id="totals"></div>
          ${render('status','idle',{id:'outcome'})}
        </div>
        <p class="hint" id="guard"></p>
        <div id="share">
          ${action('Copy puzzle link')} ${action('Replay from the start','text','#main')}
          ${render('status','idle',{id:'copied'})}
        </div>
      </div>
    </section>
    <section class="proof">
      <h2>What would your test catch?</h2>
      <p>Two of the four runs pass a test that checks the trip count and total distance. Only one contains both real trips. Compare every saved time and distance with the expected list, including repeated entries.</p>
      ${more('Compare all four runs',`<p>Each sequence gives the key for 08:00, the retry and 18:00, in that order. SQLite keeps the first row for each key. The first save always succeeds.</p>
        <table class="matrix"><caption>Recorded SQLite results</caption><thead><tr><th scope="col">Keys</th><th scope="col">Saved times</th><th scope="col">km</th><th scope="col">Exact?</th></tr></thead><tbody>${resultRows}</tbody></table>
        <p>In ABB the retry takes B before the evening trip can use it. AAB lets the morning save keep A on retry and reserves B for the drive home.</p>
        <p>These are four selected sequences for a single account on a single day. Times distinguish the two drives here. Real apps need a stable identity for each intended save.</p>`)}
      ${more('Read the SQL and run it locally',`<p>The database requires each key (<code>op</code>) to be unique. For a repeated key it skips the write.</p>
        <pre><code>INSERT INTO rides VALUES (?, ?, ?)
ON CONFLICT(op) DO NOTHING</code></pre>
        <p>A second run compares the stored time and distance with the incoming values when a key repeats. In ABB this flags the evening request as a conflict. The earlier duplicate already exists. The conflict check cannot undo it.</p>
        <p>Save <a href="rides.py" download>rides.py</a> and run <code>python3 rides.py</code> with Python 3.10+ and SQLite 3.24+. It uses an in-memory database. Compare its output with <a href="rides.json">the recorded results</a> from Python ${esc(data.python)} and SQLite ${esc(data.sqlite)}.</p>
        <p>The page replays those results. The script models sequential writes with synthetic data. It assumes the lost reply and never opens a network connection. See <a href="https://sqlite.org/lang_upsert.html">SQLite’s conflict rules</a>.</p>`)}
      <p>On the phone, save the key with the pending trip before the first send. Reuse it for retries. Give the next drive a fresh key.</p>
      <p class="further">${action('Retry without charging twice →','primary','../../course/sysdesign/10-retry-without-charging-twice.html')}</p>
      <p><a id="origin" href="../../learning/one-tap-two-trips.html#the-gap">Same requests, different trip counts</a> · <a id="other" href="../trip-receipts/#practice">Check six AI tool replies</a></p>
    </section>
    <section class="contact"><h2>Could a retry duplicate a booking?</h2>
      <p>I can test one scenario on a test copy of your app and check it again after your fix. <a id="offer" href="../../automatyzacja/#zakres" hreflang="pl">See what the 249 zł review covers (in Polish)</a>.</p>
      <p class="email">${action('Email me about a retry bug','secondary','mailto:m.pachulski94@gmail.com?subject=App%20review%20%E2%80%93%20missing%20trip')}</p>
      <p class="hint">Tell me what you expected and what the app did. Please leave out customer data, credentials and private code.</p>
    </section>
    <p class="small">Built with AI assistance. This page counts visits, inspections, replays and link actions in aggregate. Your key choices stay on this device. <a id="quiet" href="?analytics=off">Open without analytics</a>. <a href="../../visits/#en">Exclude my visits</a>.</p>
  </div>
</article>`,
    footer:'      <p class="small"><a href="../../">Mateusz Pachulski</a> · <a href="../../learning/">Articles</a> · <a href="../../#contact">Contact</a></p>'
  });
};
