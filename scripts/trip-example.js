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
  const replay=require('./lookup-replay');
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
      <h2 id="origin">How could the app mix up two days?</h2>
      <p>Tuesday’s trip appears once. The app keeps that count so it can answer faster if you ask again. But it only checks “Is this the same driver?” You’re the same driver on both days, so Monday’s question gets Tuesday’s answer.</p>
      <p>The report counts the actual rows. The assistant sees only the answer the app gives it. That’s how you can see two entries while the assistant reports one.</p>
      <h3 id="try">Try saving one answer per trip</h3>
      <p>Tuesday has one entry. Monday has two. Check Tuesday, then Monday. Change how the app saves the first count.</p>
      ${replay.preview('trips')}
      <h3>Follow the two trip numbers</h3>
      <p>In this example, the signed-in driver has number <b>7</b>. Selecting a drive gives the app its unique trip ID. Tuesday’s is <code>ash</code> and Monday’s is <code>cedar</code>.</p>
      <ol class="walk">
        <li><b>Tuesday.</b> The app has no answer saved for driver 7. It counts one row for trip <code>ash</code> and saves that result under 7.<span class="trace-value">Saved for driver 7 → ash · 1 entry</span></li>
        <li><b>Monday.</b> The app asks for <code>cedar</code>. It finds a saved count for 7, so the code that counts Monday’s rows never runs.<span class="trace-value">Asked for cedar → found ash · 1 entry</span></li>
        <li><b>The reply.</b> The app pairs Monday’s ID with Tuesday’s count. The assistant sees <b>“Monday · 1 entry”</b>.<span class="trace-value">Sent to the assistant → cedar · 1 entry</span></li>
      </ol>
      ${replay.more('trips')}
      <h3>Who can still catch the mistake?</h3>
      <p>The app can, just before it prepares the answer for the assistant. It still has both IDs. It asked for Monday (<code>cedar</code>) and got Tuesday (<code>ash</code>). It can stop there and tell the assistant “I couldn’t verify Monday’s count.” Once the app replaces Tuesday’s ID with Monday’s, the assistant can no longer see the mismatch.</p>
      <p>A fresh count of Monday’s records found <b>two entries</b>. One drive was listed twice.</p>
      <p>Both copies share the same trip ID. Two genuine drives on Monday would have different IDs. This example starts with the duplicate already stored. <a href="../../learning/one-tap-two-trips.html#the-gap">See how a retry can create one</a>.</p>
      <p class="small">The trips and conversation are fictional. The replay above uses saved answers. In the separate test below I deliberately made the Monday lookup return Tuesday’s record so I could test the ID check.</p>
    </section>`;
};
module.exports={trips,opening};
