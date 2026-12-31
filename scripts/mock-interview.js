'use strict';

const { render } = require('./design-system');

// Keep the entire untimed script in the article. Its worked answer is also available
// during the rehearsal, so readers can compare their own phrasing at any time.
const rounds = [
  {
    minutes: 4, title: 'What would you say to the agent?',
    scene: 'You replace photo A with B. You see B, restart the app and see A again.',
    agent: '“It’s the cache. I’ll clear it after upload.”',
    task: 'Say your first instruction aloud. What can the agent find, and what do you need to confirm?',
    cue: 'Did you leave the cause open?',
    key: '“Trace one test upload from the picker to the first read after restart. Show which version each step sees. Leave the code unchanged. I’ll confirm when the new photo must be visible.”',
    why: 'The picker can show B straight from the phone. That preview tells you nothing about what survived the restart. The product owner sets the deadline.',
    skill: 'Set the requirement before suggesting a fix',
    retry: 'Now the owner wants a preview until the user taps Save. What should happen if they close the app first?',
    answer: 'A should return. Ask the agent to check that picking B alone sent no upload. The original symptom now fits the requirement.'
  },
  {
    minutes: 5, title: 'Which observation would change your mind?',
    scene: 'The owner sets a deadline. Save B, restart the app and check the screen 30 seconds after the save. You should see B.',
    agent: '“I found a disk cache and an upload call. I haven’t seen the failing run.”',
    task: 'Give two explanations. Ask for one check and predict a different result for each explanation.',
    cue: 'Did you predict both outcomes?',
    key: '“At 30 seconds, read the saved photo version for that same account directly from storage. If it’s A, check the write. If it’s B, trace the restarted app’s read.”',
    why: 'A failed write and a stale read both show A on the phone. Another screenshot fits either story. If the agent cannot inspect storage, ask it to say what remains unknown.',
    skill: 'Predict both results of a diagnostic check',
    retry: 'The agent finds B in storage but checks a different account. What did that rule out?',
    answer: 'Neither cause. Match the account and upload to the affected run. A result from another account cannot tell you where this photo went.'
  },
  {
    minutes: 4, title: 'Would you merge this patch?',
    scene: 'In a test run, storage has B at 30 seconds. After restart the screen still shows A.',
    agent: '“I cleared the cache. The test passes. It checks that the cache is empty.”',
    task: 'Tell the reviewer exactly how this test could pass while the bug survives. What should fail before the fix?',
    cue: 'Did you test the user’s result?',
    key: 'A startup read could still request A and put it back in the empty cache. Start on A, save B, restart and inspect the displayed photo at 30 seconds. Expect B. The old build should show A.',
    why: 'Check the reported failure first. A crash before the screen loads exercises a different problem. Run the same assertion on the patch and verify the test actually ran.',
    skill: 'Require a failing check through the real caller',
    retry: 'The test now asserts B, but it reads the picker before restarting. Does it catch the original failure?',
    answer: 'No. The preview already showed B before the patch. Keep the restart in the test and read the rendered photo after the app reopens.'
  },
  {
    minutes: 2, title: 'Can you defend your decision?',
    scene: 'A new test now saves B, restarts and sees B. The test server always returns B, even when it receives no upload.',
    agent: '“It’s green. Can we release?”',
    task: 'Give a 45-second answer. Tell the next engineer what to keep, what you doubt and which result would change your decision.',
    cue: 'Did you name a way to prove yourself wrong?',
    key: '“Hold the release. The test covers a read of B. Remove the upload and it may still pass. Start the server on A and let only a successful write change it to B. The missing write must turn the test red.”',
    why: 'If the same test passes with the write restored, you know it can catch the missing upload. Connecting to a real test service is a separate check.',
    skill: 'Separate local evidence from release evidence',
    retry: 'The test server rejects B. The app shows an error. Is that enough to approve the rejection path?',
    answer: 'Read again from a clean client. Rejection must preserve A. A visible error alone cannot establish that the write was harmless.'
  },
];

module.exports = function mockInterview() {
  const button = (text, variant = 'secondary') => render('action', variant, { text });
  return `<div data-mock-interview hidden>
    <div class="mock-top">
      <span data-position></span>
      <span data-countdown><span role="timer" aria-label="Interview time left">15:00</span>${button('Start timer')}</span>
    </div>
    ${render('status', 'idle', {})}
    ${rounds.map(r => `<div data-question hidden data-minutes="${r.minutes}">
      <h3 tabindex="-1">${r.title}</h3>
      <p>${r.scene}</p>
      <p class="mock-quote"><strong>Agent</strong> ${r.agent}</p>
      <p>${r.task}</p>
    </div>`).join('')}
    <div data-speak>
      ${button('Compare my answer', 'primary')}
      <p class="small">Timer optional · No recording</p>
    </div>
    ${rounds.map(r => `<div data-answer-key hidden>
      <h3 tabindex="-1">${r.cue}</h3>
      <p>${r.key}</p>
      <p class="mock-why">${r.why}</p>
    </div>`).join('')}
    <div data-rate hidden>
      <p class="small">How did you do? Choose to continue.</p>
      ${button('I covered this', 'primary')} ${button('Review later')}
    </div>
    <div data-debrief hidden>
      <h3 tabindex="-1"></h3>
      <ul>${rounds.map(r => `<li>${r.skill}</li>`).join('')}</ul>
      <p><strong>Try one change.</strong> Say what you’d do before checking the answer.</p>
      ${rounds.map(r => `<p data-retry>${r.retry}</p>`).join('')}
      <div data-reconsider>${button('Check the changed case')}</div>
      ${rounds.map(r => `<p data-counterexample tabindex="-1">${r.answer}</p>`).join('')}
      <div class="mock-again">${button('Start over', 'primary')} ${render('action', 'text', { href: '#interview', text: '7 more interview questions' })}</div>
    </div>
  </div>`;
};
