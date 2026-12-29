'use strict';

// Android 19 uses the same actions, disclosures and feedback as the course.
// The exercise and its worked answer also live in the source note for offline readers.
const {render} = require('./design-system');
const action = text => render('action', 'secondary', {text});
const status = () => render('status', 'idle', {});

exports.experiment = () => `
        <div class="binder-trial" data-binder-trial hidden>
          <div class="binder-stats"><strong>Incoming · 400 kB</strong><span>Capacity · 1,000 kB</span></div>
          <label for="binder-used">Other calls occupy <strong data-used aria-hidden="true"></strong></label>
          <input type="range" min="0" max="1000" step="50" value="500" id="binder-used">
          <div class="binder-track" aria-hidden="true"><span></span></div>
          <div class="binder-stats small"><span>Occupied</span><span>Free</span></div>
          <fieldset>
            <legend>Will the 400 kB Parcel fit?</legend>
            <div class="actions">
              <span data-fit="yes">${action('Fits')}</span>
              <span data-fit="no">${action('Does not fit')}</span>
            </div>
          </fieldset>
          ${status()}
          <div data-change>${action('Set other calls to 750 kB')}</div>
        </div>`;

exports.invite = () => `
      <div data-binder-review="invite" hidden>
        <p>Want to try a new case from memory? It will appear in <a href="../me">My progress</a> in two days on this browser. No notifications.</p>
        <div data-review-toggle>${action('Review in 2 days')}</div>
        ${status()}
      </div>`;

exports.review = () => `
      <section data-binder-review="recall" aria-labelledby="binder-review-title" hidden>
        <h2 id="binder-review-title">From memory · Android</h2>
        <p>A music app sends a 250 kB list of tracks to another process. Its simplified 1,000 kB buffer already holds 850 kB. How much more space must be released for this request to fit? What could the app send instead if both sides can read the same playlist?</p>
        ${render('disclosure','plain',{
          labelHtml:'Compare your reasoning',
          bodyHtml:'<p>There are 150 kB free. Releasing another 100 kB gives exactly 250 kB in this model. Send just the playlist ID so the other side can load the tracks. On a phone, leave room for overhead and other transactions.</p><div data-reviewed>'+action('Finish review')+'</div>'
        })}
        <div data-repeat>${action('Try again in 2 days')}</div>
        <a class="text-action" href="android/19-how-big-can-a-binder-call-be#try-it">Revisit the buffer experiment</a>
        ${status()}
      </section>`;
