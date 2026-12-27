'use strict';

module.exports = function opening(meta) {
  const {esc} = require('./build-learning');
  const {render} = require('./design-system');
  const replay = require('./lookup-replay');
  const records = require('../_learning/experiments/order-cache/observed.json').orders;
  const [jacket,shoes] = records.forward_separate;
  const [first,second] = records.forward_shared;
  if (first.asked !== '41' || second.asked !== '42' || second.result.id !== '41' ||
      first.sent.value !== 'Shipped' || second.sent.value !== 'Shipped' || shoes.sent.value !== 'Packing') {
    throw Error('Review the opening against the latest order trace.');
  }
  return `<header class="trip-story">
    <div class="trip-intro">
      <h1>${esc(meta.title)}</h1>
      <p>You placed two orders. The jacket was on its way. The shoes were still being packed.</p>
      <p>You asked about the jacket first. The shop saved “Shipped” under <b>your account</b>. When you asked about the shoes, it found that answer and used it again without checking the shoes.</p>
    </div>
    <figure class="mileage order-story">
      <figcaption>Two questions to the shop’s bot</figcaption>
      <table class="paper">
        <thead><tr><th scope="col">You ask about</th><th scope="col">Actual status</th><th scope="col">Bot says</th></tr></thead>
        <tbody>
          <tr><th scope="row">1. Jacket</th><td><strong>${esc(jacket.sent.value)}</strong></td><td>${esc(first.sent.value)}</td></tr>
          <tr><th scope="row">2. Shoes</th><td><strong>${esc(shoes.sent.value)}</strong></td><td class="mixup">${esc(second.sent.value)}</td></tr>
        </tbody>
      </table>
      <p class="says">“Yes, your shoes have shipped.”</p>
      <p class="order-source">“Shoes” came from your question. “Shipped” came from the jacket.</p>
    </figure>
  </header>
  <section class="trace-story" aria-labelledby="origin">
    <h2 id="origin">Why did the shop skip the second check?</h2>
    <p>If you ask twice about your jacket, the shop can answer faster the second time by keeping a copy of the first answer. The problem is how it decides you’ve asked the same question twice.</p>
    <p>It checks <b>“Have I answered this customer?”</b> It needs to check <b>“Have I answered this customer about this order?”</b></p>
    <h3 id="try">Try the same two questions again</h3>
    <p>The jacket has shipped. The shoes are still being packed. Change how the shop saves the first answer and watch what it says about the shoes.</p>
    ${replay.preview('orders')}
    <div class="trip-shortcut">${render('action','text',{text:'Play Still Green · Can you catch this bug with a test?',href:'../labs/still-green/#orders'})}</div>
    <h3>Where the order number gets lost</h3>
    <p>In this fictional shop, signing in tells the app you’re customer <b>7</b>. Tapping “Ask about this order” supplies the number of the purchase you tapped. The jacket is order <b>41</b> and the shoes are order <b>42</b>.</p>
    <ol class="walk">
      <li><b>You tap the jacket.</b> The app receives customer 7 and order 41. It has no answer saved for 7, so it reads order 41 from the database. It saves the result under the customer number alone.<span class="trace-value">Saved for customer 7 → 41 · Shipped</span></li>
      <li><b>You tap the shoes.</b> The app receives customer 7 and order 42. It finds an answer under 7. The code only reads the database when it finds nothing, so it uses the copy it already has.<span class="trace-value">Asked for 42 → found 41 · Shipped</span></li>
      <li><b>The app prepares the bot’s reply.</b> It copies the order number from the question and the status from the saved answer. The bot never sees the jacket’s number.<span class="trace-value">Sent to the bot → 42 · Shipped</span></li>
    </ol>
    <p><b>Why does the first question matter?</b> It fills the only space for customer 7. Start over and ask about the shoes first. Now the shop saves “Packing” and repeats it for the jacket, even though the jacket has shipped.</p>
    ${replay.more('orders')}
    <p class="small">The chat is illustrative. The replay uses recorded results from Python and a SQLite database. The experiment ends at the message a bot would receive.</p>
    <div class="trip-shortcut">${render('action','text',{text:'See the decision in Python ↓',href:'#the-gap'})}</div>
  </section>`;
};
