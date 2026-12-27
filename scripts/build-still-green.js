'use strict';

const { page, SITE, esc } = require('./build-learning');
const { render } = require('./design-system');

function action(id, text, variant = 'secondary') {
  return render('action', variant, { text }).replace('<button ', `<button id="${id}" `);
}

function phone(id, name) {
  const button = action('sg-handset-' + id, name);
  return button.replace('class="button"', 'class="button sg-phone"')
    .replace('>' + name + '</button>', '><span>' + name + '</span><strong id="sg-phone-' + id + '">Ready</strong><span class="sg-announce"></span></button>');
}

// Share the article’s Python runs with the game. Keep both the original row
// and the reply so the player's test can run on either side of the handoff.
function shopRuns() {
  const { orders } = require('../_learning/experiments/order-cache/observed.json');
  const runs = {};
  for (const events of Object.values(orders)) {
    const key = events.map(e => e.asked).join('-') + (Array.isArray(events[0].key) ? '-fixed' : '');
    if (runs[key] || events.length !== 2) throw Error('Unexpected order run ' + key);
    runs[key] = events.map(({ asked, result, sent, reads }) => ({ asked, result, sent, reads }));
  }
  for (const [id, status] of [['41', 'Shipped'], ['42', 'Packing']]) {
    for (const next of ['41', '42']) {
      const pair = id + '-' + next;
      const [a, b] = runs[pair];
      const fixed = runs[pair + '-fixed'][1];
      if (a.result.value !== status || a.reads !== 1 || b.reads !== 0 || b.result.id !== id ||
          fixed.result.id !== next || fixed.reads !== Number(id !== next))
        throw Error('Review the shop game against the new recording.');
    }
  }
  return esc(JSON.stringify(runs));
}

module.exports = function stillGreen() {
  const base = '../../';
  const url = SITE + '/labs/still-green/';
  const links = render('section-nav', 'links', {
    label: 'Choose a case',
    links: [{ href: '#race', text: 'Parking' }, { href: '#search', text: 'Search' }, { href: '#trip', text: 'Mileage' }, { href: '#orders', text: 'Orders' }],
  });
  const fallback = render('disclosure', 'plain', {
    labelHtml: 'Read the four cases without JavaScript',
    bodyHtml: `<h2>One parking spot</h2>
      <p>Ada checks the spot, then Ben checks it. Both see a free spot. Ada books it first. The app can’t add Ben to the parking list because Ada took the spot. It uses Ben’s earlier “Free” result to decide what to tell him. His phone says “Booked” too. One owner is saved and both requests have replies. The missing test checks that only the saved owner gets a confirmation.</p>
      <p>Now repeat the same moves and confirm only a booking that actually changed the record. Ada sees “Booked” and Ben sees “Full”. <a href="../parking-design/#confirmations">Check all six orders in the parking lab</a>.</p>
      <h2>Search</h2>
      <p>A button shows a magnifying glass and opens Search. Its icon supplies the name “Search”. Remove that name and both the screenshot and tap tests still pass. A test of the merged button name catches the change. It also accepts a button that provides the same name itself.</p>
      <h2>Mileage</h2>
      <p>You save a 7 km drive. The server stores it, but the reply gets lost. Your phone retries with a fresh request ID. If the server checks only request IDs, it saves the same trip again. Both attempts ran and the last reply says “saved”, yet the report shows 14 km. Compare the rows against the intended trips. Two different drives of 7 km should still count twice.</p>
      <h2>Orders</h2>
      <p>In this shop simulation the jacket has shipped. The shoes are still being packed. Ask about the jacket first. The shop saves “Shipped” under your account so it can answer faster next time. Ask about the shoes. Your account already has an answer, so the shop skips the second lookup.</p>
      <p>The bot gets “Shoes” from your question and “Shipped” from the jacket. The name matches and the status is a real one. A better test checks which order supplied the status before the reply gets its name. Saving each order separately makes the shop look up the shoes. <a href="../../learning/ai-agent-mcp-queue#try">Compare both runs</a>.</p>`,
  });
  return page({
    base, canonical: url, feed: false, analyticsImage: false,
    title: 'Still Green – Break the app, then catch the bug · Mateusz Pachulski',
    description: 'Can you break the app while both tests pass? Try Parking, Search, Mileage or Orders. Find the missing test or challenge a teammate.',
    image: url + 'og.png?v=3', imageAlt: 'Still Green. Tests pass. App fails. In the parking puzzle, two phones show “Booked” for a single spot.',
    portalHeader: render('site-header', 'menu', { base, current: 'courses' }),
    styles: ['game.css?v=4'], script: 'game.js?v=4',
    body: `    <article class="wrap sg">
      <div class="sg-head">
        <h1>Still Green</h1>
        <div id="sg-nav" hidden><span id="race"></span><span id="search"></span><span id="trip"></span><span id="orders"></span>${links}</div>
      </div>
      <div id="sg-fallback">
        <p>Break the app while both tests pass. Then switch roles and catch the bug. Enable JavaScript to play or read the worked examples here.</p>
        ${fallback}
      </div>
      <div id="sg-game" hidden>
        <div class="sg-intro">
          <p id="sg-phase" class="eyebrow"></p>
          <h2 tabindex="-1" id="sg-title" aria-describedby="sg-story"></h2>
          <p id="sg-story"></p>
        </div>
        <div class="sg-board">
          <div class="sg-evidence">
            <div id="sg-parking" hidden>
              ${phone('a', 'Ada')}
              <div class="sg-space">
                <svg viewBox="0 0 56 40" width="56" height="40" fill="none" aria-hidden="true">
                  <path d="M3 3v34h50V3" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"/>
                  <path d="M23 27V7h7a6 6 0 1 1 0 12h-7" stroke="currentColor" stroke-width="4" stroke-linejoin="round"/>
                </svg>
                <span>Spot owner</span><strong id="sg-owner">Free</strong>
              </div>
              ${phone('b', 'Ben')}
            </div>
            <div id="sg-shop" hidden data-runs="${shopRuns()}">
              <table aria-label="Compare the bot’s replies with the warehouse">
                <thead><tr><th scope="col">Order</th><th scope="col">Warehouse</th><th scope="col">Bot says</th></tr></thead>
                <tbody>
                  <tr><th scope="row">Jacket</th><td>Shipped</td><td id="sg-status-41">—</td></tr>
                  <tr><th scope="row">Shoes</th><td>Packing</td><td id="sg-status-42">—</td></tr>
                </tbody>
              </table>
            </div>
            <div id="sg-preview">
              <div id="sg-search" role="img" aria-label="Round search button with a magnifying glass">
                <svg viewBox="0 0 48 48" width="48" height="48" stroke="currentColor" fill="none" stroke-width="4" stroke-linecap="round" aria-hidden="true">
                  <circle cx="20" cy="20" r="12"/><path d="M29 29L40 40"/>
                </svg>
              </div>
              <div id="sg-receipt" hidden><span>Trip report</span><strong id="sg-km">7 km</strong></div>
            </div>
            <div class="sg-checks" id="sg-checks">
              <div id="sg-check1"></div>
              <div id="sg-check2"></div>
            </div>
            <div id="sg-builds" hidden></div>
          </div>
          <div class="sg-turn">
            <h3 id="sg-prompt"></h3>
            <div id="sg-moves" hidden>
              <span role="status" id="sg-announce" class="sg-announce"></span>
              <div class="sg-drivers">
                ${action('sg-ada', 'Ada · Check')}
                ${action('sg-ben', 'Ben · Check')}
              </div>
              <ol id="sg-order" aria-label="Your moves"></ol>
              <div class="sg-line">
                <span id="sg-found"></span>
                ${action('sg-undo', 'Undo')}
              </div>
            </div>
            <div id="sg-ask" hidden>
              <div class="sg-drivers" role="group" aria-labelledby="sg-prompt">
                ${action('sg-jacket','Jacket')}
                ${action('sg-shoes','Shoes')}
              </div>
              <div id="sg-shop-turn" role="status" aria-atomic="true">
                <strong id="sg-shop-answer"></strong>
                <p id="sg-shop-reason"></p>
              </div>
            </div>
            <div id="sg-choices" role="group" aria-labelledby="sg-prompt">
              ${[1,2,3].map(() => render('action','secondary',{ text: '' })).join('\n              ')}
            </div>
            ${render('status','idle',{ id:'sg-message' })}
            <div id="sg-retry" hidden>${action('sg-retry-button','Try a different order','primary')}</div>
            <div id="sg-replay" hidden>
              <h3 id="sg-replay-title">Same moves with the fix</h3>
              <p id="sg-replay-moves"></p>
              <table aria-labelledby="sg-replay-title">
                <thead><tr><th scope="col">Phone</th><th scope="col">Before</th><th scope="col">After</th></tr></thead>
                <tbody>
                  <tr><th scope="row">Ada</th><td>Booked</td><td id="sg-fixed-a"></td></tr>
                  <tr><th scope="row">Ben</th><td>Booked</td><td id="sg-fixed-b"></td></tr>
                </tbody>
              </table>
              <p id="sg-fix"></p>
            </div>
            <div id="sg-shop-fix" hidden>
              <h3>Same questions, separate answers</h3>
              <p id="sg-shop-change"></p>
              <strong id="sg-shop-after"></strong>
              ${render('disclosure', 'plain', {
                labelHtml: 'Run this test in Python',
                bodyHtml: `<p>Save <a href="../trip-receipts/lookup.py">lookup.py</a> and put this code in a file called <code>test_orders.py</code> beside it. Run <code>python3 test_orders.py</code> with Python 3.10 or later.</p>
                  <pre><code id="sg-shop-test"></code></pre>
                  <p>The first run should fail with <code>AssertionError</code>. It compares the original order number with the one requested. Change <code>fixed=False</code> to <code>fixed=True</code> and run it again. A pass prints nothing.</p>
                  <p>This test can still pass with an outdated status for the right order. <a href="../../course/backend-ops/11-cache">Try a stale copy</a>.</p>`
              })}
            </div>
            <div id="sg-success" hidden>
              ${action('sg-next','Switch roles','primary')}
              ${action('sg-again','Try another order')}
              ${action('sg-share','Copy a challenge link for a teammate')}
              ${render('status','idle',{ id:'sg-copied' })}
              <label id="sg-manual" hidden>Copy this challenge link
                <input readonly id="sg-link" type="url">
              </label>
              <div id="sg-debrief" hidden>
                <div id="sg-race-links">
                  <a href="../parking-design/#confirmations">Check all six orders against the SQLite experiment</a>
                  <a href="../../course/system-design/03-conditional-write">Try the database update in SQL</a>
                </div>
                <div id="sg-search-links">
                  <a href="../../measured/005-compose-accessibility/">See the Kotlin fix and the test results</a>
                  <a href="../../course/compose/chapter-trace-identity-effects-and-accessible-output#lesson-3">Practise reading Compose semantics</a>
                </div>
                <div id="sg-orders-links">
                  <a href="../../learning/ai-agent-mcp-queue#the-gap">See exactly which line skipped the lookup</a>
                  <a href="../../course/backend-ops/11-cache">Why is Ada’s new bookmark missing?</a>
                </div>
                <div id="sg-trip-links">
                  <a href="../../learning/one-tap-two-trips">Inspect the request traces and database rows</a>
                  <a href="../../course/sysdesign/10-retry-without-charging-twice">Practise safe retries</a>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div class="sg-tools"><span>Browser simulation · No account needed</span>${action('sg-restart','Restart case')}</div>
      </div>
      <div id="sg-history" hidden>
        ${render('disclosure','plain',{
          labelHtml:'Winning orders on this device',
          bodyHtml:`<ol id="sg-saved"></ol><p id="sg-storage"></p>${action('sg-clear','Clear saved orders')}`,
        })}
      </div>
      ${render('disclosure','plain',{
        labelHtml:'How these challenges work',
        bodyHtml:`<p>In Parking, you decide when each driver checks and tries to book. See how many different move orders expose a false confirmation. Winning orders stay in this browser when storage is available. You can clear them at any time.</p><p>In Search and Mileage, change one thing that breaks the app without failing either test. Each choice starts from the original example. In Orders, ask twice and compare the bot’s answers with the warehouse. Each pair of taps replays a recorded Python and SQLite experiment from <a href="../../learning/ai-agent-mcp-queue">the shop article</a>. In each case, pick a test that catches the bug and accepts both correct versions.</p>
        <p>After you break the app, copy a link for a teammate. They get the symptom and three tests to choose from. Your answer stays on this device.</p>
        <p>These are small simulations. The browser does not run Android, TalkBack or a real server. See the <a href="../../measured/005-compose-accessibility/">Compose experiment</a> and the <a href="../../learning/one-tap-two-trips">mileage investigation</a> for the original evidence.</p>
        <p><a href="../../course/testing/01-mutation-testing">Learn how mutation testing finds gaps in your tests</a></p>`,
      })}
    </article>`,
    footer: `      <p class="small">Made with AI assistance. GoatCounter counts visits, starts, solved rounds and link copies without cookies, answers or move sequences. <a href="../../visits/">Visit settings</a></p>
      <p class="small"><a href="../../course/#labs">Practice labs</a> · <a href="../../measured/">Measured</a> · <a href="../../#contact">Contact</a></p>`,
  }).replace('from _learning/. Edit the Markdown, not this file.', 'with scripts/build-still-green.js. Edit the generator.');
};
