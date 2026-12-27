'use strict';

const { page, SITE } = require('./build-learning');
const { render } = require('./design-system');

function action(id, text, variant = 'secondary') {
  return render('action', variant, { text }).replace('<button ', `<button id="${id}" `);
}

module.exports = function stillGreen() {
  const base = '../../';
  const url = SITE + '/labs/still-green/';
  const links = render('section-nav', 'links', {
    label: 'Choose a case',
    links: [{ href: '#search', text: '01  Search' }, { href: '#trip', text: '02  Mileage' }],
  });
  const fallback = render('disclosure', 'plain', {
    labelHtml: 'Read the two cases without JavaScript',
    bodyHtml: `<h2>Search</h2>
      <p>A button shows a magnifying glass and opens Search. Its icon supplies the name “Search”. Remove that name and both the screenshot and tap tests still pass. A test of the merged button name catches the change. It also accepts a button that provides the same name itself.</p>
      <h2>Mileage</h2>
      <p>You save a 7 km drive. The server stores it, but the reply gets lost. Your phone retries with a fresh request ID. If the server checks only request IDs, it saves the same trip again. Both attempts ran and the last reply says “saved”, yet the report shows 14 km. Compare the rows against the intended trips. Two different drives of 7 km should still count twice.</p>`,
  });
  return page({
    base, canonical: url, feed: false, analyticsImage: false,
    title: 'Still Green – Break the app, then catch the bug · Mateusz Pachulski',
    description: 'Can you break a search button or double a mileage claim while both tests pass? Switch roles and find the missing test, or challenge a teammate.',
    image: url + 'og.png', imageAlt: 'Still Green. Break the app. Keep the tests green. A search button passes both the screenshot and tap tests.',
    portalHeader: render('site-header', 'menu', { base, current: 'courses' }),
    styles: ['game.css?v=1'], script: 'game.js?v=1',
    body: `    <article class="wrap sg">
      <div class="sg-head">
        <h1>Still Green</h1>
        <div id="sg-nav" hidden><span id="search"></span><span id="trip"></span>${links}</div>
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
            <div id="sg-choices" role="group" aria-labelledby="sg-prompt">
              ${[1,2,3].map(() => render('action','secondary',{ text: '' })).join('\n              ')}
            </div>
            ${render('status','idle',{ id:'sg-message' })}
            <div id="sg-success" hidden>
              ${action('sg-next','Switch roles','primary')}
              ${action('sg-share','Copy a challenge link for a teammate')}
              ${render('status','idle',{ id:'sg-copied' })}
              <label id="sg-manual" hidden>Copy this review link
                <input readonly id="sg-link" type="url">
              </label>
              <div id="sg-debrief" hidden>
                <div id="sg-search-links">
                  <a href="../../measured/005-compose-accessibility/">See the Kotlin fix and the test results</a>
                  <a href="../../course/compose/chapter-trace-identity-effects-and-accessible-output#lesson-3">Practise reading Compose semantics</a>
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
      ${render('disclosure','plain',{
        labelHtml:'How these challenges work',
        bodyHtml:`<p>First, change one thing that breaks the app without failing either test. Then pick a test that catches the bug and still accepts two correct versions. Each choice starts from the original example.</p>
        <p>After you break the app, copy a link for a teammate. They get the symptom and three tests to choose from. Your answer stays on this device.</p>
        <p>These are small simulations. The browser does not run Android, TalkBack or a real server. See the <a href="../../measured/005-compose-accessibility/">Compose experiment</a> and the <a href="../../learning/one-tap-two-trips">mileage investigation</a> for the original evidence.</p>
        <p><a href="../../course/testing/01-mutation-testing">Learn how mutation testing finds gaps in your tests</a></p>`,
      })}
    </article>`,
    footer: `      <p class="small">Made with AI assistance. GoatCounter counts visits, starts, solved rounds and link copies without cookies or answers. <a href="../../visits/">Visit settings</a></p>
      <p class="small"><a href="../../course/#labs">Practice labs</a> · <a href="../../measured/">Measured</a> · <a href="../../#contact">Contact</a></p>`,
  }).replace('from _learning/. Edit the Markdown, not this file.', 'with scripts/build-still-green.js. Edit the generator.');
};
