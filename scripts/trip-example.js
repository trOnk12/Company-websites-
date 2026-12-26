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
        <p class="trip-kind">AI debugging · Practice</p>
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
      <h2 id="origin">It reused the answer for Tuesday</h2>
      <p>The assistant can’t see the report. When you select Monday’s trip, it sends your driver number and the trip ID to a program that counts matching entries. Here’s one way that program can get it wrong.</p>
      <ol class="walk">
        <li><b>First you check Tuesday.</b> The app finds one entry. To answer repeated questions faster, it saves that result under your driver number, <b>7</b>.</li>
        <li><b>Then you check Monday.</b> Same driver, different trip. The app looks under driver 7, finds Tuesday’s answer and skips the database lookup for Monday.</li>
        <li><b>The code assumes it found the right trip.</b> It copies the trip ID from your question and the count from Tuesday’s answer. The assistant receives <b>“Monday · 1 entry”</b>.</li>
      </ol>
      <h3 id="try">What if you check Monday first?</h3>
      <p>Each run starts with no saved answers. Reverse the searches. Then add the trip ID to the driver number. Together they form a unique label, or <b>key</b>, for each saved answer. Monday’s ID is <code>cedar</code>. Tuesday’s is <code>ash</code>.</p>
      ${require('./lookup-replay')('trips')}
      <h3>Who can still catch the mistake?</h3>
      <p>The app can, just before it prepares the answer for the assistant. It still has both IDs. It asked for Monday (<code>cedar</code>) and got Tuesday (<code>ash</code>). It can stop there and tell the assistant “I couldn’t verify Monday’s count.” Once the app replaces Tuesday’s ID with Monday’s, the assistant can no longer see the mismatch.</p>
      <p>A fresh count of Monday’s records found <b>two entries</b>. One drive was listed twice.</p>
      <p>Both copies share the same trip ID. Two genuine drives on Monday would have different IDs. This example starts with the duplicate already stored. <a href="../../learning/one-tap-two-trips.html#the-gap">See how a retry can create one</a>.</p>
      <p class="small">The trips and conversation are fictional. The replay above uses saved answers. In the separate test below I deliberately made the Monday lookup return Tuesday’s record so I could test the ID check.</p>
    </section>`;
};
module.exports={trips,opening};
