'use strict';
// A single worked example on both entry points. Dates and dialogue illustrate the recorded run.
const {typed,groundTruth} = require('../_learning/experiments/queue-mcp/observed.json');
const days={cedar:'Monday',ash:'Tuesday',elm:'Wednesday',beech:'Thursday',oak:'Friday',yew:'Saturday'};
const trips=Object.keys(days).map(id=>{
  const c=typed.calls.find(x=>x.name==='receipt_count' && x.args.op===id);
  const km=typed.calls.find(x=>x.name==='pending').structuredContent.items.find(i=>i.op===id).km;
  return {id,name:days[id],km,reply:c.structuredContent,error:c.isError,rows:groundTruth[id],
    before:c.unchecked.data?.count??null,after:c.verified.data?.count??null};
});
const opening=(meta,practice=false)=>{
  const {render}=require('./design-system');
  const shortcut=render('action','text',practice
    ? {text:'Try six examples ↓',href:'#practice'}
    : {text:'Trace the bug in Python ↓',href:'#the-gap'});
  const {esc}=require('./build-learning');
  const [mon,tue]=trips;
  if (mon.km!==7 || mon.rows!==2 || mon.reply.op!==tue.id || mon.reply.count!==1 ||
      mon.before!==1 || mon.after!==null || tue.after!==1 || tue.rows!==1)
    throw Error('Update the mileage story before publishing a different recording');
  return `<header class="trip-story">
      <div class="trip-intro">
        <p class="trip-kind">AI debugging · ${practice?'Practice':'Python walkthrough'}</p>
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
      <h2 id="origin">Where did “one” come from?</h2>
      <p><strong>Tuesday’s trip.</strong> The AI can’t see your report. It asks the app to look up Monday’s trip. Imagine the app has kept an earlier answer about Tuesday and sends it back by mistake. I simulated that mix-up in the test.</p>
      <dl>
        <div><dt>The AI asks about</dt><dd>Monday</dd></div>
        <div><dt>The search returns</dt><dd><strong>${days[mon.reply.op]}</strong> · ${mon.reply.count} entry</dd></div>
        <div><dt>The code tells the AI</dt><dd><strong>${mon.name}</strong> · ${mon.before} entry</dd></div>
      </dl>
      <p>The search found the wrong trip. Then the code copied <b>Monday</b> from the question and kept the <b>1</b> from Tuesday’s answer. By the time Monday’s answer reached the AI, the clue was gone.</p>
      <h3>How to catch it</h3>
      <p>Check whether the trip you asked for is the one the search found. Here, Monday and Tuesday don’t match. The assistant should say “I couldn’t verify Monday’s trip.” If you’d asked about Tuesday, the very same answer would be right.</p>
      <p>A separate check of Monday’s records found two entries. Remove the duplicate from the report and the total falls from 14 km to <b>7 km</b>.</p>
      <p>This example uses one trip per day. The app gives each trip a unique label, called a trip ID. Both copies of Monday’s visit share that ID. Two separate visits on Monday would have different IDs.</p>
      <p class="small">The report and dialogue illustrate a recorded test with fictional trips.</p>
    </section>`;
};
module.exports={trips,opening};
