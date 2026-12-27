'use strict';

module.exports = function opening(meta) {
  const {esc} = require('./build-learning');
  const {render} = require('./design-system');
  const replay = require('./lookup-replay');
  return `<header class="trip-story">
    <div class="trip-intro">
      <p class="trip-kind">A Python experiment · Fictional shop</p>
      <h1>${esc(meta.title)}</h1>
      <p>Ask about the shoes first and the answer is right. Ask the same question after checking your jacket and the answer changes. Neither order’s status has changed.</p>
    </div>
    <figure class="mileage">
      <figcaption>What the shop has on file</figcaption>
      <div class="paper">
        <div><span>41 · Jacket</span><strong>Shipped</strong></div>
        <div><span>42 · Shoes</span><strong>Packing</strong></div>
      </div>
      <p class="ask"><b>1. Jacket</b> “Has it shipped?”<br>“Yes, your jacket has shipped.”</p>
      <p class="says"><b>2. Shoes</b> “Have they shipped?”<br>“Yes, your shoes have shipped.”</p>
    </figure>
  </header>
  <section class="trace-story" aria-labelledby="origin">
    <h2 id="origin">What the first question leaves behind</h2>
    <p>Imagine tapping “Ask about this order” next to each purchase. The shop knows you’re customer <b>7</b> because you signed in. The button supplies <b>41</b> or <b>42</b> from the row you tapped. The tracking code gets <em>both</em> numbers each time. In this example, the chat gets its shipping information from that code alone.</p>
    <p>Suppose you tap the jacket twice a second apart. To avoid looking up the same order twice, the code keeps a copy of the first answer. This short-lived store is a <b>cache</b>. The label it uses to find a copy is the <b>key</b>.</p>
    <p>Here’s the mistake. The code asks “Have I answered customer 7?” A yes tells it nothing about <em>which purchase</em> you tapped.</p>
    <ol class="walk">
      <li><b>Jacket. Nothing saved yet.</b> The code looks for key <code>7</code>. It’s missing, so the database has to answer. Only the jacket row matches customer 7 <em>and</em> order 41. The code saves the whole row under 7.<span class="trace-value">7 → 41 · Shipped</span></li>
      <li><b>Shoes. Same customer, different order.</b> The request is now <code>(7, 42)</code>. The key is still just <code>7</code>. There’s a copy under 7, so the code uses it immediately. It never asks the database for 42.<span class="trace-value">7 → 41 · Shipped</span></li>
      <li><b>The reply hides the mix-up.</b> To tell the chat which question it answered, the code repeats the number you asked for. It assumes the lookup was right and takes only the status from the saved row.<span class="trace-value">42 from the tap + Shipped from 41<br>→ 42 · Shipped</span></li>
    </ol>
    <p>Only the last step turns a visibly wrong record into a convincing answer about the shoes. The dialogue above illustrates that answer. The experiment measures what reaches the chat, without running a language model.</p>
    <h3 id="try">What if only the first tap changes?</h3>
    <p>Each run starts with an empty cache. Before reversing anything, try <b>Ask about shoes twice</b>. Only the first tap changes. Will the second tap read the database? The SQL trace shows each database query that ran.</p>
    ${replay('orders')}
    <p>Now try two different orders again. <b>Check returned ID</b> can catch the mismatch. <b>Use both IDs</b> changes which record the program finds in the first place. Watch what happens to the number of reads.</p>
    <div class="trip-shortcut">${render('action','text',{text:'Follow the exact branch in Python ↓',href:'#the-gap'})}</div>
  </section>`;
};
