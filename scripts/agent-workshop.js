'use strict';
const {render} = require('./design-system');
const button = (text,variant='secondary') => render('action',variant,{text});
const fold = (labelHtml,bodyHtml) => render('disclosure','plain',{labelHtml,bodyHtml});

// Each option has its own consequence. A wrong choice can be reconsidered.
const rounds = [
  {
    id:'from-request-to-release', skill:'Define success', title:'Is the upload broken?',
    scene:'You pick photo B. The other phone still shows A. The agent says, “I’ll clear the cache.” What would you ask first?',
    evidence:[['This phone','Photo B'],['Other phone','Photo A']],
    options:[
      ['Which cache holds the old photo?','You have a suspect before you have a requirement. A local preview would produce these exact screens with a perfectly healthy cache.'],
      ['Should both phones show the change?','The owner wants B on a fresh client within 30 seconds. A rejected photo must leave B intact. Now you can write a test that could fail.'],
      ['Did the upload return success?','A success response would tell you about the request. You still need to decide whether picking a photo should send one at all.']
    ], ok:1, lesson:0,
    coaching:'Anchoring bias. A cache is where a client keeps an earlier copy. The agent’s first guess narrowed the search before you even knew the rule.',
    rehearse:'Ask for the missing requirement without suggesting a cause.',
    ask:'The picker shows B here and A on another phone. List the product decisions that would change our tests. Hold off on edits.'
  },
  {
    id:'scope-the-agent', skill:'Set boundaries', title:'What can the agent do alone?',
    scene:'The owner wants B on a second phone within 30 seconds. The app already saves profile names. You have test accounts and synthetic photos.',
    evidence:[['Known','Name saves'],['Unknown','Photo path']],
    options:[
      ['Trace the existing save and read paths first.','If the existing path supports photos, the change may fit in the client. A schema change or another service needs a separate decision.'],
      ['Build a dedicated upload service in a branch.','A branch protects the main code from an edit. It cannot tell you whether another service is necessary.'],
      ['Ask the owner which files to edit.','The owner set the deadline. The agent can locate the current callers and propose the smallest change.']
    ], ok:0, lesson:1,
    coaching:'Separate a decision that needs authority from a fact the agent can look up. Set tool permissions to read-only while it investigates.',
    rehearse:'Give the agent one thing to inspect and one change to avoid.',
    ask:'Trace picker → save → profile read. Cite files and callers. Show what can be reused and what is missing. No writes or external calls.'
  },
  {
    id:'expected-failure', skill:'Reproduce the gap', title:'Which red test counts?',
    scene:'Start from A. Accept B. A new client must see B within 30 seconds. You want a regression test that fails for the expected reason on version P0.',
    evidence:[['This phone','B at 0 s'],['Fresh client','Read at 30 s']],
    options:[
      ['The test client failed to sign in.','The test never reached the profile read. Fix the fixture first. A failed setup tells you nothing about the saved photo.'],
      ['The test expected two calls to save but got one.','The requirement says what the second phone must see. A single write could meet it. Counting calls would lock in a design choice.'],
      ['The fresh client expected B and read A.','The test reached the right read with the right client, at the agreed deadline. You reproduced the symptom. A missing write and a late write still fit.']
    ], ok:2, lesson:2,
    coaching:'The owner supplies the expected result. The terminal tells you what happened. Check the assertion, the test name and the path it actually ran.',
    rehearse:'Ask for a red test. Say which actual and expected values you need to see.',
    ask:'Run python3 run.py P0. Show the failing assertion for the clean client at 30 s. Keep the expectation fixed. Which causes are still possible?'
  },
  {
    id:'separate-causes', skill:'Test a hypothesis', title:'Where did B disappear?',
    scene:'The second phone read A at 30 seconds. One explanation is that B never entered the store. Another is that B is waiting to become visible.',
    evidence:[['No write','No B entry'],['Late write','B pending']],
    options:[
      ['Refresh the second phone again at 30 s.','Both explanations still predict A. You would add another observation with the same ambiguity.'],
      ['Check the store’s writes for that attempt.','In the P0 simulation the only entry is A. Choosing B changes the preview, but never calls save. A late write would leave a pending B entry.'],
      ['Ask a second agent if it agrees.','Two reviewers can both read the same incomplete trace. Which observation would make their predictions differ?']
    ], ok:1,
    coaching:'A diagnostic check distinguishes explanations. A regression test preserves the behaviour you care about. They can look at different parts of the system.',
    rehearse:'Give both predictions before you ask for a trace.',
    ask:'On a fresh P0 store, choose B. Inspect the write list and the second read. If B was queued, show its due time. If absent, find the branch that skipped save.'
  },
  {
    id:'transfer-work', skill:'Hand off the work', title:'What should the next agent inherit?',
    scene:'P1 now saves B. You are switching sessions. A rejected C must leave B in place. The writer sends only the first two passing lines.',
    evidence:[['Preview','B · pass'],['Fresh client','B · pass']],
    options:[
      ['Send P1, the exact check and the untested rejection.','The receiver can check out P1, replay the successful save and test what survives rejection. A handoff can include unfinished work.'],
      ['Send “upload fixed” and ask for cleanup.','That converts two observations into a much stronger claim. The receiver may skip the one path that still loses data.'],
      ['Send the entire conversation as the test plan.','The transcript includes old ideas and no guarantee of which untracked files came across. What is the smallest repeatable check?']
    ], ok:0, lesson:3,
    coaching:'The receiving agent should verify the checkout and run the test. A convincing summary can be stale by the next commit.',
    rehearse:'Hand off P1 in two sentences. Include the missing check.',
    ask:'P1, photo.py. Verify the checkout and local files. Run python3 run.py P1. Show all four checks, including the saved value after C. Do not edit the test or publish.'
  },
  {
    id:'exit-code', skill:'Read the evidence', title:'Which command passed?',
    scene:'An agent says P1 is ready. The demonstration returned exit code 0, the usual sign of success. Its output includes an intentional failure. What do you ask for?',
    evidence:[['run.py','Exit 0'],['P1 after C','C, expected B']],
    options:[
      ['Approve because the command succeeded.','The demonstration succeeds when it reproduces the teaching examples, including broken ones. Look at the actual claim made by the command.'],
      ['Run the same demonstration twice.','Repetition can tell you whether the result is stable. It cannot change the question answered by the command.'],
      ['Run the P1 check against the requirement.','python3 run.py P1 exits 1. P1 queues C before validating it. P2 validates first. With zero delay, the same check now reads B after rejection and exits 0.']
    ], ok:2, lesson:4,
    coaching:'Automation bias. A green indicator can distract you from which condition it certifies. Read the assertion and the command together.',
    rehearse:'Ask for the command that evaluates the candidate and the part of the diff that matters.',
    ask:'Run python3 run.py P1 and python3 run.py P2 separately. Report both exit codes, each failed expectation and the order of validation and saving in the diff.'
  },
  {
    id:'delayed-write', skill:'Challenge a green test', title:'Did the test pass too early?',
    scene:'Compare patches P1 and P2. Writes take 30 seconds to appear. Save B at 0 s. Both reject C at 30 s. C must never replace B. Would you approve?',
    evidence:[['P1 at 30 s','B · pass'],['P2 at 30 s','B · pass']],
    options:[
      ['Approve. Both phones still see B.','A write made at 30 s would become visible at 60 s. Even a broken implementation can return B immediately after the rejection.'],
      ['Read again at 60 s on both versions.','P1 saves C before checking it. That write is due at 30 + 30 = 60 s. P2 validates first, so C never enters the queue. Both versions show B at 59 s. Only P1 changes at 60 s.'],
      ['Read just before 60 s to avoid a race.','At 59 s a queued C is still invisible. The simulation makes a write visible at its due time, including the exact second.']
    ], ok:1,
    coaching:'Confirmation bias. You can keep sampling the interval in which the change looks good. Pick the first instant when a broken version could betray itself.',
    rehearse:'Name the two reads that expose the hidden write. What would you check in the queue?',
    ask:'Use the simulated clock. With a 30 s delay, choose B at 0 s and reject C at 30 s. Compare clean reads at 30, 59 and 60 s. Also check that C was never queued.'
  },
  {
    id:'blind-review', skill:'Review the tests', title:'Could a fake fix pass?',
    scene:'Both starter checks pass. You review the entire patch and see that every valid choice saves B. Today the profile starts on A.',
    evidence:[['Choose B','Saved B'],['Reject C','Still B']],
    options:[
      ['Choose A after B and read it on a fresh client.','The fake saves B again. A real implementation saves A. Both implementations passed the original cases because the only valid choice in them was B.'],
      ['Repeat the B upload with a different timeout.','Time can expose a late write. A hard-coded B will still look right when B is the only expected result.'],
      ['Add another rejection with an invalid file.','This can test validation, but valid choices still have only one expected saved value.']
    ], ok:0, lesson:5,
    coaching:'Derive a case independently from the contract. Then try a plausible broken implementation against it in a disposable copy.',
    rehearse:'Describe a test that would catch a writer that always saves B.',
    ask:'Keep the original checks. In a separate test, start with B, accept A and read A on another client at 30 s. Show that this catches a writer that always saves B.'
  },
  {
    id:'release-decision', skill:'Make the release decision', title:'When do you stop the rollout?',
    scene:'The pilot’s agreed stop rule is one confirmed overwrite after rejection. A test account now shows C after C was rejected. Five other reads have no result.',
    evidence:[['Overwrite','1 confirmed'],['Missing','5 reads']],
    options:[
      ['Wait until all five missing reads arrive.','The stop rule has already been met. Missing observations could change your estimate of the rate, but they cannot undo the confirmed overwrite.'],
      ['Disable writes and report the photo as restored.','Disabling writes can prevent more overwrites. It does not retrieve the previous photo. Verify recovery separately.'],
      ['Pause writes, verify reads and check recovery.','Follow the stop rule. The release owner pauses writes. Verify reads and recovery separately. Count unknowns as unknowns. Keep real photos out of the evidence.']
    ], ok:2, lesson:6,
    coaching:'A local exercise can demonstrate a mechanism. A release decision also needs the actual build, controlled test accounts, a service response and an owner.',
    rehearse:'Tell the release owner what to pause and what still needs recovery.',
    ask:'Report confirmed overwrites separately from missing observations. Preserve the failing case. Identify who can pause writes, how to verify reads and how to check restoration.'
  },
  {
    id:'changed-contract', skill:'Transfer the skill', title:'What if it’s only a preview?',
    scene:'A different team wants users to try a photo locally. Cancel must restore A. The device must send nothing until the user taps Save. What should the agent test before Save?',
    evidence:[['Choose B','Preview B'],['Cancel','Restore A']],
    options:[
      ['Keep the 30-second check on a second phone.','This would demand a network write before Save. The old acceptance test would reject the very privacy behaviour this feature needs.'],
      ['Check B, cancel to A and verify zero upload attempts.','A successful upload would now be a bug. Exercise the visible preview and observe the upload boundary throughout the interaction.'],
      ['Check only that the server still shows A.','The app could attempt to send a photo and fail. You need to observe attempts, including failed ones.']
    ], ok:1, lesson:7,
    coaching:'A regression suite protects a contract. When the contract changes, decide which old assertions to retire and what new harm to catch.',
    rehearse:'Dictate a replacement test. Include something that must never happen.',
    ask:'Use a recording fake at the upload boundary. Choose B, verify the local preview, then cancel. Assert A is restored and no upload was attempted, even if a request would have failed.'
  }
];

function lab() {
  return `<div data-delay-lab>
    <p><strong>Move the simulated clock.</strong> Both versions start with A and run on separate test accounts. A queued write becomes visible exactly 30 seconds later.</p>
    <div role="group" aria-label="Read the saved photo at" class="clock-buttons">${[30,59,60].map(t=>button(t+' s')).join('')}</div>
    <p class="lab-output" role="status" aria-atomic="true"></p>
    ${fold('Check the code and run it yourself',`<p>In <code>Client.choose</code>, P1 calls <code>store.save(photo)</code> before the rejection check. P2 calls it after validation. <code>Store.read</code> returns the newest entry whose due time has arrived.</p>
      <p>Unpack the <a href="../labs/agent-review/photo-feature.zip">two-client Python lab</a>. Run these separately from the outer photo-feature directory.</p>
      ${require('./code-snippet').renderSnippet('python3 delayed.py P1\npython3 delayed.py P2','sh')}
      <p>P1 should exit 1. P2 should exit 0. A controlled clock demonstrates this ordering. In a live service, a single later read cannot exclude a write still waiting in a queue. Check the write record too.</p>`)}
    </div>`;
}

function workshop() {
  return `<div data-workshop hidden>
    ${rounds.map(({id,skill,title,scene,evidence,options,ok,lesson,coaching,rehearse,ask},i)=>`<div data-challenge="${id}"${i ? ' id="'+id+'"' : ''} data-answer-index="${ok}"${lesson===undefined?'':' data-note="'+lesson+'"'} hidden>
      <div class="turn"><span>${skill}</span><span>${i+1} / ${rounds.length}</span></div>
      <progress max="${rounds.length}" value="${i+1}" aria-label="Decision ${i+1} of ${rounds.length}"></progress>
      <h2 tabindex="-1">${title}</h2>
      <p>${scene}</p>
      <div class="case-evidence">${evidence.map(([label,value])=>`<div><span>${label}</span><strong>${value}</strong></div>`).join('')}</div>
      <div class="choices" role="group" aria-label="Choose your next step">${options.map(([label])=>button(label)).join('')}</div>
      <div class="reaction" tabindex="-1" role="group" aria-label="Feedback" hidden>
        <p data-result></p>
        <p data-explain role="status" aria-atomic="true"></p>
        ${options.map(([,reason])=>`<span hidden data-reason>${reason}</span>`).join('')}
        <div data-solution hidden>
          <p>${coaching}</p>
${id==='delayed-write' ? lab() : ''}
          <div class="continue">${i ? render('action','text',{text:'Back',href:'#'+rounds[i-1].id}) : ''}${i+1<rounds.length ? render('action','primary',{text:'Next decision →',href:'#'+rounds[i+1].id}) : render('action','primary',{text:'Review my run',href:'#my-run'})}</div>
          <div class="speak-first"><p><strong>Say it aloud.</strong> ${rehearse}</p>
          ${fold('Compare your prompt',require('./code-snippet').renderSnippet(ask,'text').replace('Copy code','Copy prompt'))}</div>
          <div class="retry">${button('Try this decision again')}</div>
        </div>
      </div>
    </div>`).join('')}
    <div id="my-run" data-summary hidden><h2 tabindex="-1">Your review</h2><p></p><ol></ol>
      <p>Now try a new case aloud. A message shows “sent” while offline. After reconnecting it appears twice. Which two observations would distinguish a duplicate send from a duplicate row on screen?</p>
      ${fold('Check your explanation','<p>Trace one synthetic message ID through the queue, server records and UI. Two requests can still produce one saved message. If the server has one record and the UI has two rows for its ID, investigate rendering or the local merge. With two records, inspect retry and deduplication. No access to server logs? State that limit.</p>')}
      <p>Two agents passed the same test. Could one have saved the answer for the other? <a href="#two-agents-one-account">Try the shared account experiment</a>.</p>
      ${render('action','primary',{text:'15-minute interview →',href:'#a-15-minute-practice-interview'})}</div>
    ${fold('All 10 decisions',`<ol data-round-list>${rounds.map(({id,skill})=>`<li><a href="#${id}">${skill}</a><span></span></li>`).join('')}</ol><p class="small" data-saving>Progress stays in this browser.</p>${button('Reset this exercise')}`)}
  </div>`;
}

module.exports={workshop};
