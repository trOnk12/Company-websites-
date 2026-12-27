'use strict';
// Days and dialogue are illustrative. Keep the original MCP results separate from the cache replay.
const {typed,groundTruth} = require('../_learning/experiments/queue-mcp/observed.json');
const days={cedar:'Monday',ash:'Tuesday',elm:'Wednesday',beech:'Thursday',oak:'Friday',yew:'Saturday'};
const trips=Object.keys(days).map(id=>{
  const c=typed.calls.find(x=>x.name==='receipt_count' && x.args.op===id);
  const km=typed.calls.find(x=>x.name==='pending').structuredContent.items.find(i=>i.op===id).km;
  return {id,name:days[id],km,reply:c.structuredContent,error:c.isError,rows:groundTruth[id],
    before:c.unchecked.data?.count??null,after:c.verified.data?.count??null};
});
const opening=meta=>{
  const {render}=require('./design-system');
  const shortcut=render('action','text',{text:'Try six examples ↓',href:'#practice'});
  const {esc}=require('./build-learning');
  const [mon,tue]=trips;
  if (mon.km!==7 || mon.rows!==2 || mon.reply.op!==tue.id || mon.reply.count!==1 ||
      mon.before!==1 || mon.after!==null || tue.after!==1 || tue.rows!==1)
    throw Error('Update the mileage story before publishing a different recording');
  return `<header class="trip-story">
      <div class="trip-intro">
        <p class="trip-kind">Fictional dialogue · Python experiment</p>
        <h1>${esc(meta.title)}</h1>
        <p>${esc(meta.summary)}</p>
      </div>
      <figure class="mileage">
        <figcaption>Monday’s mileage report</figcaption>
        <div class="paper">
          <div><span>09:00 · Client visit</span><strong>7 km</strong></div>
          <div><span>09:00 · Client visit</span><strong>7 km</strong></div>
          <div><b>Total</b><strong>14 km</strong></div>
        </div>
        <p class="ask"><b>You</b> “Is Monday’s trip listed twice?”</p>
        <p class="says"><b>AI assistant</b> “I found one entry for Monday.”</p>
      </figure>
      <div class="trip-shortcut">${shortcut}</div>
    </header>
    <section class="trace-story" aria-labelledby="origin">
      <h2 id="origin">How Tuesday’s count can land on Monday</h2>
      <p>Monday’s drive has two saved rows with the same trip ID, <code>cedar</code>. Tuesday’s drive has one row with ID <code>ash</code>. Each row adds 7 km to the report. The assistant can’t see the report. It gets a trip ID from the selected drive and asks the app to count its rows.</p>
      <p>Why would Monday’s question get Tuesday’s count? This Python example starts with an empty store of recent answers, called a cache. Saving a count avoids doing the same work if you ask twice. The bug is deciding what counts as “the same”.</p>
      <ol class="walk">
        <li><b>Check Tuesday first.</b> The app looks under your driver number, 7. Nothing is saved yet, so it counts rows matching driver 7 and trip <code>ash</code>. One row matches. It saves the result under the driver number alone.<span class="trace-value">7 → ash · 1 entry</span></li>
        <li><b>Check Monday.</b> The request changes to <code>(7, cedar)</code>. The label used to find the copy, called a key, is still <code>7</code>. A saved answer exists under 7. The code only counts rows if the key is missing. It never counts Monday’s two rows.<span class="trace-value">7 → ash · 1 entry</span></li>
        <li><b>The app builds a reply.</b> It takes <code>cedar</code> from your question and 1 from the saved result. That removes the only sign that the count came from Tuesday. The assistant gets <b>“Monday · 1 entry”</b>.<span class="trace-value">cedar from the tap + 1 from ash</span></li>
      </ol>
      <h3 id="try">What if only the first trip changes?</h3>
      <p>Each replay starts with an empty cache. Try <b>Check Monday twice</b>. The second lookup still uses a saved answer. Which trip supplied it this time? Then ask about both trips and try <b>Use both IDs</b> to give each trip its own key.</p>
      ${require('./lookup-replay')('trips')}
      <h3>Who can still catch the mistake?</h3>
      <p>The app can, just before it prepares the answer for the assistant. It still has both IDs. It asked for Monday (<code>cedar</code>) and got Tuesday (<code>ash</code>). It can stop there and tell the assistant “I couldn’t verify Monday’s count.” Once the app replaces Tuesday’s ID with Monday’s, the assistant can no longer see the mismatch.</p>
      <p>A fresh count of Monday’s records found <b>two entries</b>. One drive was listed twice.</p>
      <p>Both copies share the same trip ID. Two genuine drives on Monday would have different IDs. This example starts with the duplicate already stored. <a href="../../learning/one-tap-two-trips.html#the-gap">See how a retry can create one</a>.</p>
      <p class="small">The trips and conversation are fictional. The replay above uses saved answers. In the separate test below I deliberately made the Monday lookup return Tuesday’s record so I could test the ID check.</p>
    </section>`;
};
module.exports={trips,opening};
