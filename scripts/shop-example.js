'use strict';

module.exports = function opening(meta) {
  const {esc} = require('./build-learning');
  const {render} = require('./design-system');
  const replay = require('./lookup-replay');
  return `<header class="trip-story">
    <div class="trip-intro">
      <p class="shop-related">Related · <a href="mcp-wrong-trip.html">MCP and the wrong trip ID</a></p>
      <h1>${esc(meta.title)}</h1>
      <p>${esc(meta.summary)}</p>
    </div>
    <figure class="mileage">
      <figcaption>Your orders · Customer 7</figcaption>
      <div class="paper">
        <div><span>41 · Jacket</span><strong>Shipped</strong></div>
        <div><span>42 · Shoes</span><strong>Packing</strong></div>
      </div>
      <p class="ask"><b>You</b> “Have my shoes shipped?”</p>
      <p class="says"><b>Shop assistant</b> “Yes, your shoes have shipped.”</p>
    </figure>
  </header>
  <section class="trace-story" aria-labelledby="origin">
    <h2 id="origin">The shop never looked up the shoes</h2>
    <p>Imagine tapping “Ask about this order” next to the shoes. That button gives the bot the order number. The bot asks the shop’s tracking service for the status of <b>order 42, customer 7</b>.</p>
    <p>The service saves answers so it can handle repeat questions without reading the database again. The bug is how it decides that a question is a repeat.</p>
    <ol class="walk">
      <li><b>First you check the jacket.</b> The service reads order 41 from the database. It saves “41 · Shipped” under your customer number alone, <b>7</b>.</li>
      <li><b>Then you check the shoes.</b> The service receives order 42 but looks for a saved answer using only <b>7</b>. It finds “41 · Shipped” and skips the database. The shoes never get checked.</li>
      <li><b>The service puts the wrong number on the answer.</b> It assumes the status belongs to the order you asked about. So it copies <b>42</b> from the request and <b>Shipped</b> from the jacket’s record. The bot gets <b>“42 · Shipped”</b>.</li>
    </ol>
    <p>By the time the bot sees the answer, there’s no trace of order 41.</p>
    <h3 id="try">What if you ask about the shoes first?</h3>
    <p>Each run starts with no saved answers. Reverse the questions. Then add the order number to the label the service uses to find a saved answer. That label is called a <b>key</b>.</p>
    ${replay('orders')}
    <p class="small">This is a fictional shop. The dialogue illustrates the data a bot would receive. The four runs above replay a Python program with a real SQLite database. No chatbot runs on this page.</p>
    <div class="trip-shortcut">${render('action','text',{text:'See the Python code ↓',href:'#the-gap'})}</div>
  </section>`;
};
