'use strict';
const fs=require('node:fs');
const path=require('node:path');
const {render}=require('./design-system');
const {renderSnippet:snippet}=require('./code-snippet');
const dir=path.resolve(__dirname,'../measured/005-compose-accessibility');
const read=f=>fs.readFileSync(path.join(dir,'data',f),'utf8').trimEnd();
const esc=s=>s.replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;');
const detail=(labelHtml,bodyHtml)=>render('disclosure','plain',{labelHtml,bodyHtml});
const btn=(text,attribute)=>render('action','secondary',{text}).replace('<button ',`<button ${attribute} `);
const status=id=>render('status','idle',{id});
const picture=(id,title,phase='before')=>`<img width="264" height="264" src="data/${phase}/${id}.png" alt="${title} — white magnifying glass in a navy circle">`;
const group=(key,label,names)=>`<div class="switch" hidden data-switch="${key}" role="group" aria-label="${label}">${names.map((n,i)=>btn(n,`aria-pressed="${i===0}" aria-controls="${key}-${i}"`)).join('')}</div>${status(key+'-status')}`;
const panel=(key,i,html)=>`<div id="${key}-${i}" data-pane="${key}">${html}</div>`;
const phases=['before','after'];
const samples=['R7','K2','N4'];
const cases=['A','B','C'];
const fqn='dev.pachulski.lab.PanelKt.';
const cli='https://developer.android.com/tools/agents/android-cli';
const a11y='https://developer.android.com/develop/ui/compose/accessibility';
const renderCmd=`# In a fresh copy. The shipped app starts fixed.
cp evidence/before/Panel.kt \\
  app/src/main/java/dev/pachulski/lab/Panel.kt
android preview list :app
android preview render :app \\
  --fqn=${fqn}R7 \\
  --fqn=${fqn}K2 \\
  --fqn=${fqn}N4 \\
  --component-tree --format=json \\
  --output=out > report.json`;
const before=read('before/Panel.kt');
const test=read('PanelTest.kt');
function walk(node){return [node,...(node.children||[]).flatMap(walk)]}
function rowsFor(phase,id){
 return JSON.parse(read(`${phase}/${id}.json`)).components.flatMap(walk).filter(n=>n.semantics).map(({name,semantics})=>({name,semantics}));
}
function inspect(id,i,phase='before'){
 const rows=rowsFor(phase,id);
 const button=rows.find(n=>n.semantics.role==='Button');
 const image=rows.find(n=>n.semantics.role==='Image');
 const label=button.semantics.contentDescription||image?.semantics.contentDescription;
 const data=`data/${phase}/${id}`;
 const notes=['The child supplies the name. The parent owns the click.','The click survives. Neither the parent nor its children supply a name.','The button supplies its own name. The icon can stay decorative.'];
 return `<section class="sample"><div class="sample-title">${picture(id,cases[i],phase)}<div><p class="eyebrow">${cases[i]} · ${id}</p><h3>${label?(image?'Named icon':'Named parent'):'No name found'}</h3></div></div>
 <div class="branch"><div><b>Button</b> <span>${esc(button.semantics.actions)}</span></div>
 <div><b>Own name</b> ${button.semantics.contentDescription||'Absent'}</div>
 <div><b>Child name</b> ${image?.semantics.contentDescription||'Absent'}</div></div>
 <p>${phase==='after'?notes[0]:notes[i]}</p>
 ${detail(`Inspect ${cases[i]}’s JSON`,snippet(JSON.stringify(rows,null,2),'json')+`<p>Only nodes with a semantics map are shown. The full export includes the wrappers.</p><a href="${data}.json" download="${id}.json">Full JSON</a> · <a href="${data}.png" download="${id}.png">Original PNG</a>`)}
 </section>`;
}
const steps=[
 ['Request','What should pass?', '“Check that Search can be identified and activated.” A visible magnifying glass tells us what to test. The acceptance criterion comes from the intended action.'],
 ['Agent','Select the inputs','An agent can invoke a shell command. Here a script ran the CLI and supplied the files. Each fresh Codex reviewer had no shell or Kotlin source.'],
 ['Android CLI','Find each preview','The list command asks the build system to compile the target and scans the classpath for previews. We passed three fully qualified names to render.'],
 ['Gradle','Prepare the code','In this project Gradle processed resources, compiled Kotlin with the Compose compiler plugin and ran generateDebugComposePreviewRunfiles. Unchanged tasks could be reused.'],
 ['Layoutlib','Draw the UI on the host','The preview renderer loads the compiled code and resources. Layoutlib lets Compose draw without booting a phone. The preview has an empty onSearch callback.'],
 ['Files','Choose what to expose','The terminal can print paths or a report. A PNG contains pixels. The optional JSON sidecar describes components, source locations, bounds and available semantics.'],
 ['Review','Make a claim and test it','We attached the PNGs and optionally appended the trees. Codex proposed a finding. A separate Compose test checked the named action. Only a service running on Android could tell us what it announces.']
];

const models=[
  {name:'GPT-6.3 Astra',id:'gpt-6.3-astra',dir:'answers'},
  {name:'GPT-6.2 Sol',id:'gpt-6.2-sol',dir:'answers-sol'}
];
const formats=[['png','PNG only'],['both','PNG + tree']];
const reviewSets=phases.flatMap(phase=>[1,2,3].flatMap(round=>formats.map(([arm,label])=>{
  const id=`${phase}-${round}-${arm}`;
  const reviews=models.map(m=>JSON.parse(read(`${m.dir}/${id}.json`)));
  const order=samples.map((_,i)=>samples[(i+round-1)%3]);
  if(reviews.some(r=>r.id!==id || String(r.order)!==String(order)))throw Error(`Unexpected sample order in ${id}`);
  return {phase,round,arm,label,id,order,reviews};
})));
function selector(key,options){
  return `<div class="switch" role="group" aria-label="${key}" data-selector="${key}">${options.map(([value,text],i)=>btn(text,`value="${value}" aria-pressed="${!i}" aria-controls="review-pairs"`)).join('')}</div>`;
}
function answer(r,i){
  const copy=esc(r.answer).replace(/^\| Sample .*?\n\|[ :|-]+\|\n/m,'').replace(/^\| (.*?) \| (.*?) \|$/gm,'$1 · $2').replace(/^- /gm,'')
    .replace(/\*\*(.*?)\*\*/g,'<strong>$1</strong>').replace(/[\x60]([^\x60]+)[\x60]/g,'<code>$1</code>');
  return `<div class="answer"><h4>${models[i].name}</h4><div class="answer-body">${copy}</div><small>${r.seconds.toFixed(3)} s · ${r.usage.input_tokens.toLocaleString('en')} input tokens · ${r.usage.output_tokens} output tokens</small></div>`;
}
const comparison=`<div id="replica">
<h3>Read the two reviews</h3>
<p>Choose “PNG + tree” and find the missing name. Then change the round. The finding should move with K2.</p>
<div id="compare-controls" hidden>${selector('Evidence',formats)}${selector('State',[['before','Before fix'],['after','After fix']])}${selector('Order',[1,2,3].map(n=>[n,'Round '+n]))}</div>
${status('pair-status')}
<div id="review-pairs">${reviewSets.map(({phase,round,label,id,order,reviews})=>
  `<div data-pair="${id}"><p class="eyebrow">Round ${round} · ${phase==='before'?'Before fix':'After fix'} · ${label}<br>${order.map((key,i)=>`${cases[i]} = ${key}`).join(' · ')}</p>${reviews.map(answer).join('')}</div>`
).join('')}</div></div>`;
const usageTable=`<table><caption>Codex CLI 0.172.0-alpha.2 · tokens across six sessions per row</caption>
<thead><tr><th>Requested model</th><th>Input</th><th>Cached subset</th><th>Output</th></tr></thead><tbody>${models.map((m,i)=>formats.map(([arm,label])=>{
  const reports=reviewSets.filter(set=>set.arm===arm).map(set=>set.reviews[i]);
  const totals=['input_tokens','cached_input_tokens','output_tokens'].map(k=>reports.reduce((sum,r)=>sum+r.usage[k],0));
  return `<tr><th>${m.name}<br>${label}</th>${totals.map(n=>`<td>${n.toLocaleString('en')}</td>`).join('')}</tr>`;
}).join('')).join('')}</tbody></table>`;

const source='https://android.googlesource.com/platform/tools/base/+/0eab211961556a492344b8333001fdde31c67420/standalone-render/lib/src/com/android/tools/render/common/';
const title='Two identical buttons. One accessibility bug.';
const desc='Can an AI agent find it without an emulator? Compare real Android CLI renders, component trees and 24 blind Codex reviews. Then run the failing Compose test.';
const url='https://pachulski.dev/measured/005-compose-accessibility/';

const html=`<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${title} Android CLI and Compose · Mateusz Pachulski</title>
<meta name="description" content="${desc}">
<meta name="author" content="Mateusz Pachulski">
<meta property="og:title" content="${title}"><meta property="og:description" content="${desc}">
<meta property="og:type" content="article"><meta property="og:url" content="${url}">
<meta property="og:image" content="${url}og.png">
<meta property="og:image:alt" content="Two matching search icons. Which button lost its accessible name?">
<meta property="og:image:width" content="1200"><meta property="og:image:height" content="630">
<meta name="twitter:card" content="summary_large_image">
<meta name="referrer" content="strict-origin-when-cross-origin">
<meta http-equiv="Content-Security-Policy" content="default-src 'self'; style-src 'self'; script-src 'self'; font-src 'self'; img-src 'self' data: https://tronk12.goatcounter.com; connect-src 'none'; base-uri 'none'; object-src 'none'">
<link rel="canonical" href="${url}">
<link rel="stylesheet" href="../../style.css?v=nav-1">
<link rel="stylesheet" href="lab.css">
<script defer src="/menu.js"></script><script defer src="../../snippets.js"></script><script defer src="lab.js"></script>
</head>
<body class="portal-ui">
<a class="skip-link" href="#main">Skip to content</a>
${render('site-header','menu',{base:'../../',current:'articles'})}
<main id="main">
<article class="experiment">
<header class="wrap opening">
<div class="intro"><p class="eyebrow"><a href="../../learning/">Articles</a> / <a href="../">Measured</a> / 005 &nbsp;·&nbsp; Android CLI</p>
<h1>Two identical buttons.<br>One accessibility bug.</h1>
<p class="question">Can an AI agent find it without an emulator?</p>
<p>We removed one label from a search button. The magnifying glass stayed put. The click still worked.</p>
<p>We rendered the previews with Android CLI and gave two models the files in 24 fresh Codex sessions. Try the same review.</p>
<p class="byline">Mateusz Pachulski &nbsp;·&nbsp; 21 December 2026</p></div>
<div class="challenge">
<p class="eyebrow">01 &nbsp; / &nbsp; Blind review</p>
<h2>Which button has an accessibility issue?</h2>
<p class="quiz-hint">What can you tell from the images alone?</p>
<div class="twins">${['R7','K2'].map((id,i)=>`<figure>${picture(id,'Button '+cases[i])}<figcaption>${cases[i]}</figcaption></figure>`).join('')}</div>
<div id="quiz" hidden role="group" aria-label="Choose from the images alone">${['A','B','Can’t tell'].map((x,i)=>btn(x,`data-pick="${i}" aria-pressed="false"`)).join('')}</div>
${status('feedback')}
<noscript>Read on to compare the exports.</noscript>
</div></header>
<div class="reading">
${render('section-nav','links',{label:'Experiment',links:[['#evidence','Evidence'],['#inside','How it works'],['#blind','Codex'],['#fix','The fix'],['#run','Reproduce']].map(([href,text])=>({href,text}))})}
<section id="evidence">
<p class="eyebrow">02 &nbsp; / &nbsp; The files</p>
<h2>What did the screenshot miss?</h2>
<p>We decoded both PNGs as RGBA and compared every pixel at the same coordinate. <strong>0 of 69,696 pixels differed.</strong> Even the PNG files were byte-for-byte identical.</p>
<p>Now add C. The code calls these previews R7, K2 and N4. Here A is R7, B is K2 and C is N4. Only the blind reviews change that order. Open the component tree to see where each name comes from.</p>
${group('view','Evidence to inspect',['PNG','Component tree','Kotlin'])}
${panel('view',0,`<div class="three">${samples.map((id,i)=>`<figure>${picture(id,cases[i])}<figcaption>${cases[i]} · ${id}</figcaption></figure>`).join('')}</div><p class="note">Original Android CLI renders · 264 × 264 px each · English · 440 dpi</p>`)}
${panel('view',1,`<div class="samples">${samples.map((id,i)=>inspect(id,i)).join('')}</div>`)}
${panel('view',2,`<p>All previews call the same Kotlin code. A is R7, B is K2 and C is N4.</p>${snippet(before.slice(before.indexOf('    val label'),before.indexOf('    Box(')).trimEnd().replace(/^    /gm,''),'kotlin')}${snippet(before.slice(before.indexOf('        IconButton('),before.indexOf('\n    }\n}',before.indexOf('        IconButton('))).replace(/^        /gm,''),'kotlin')}${detail('Read the complete Panel.kt',snippet(before,'kotlin'))}`)}
<p><strong>B lost the name.</strong> A gets “Search” from its child. C puts “Search” directly on the clickable parent and leaves the child unnamed.</p>
<p>A check that rejects every unnamed icon fails C. A check that only looks for a name on the button itself fails A. Both rules would block a valid change.</p>
<p>The useful check is on the clickable button after Compose combines its semantics with its children. <a href="#fix">Jump to the regression test</a> or follow the files through the renderer.</p>
${detail('See the two false alarms side by side',`<table><caption>Which controls would each rule flag?</caption><thead><tr><th>Rule</th><th>A</th><th>B</th><th>C</th></tr></thead><tbody><tr><th>Icon has no label</th><td>Pass</td><td>Flag</td><td>False alarm</td></tr><tr><th>Button has no direct label</th><td>False alarm</td><td>Flag</td><td>Pass</td></tr><tr><th>Merged button must say Search</th><td>Pass</td><td>Fail</td><td>Pass</td></tr></tbody></table><p>These are checks for this one fixture. In a real screen a nested action can own a separate name. Blindly collecting all the text under a button can hide a defect.</p>`)}
</section>
<section id="inside">
<p class="eyebrow">03 &nbsp; / &nbsp; Under the hood</p>
<h2>Does the terminal see the button?</h2>
<p>By default it prints a path for each image. Run these commands in a fresh copy of the extracted <a href="SearchLab.zip" download>SearchLab project</a>. The first restores the bug. Use an empty output directory. The inspection commands below use <code>jq</code>.</p>
${snippet(renderCmd,'bash')}
<p><code>--format=json</code> makes the command’s report machine-readable. <code>--component-tree</code> writes the extra file we need for each preview. Omit that flag and a perfectly valid JSON report can still tell you nothing about a label.</p>
<div class="pathway" aria-label="Trace the preview pipeline" role="group">
<p class="eyebrow">Follow one request</p>
<div class="rail" hidden>${steps.map(([name],i)=>btn(name,`aria-controls="stage-${i}" aria-pressed="${!i}"`)).join('')}</div>
${steps.map(([name,h,copy],i)=>`<div id="stage-${i}" class="stage"><small>0${i+1} / 07 &nbsp;·&nbsp; ${name}</small><h3>${h}</h3><p>${copy}</p></div>`).join('')}
<div id="advance" hidden>${btn('Previous','id="prev"')}${btn('Next step','id="next"')}</div>
${status('step-note')}</div>
${detail('Trace the Gradle tasks behind one changed preview',`<p>The CLI printed a build log path on stderr. These are selected lines from the render after the fix.</p>${snippet(read('patch-build.log').split('\n').filter(l=>/processDebugResources|compileDebugKotlin|generateDebugComposePreviewRunfiles|BUILD SUCCESS/.test(l)).join('\n'),'text')}<p>The preview pack contained a renderer executable and Layoutlib. The <a href="https://android.googlesource.com/platform/tools/base/+/mirror-goog-studio-main/standalone-render/compose-cli/README.md">standalone renderer documentation</a> describes the inputs. The exact source revision of the installed binary was not established.</p>`)}
<h3>Three names, three different meanings</h3>
<p>We requested R7, K2, N4. The report returned K2, N4, R7. Joining by array position would blame the wrong preview.</p>
${snippet(`jq -r '.results[] | [.methodFqn, .componentTreePath] | @tsv' report.json`,'bash')}
<p>In this build the report spells the key <code>methodFqn</code>. Inside the file it becomes <code>methodFQN</code>. Match the preview ID too. The callable’s name and the JSON node’s <code>name</code> are both different from the accessible name.</p>
${snippet(`tree=$(jq -er '.results[] |
  select(.methodFqn == "${fqn}K2") |
  .componentTreePath' report.json)
jq '.. | objects | select(.semantics? != null) |
  {name, semantics}' "$tree"`,'bash')}
<p>Here’s the only node with semantics in B’s export before the fix.</p>
${snippet(JSON.stringify(rowsFor('before','K2')[0],null,2),'json')}
<p>The node is a <code>Box</code>. Its role is <code>Button</code>. The string <code>"true"</code> signals merging. None of those tells us what the action does. A missing description is a reason to run a test. Extraction itself can omit information. For example, this export shows only <code>OnClick</code>. The failure message from the Compose test lists both <code>OnClick</code> and <code>RequestFocus</code>.</p>
${detail('Check a second trap in those same files',`<p>The button’s bounds are 110 px wide, which is 40 dp at 440 dpi. The exported <code>touchBounds</code> are 132 px wide, or 48 dp. A size check based on the visible circle would misread the hit area. These are preview measurements. Real touch routing still needs a device.</p>${snippet(`jq '.. | objects | select(.semantics?.role == "Button") |
  {bounds, touchBounds}' "$tree"`,'bash')}`)}
</section>`

const rest=`<section id="blind">
<p class="eyebrow">04 &nbsp; / &nbsp; The blind test</p>
<h2>Could Codex tell which one?</h2>
<p>A script passed the files to Codex for review. We asked for an accessibility check without saying whether a defect existed. Before the fix, K2 appeared as B, then A, then C. We repeated those three orders after the fix.</p>
${detail('Read the exact prompt',`<blockquote>${esc(read('prompt.txt'))}</blockquote>`)}
<table><caption>Before the fix · three sessions per model and input</caption>
<thead><tr><th>Requested model</th><th>Found K2<br>PNG only</th><th>Found K2<br>PNG + tree</th></tr></thead>
<tbody>${models.map(m=>`<tr><th>${m.name}</th><td>0 / 3</td><td><strong>3 / 3</strong></td></tr>`).join('')}</tbody></table>
<p><strong>Both models found the unnamed button in every round with a tree.</strong> From the PNGs alone, both recognised a magnifying glass and left the accessible name unknown. That was a sound answer. A system like <a href="https://arxiv.org/abs/2409.18060">IconDesc</a> can suggest a label. We wanted to know whether the app already supplied one.</p>
<p>The repair and every rotation were invisible to the image reviewers. All six image-only sessions per model received the same prompt and byte-identical image attachments. With the trees, the single unnamed control stood out alongside two named ones. Would a model flag it on its own? We didn’t test that.</p>
<p>Neither model flagged either named control. These are three orderings of <strong>one bug</strong>, so the counts tell us little about a different screen.</p>
${comparison}
<p>Each session received three images via <code>codex exec -i</code>. For the tree reviews we also appended the matching JSON to standard input. The <a href="SearchLab.zip" download>archive</a> includes the 24 original replies. The reader above adjusts formatting only.</p>
${detail('How the inputs stayed blind',`<p>Each review ran in a new temporary directory with only A.png, B.png and C.png, using <code>--ephemeral</code>, read-only mode, no shell tools and no project instructions. The trees retained neutral IDs, line numbers and the name Panel.kt. The agent got no Kotlin, prior answers, grading key or test results.</p>
<p>One investigator scored the answers against the protocol. We counted a specific missing-name finding for K2 as detection, a named control accused of having no name as a false alarm and “unknown” as an abstention. Each review saw all three controls together. We did not test a tree-only condition.</p>
<p>We ran 12 sessions requesting <code>gpt-6.3-astra</code>, then 12 requesting <code>gpt-6.2-sol</code> on the saved files. Only the requested model ID changed in the script. The answer records preserve order, time, usage and text. They do not independently confirm the served model or effective settings.</p>
<p>Google distributes <a href="https://github.com/android/android-cli-plugin">Android CLI instructions for Claude Code and Codex</a>. Our script supplied the artifacts directly. Claude Code 2.1.353 was installed but its authentication check failed. It produced no review. This experiment cannot rank the two agents.</p>`)}
</section>
<section id="fix">
<p class="eyebrow">05 &nbsp; / &nbsp; A regression test</p>
<h2>Find the click before checking the name.</h2>
<p>Imagine the test starts by searching for “Search”. When that fails, did we lose the control or just its label? Find the only clickable button first.</p>
${snippet(`val clickableButton = hasClickAction() and
    SemanticsMatcher.expectValue(
        SemanticsProperties.Role, Role.Button
    )

compose.onNode(clickableButton)
    .assertIsEnabled()
    .assertContentDescriptionEquals("Search")`,'kotlin')}
<p>The test also invokes the semantic click action and checks that the callback runs once. That worked even on B. Only the name assertion failed.</p>
${detail('Open the complete Robolectric test',snippet(test,'kotlin'))}
<div class="repair">
<h3>Replay the one-line fix</h3>
<p>Switch between the saved builds. No Android code runs in this page.</p>
${group('repair','Replay the repair',['Before','Apply fix'])}
${phases.map((phase,i)=>panel('repair',i,`<p class="result ${i?'pass':'fail'}">${i?'3 of 3 tests passed':'1 of 3 tests failed'} · ${i?'Search found':'Expected [Search]'}</p>
${snippet(read(`${phase}/Panel.kt`).split('\n').find(l=>l.includes('Sample.K2 ->')).trim(),'kotlin')}
${inspect('K2',1,phase)}<p class="note">Changed pixels from the original B &nbsp; <b>0 / 69,696</b></p>`)).join('')}
</div>
<p>For Material 3 <code>Icon</code> 1.4.0, setting the description adds an image role and a description. The painter draws the same lens either way. The <code>IconButton</code> supplies its click action independently.</p>
<p>After the repair all 12 replies avoided false alarms. The screenshot-only reviews still couldn’t verify the label. The unchanged assertion passed on all three buttons.</p>
<h3>What would TalkBack say?</h3>
<p>We don’t know. A preview component tree, the merged semantics tree used by default in Compose tests and the nodes interpreted by an accessibility service answer different questions. Our tests also checked the unmerged buttons. C had its own label. A did not.</p>
<p>The preview has an empty callback. The activity is written to open a dialog and defaults to R7. To check the bug on an English test device, use a fresh copy of the project and run the following. We could not run these device steps here.</p>
${snippet(`cp evidence/before/Panel.kt app/src/main/java/dev/pachulski/lab/Panel.kt
./gradlew :app:installDebug
adb shell am start -S -n dev.pachulski.lab/.MainActivity --es case K2`,'bash')}
<p>With TalkBack on, focus the button, listen for a useful action name and count the focus stops. Activate it, close the dialog and check where focus returns. Repeat with <code>evidence/after/Panel.kt</code>. Record the service and Android versions alongside what you hear.</p>
</section>
<section id="run">
<p class="eyebrow">06 &nbsp; / &nbsp; Reproduce it</p>
<h2>Which check belongs in CI?</h2>
<p>Explore <a href="../../course/compose/chapter-trace-identity-effects-and-accessible-output#lesson-3">which actions the semantics tree exposes</a>, then <a href="../../learning/android-talkback-selection">check a delivery choice with TalkBack</a>.</p>
<p>For this known regression, keep the Compose assertion. Use screenshots to catch drawing changes. Give an agent the tree when you want it to investigate a control you haven’t written a test for yet.</p>
${render('action','primary',{text:'Download the project and evidence',href:'SearchLab.zip'}).replace('<a ','<a download ')}
<p class="note">Kotlin app · Gradle wrapper · tests · PNGs · trees · prompts · responses · timings</p>
<p>To inspect the captures without Android or a model, open the extracted SearchLab directory with Python 3.11+ and Pillow installed.</p>
${snippet('python3 evidence/check.py','bash')}
<p>For a fresh build, install the <a href="${cli}">Android CLI</a>, Android SDK 36, Build Tools 35 and JDK 21. Set <code>ANDROID_HOME</code> and <code>JAVA_HOME</code>. The script creates a disposable copy and expects one specific red test followed by a green suite. The pixel check compares the six new renders to the new R7 reference. A visual change common to all six would pass. Keep a separate baseline if you need to catch that.</p>
${snippet('chmod +x gradlew\nbash replay.sh','bash')}
<h3>How long did it take?</h3>
<table><caption>Wall time per batch of three previews</caption><thead><tr><th>Command</th><th>Runs</th><th>Seconds¹</th></tr></thead>
<tbody><tr><th>Initial list</th><td>1</td><td>88.571</td></tr>
<tr><th>First PNG render</th><td>1</td><td>89.861</td></tr>
<tr><th>PNG + tree, no renderer daemon</th><td>3</td><td>9.267</td></tr>
<tr><th>First daemon call</th><td>1</td><td>9.396</td></tr>
<tr><th>Warm daemon</th><td>3</td><td>2.363</td></tr>
<tr><th>After editing K2, no renderer daemon</th><td>1</td><td>16.572</td></tr></tbody></table>
<p class="note">¹ Median for repeated runs. Initial list and render overlapped other Gradle work and included pack downloads of 18 MB and 284 MB respectively. Those two figures are setup observations. They cannot isolate renderer startup.</p>
${detail('Inspect the timing method and token counts',`<p>Linux x86_64, Debian 13, nine CPUs visible, about 9.7 GiB RAM. Temurin 21.0.13.1, Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21, Compose BOM 2025.10.01, UI 1.9.4, Material 3 1.4.0, Robolectric 4.16.1 at API 34. CLI 1.1.17205650. No Android device was attached.</p>
<p>We timed full subprocesses with a monotonic clock. Unchanged renders ran consecutively in two blocks. With <code>--daemon</code> after its first call they took 2.978, 2.363 and 2.103 s. With a warm Gradle daemon and no renderer daemon they took 9.267, 9.532 and 8.856 s. One earlier setup render with both files took 9.013 s. <code>--component-tree --no-image --daemon</code> took 2.476 s once. We then used <code>android preview release</code>.</p>
<p>The single measured repeat of the failing suite took 9.151 s. The repaired suite took 7.241 s. A debug APK assembled in 27.906 s. We didn’t install it or time a device loop. These figures cannot establish a speedup over Android Studio.</p>
${usageTable}
<p>Totals include the CLI context. Cached tokens are a subset of input. No bill was available. For three pre-fix sessions per input, median wall time including startup and receipt of the full reply was 10.682 s for PNGs and 11.865 s with trees for Astra. For Sol it was 8.190 s and 8.835 s. The batches ran separately with different cache usage, so these numbers cannot establish which model is faster.</p>`)}
${detail('Troubleshoot a real project',`<p>Our first default project scaffold reported a missing android-37 platform and still printed a success message. We pinned this app to API 36 and verified the APK build separately. Run <code>android preview list :app</code> with the right module. For a flavored build use the actual variant, for example <code>:app@freeDebug</code>.</p>
<p><a href="https://zenn.dev/aldagram_tech/articles/11c8195adf403e">Aldagram’s developer report</a> shows why the variant mattered. Developers also filed reports about <a href="https://issuetracker.google.com/issues/598899226">root project selection</a> and <a href="https://issuetracker.google.com/issues/598940803">first-use downloads</a>. These reports describe specific environments.</p>
<p>Start with a new output directory. Check success, per-result issues, IDs and the existence of the files. A warning line from the JVM appeared on stdout in our first plain-text run. Parse the JSON report strictly and fail if it’s malformed. The sample collector checks both spellings of the method key.</p>`)}
${detail('Read the underlying sources',`<ul>
<li>Google’s <a href="https://developer.android.com/blog/posts/android-cli-skills-compose-previews-crashlytics-profiling">agent workflow announcement</a>, <a href="${cli}/release-notes">release notes</a>, <a href="${cli}/commands/preview_list">preview list</a> and <a href="${cli}/commands/preview_render">preview render</a>.</li>
<li>Android tools source for <a href="${source}ComponentTreeExtractor.kt">component extraction</a> and <a href="${source}ComposeSemanticsExtractor.kt">semantics extraction</a>. This source snapshot explains why a field can be absent. Our own files establish the actual schema observed here.</li>
<li>Material 3 <a href="https://dl.google.com/dl/android/maven2/androidx/compose/material3/material3-android/1.4.0/material3-android-1.4.0-sources.jar">1.4.0 source archive</a>. See Icon.kt lines 146–160 and IconButton.kt lines 175–185.</li>
<li>Google’s <a href="${a11y}/semantics">merged and unmerged trees</a> and <a href="${a11y}/testing">manual accessibility testing</a>.</li>
<li><a href="https://developers.openai.com/codex/cli/reference/">Codex CLI image inputs</a> and the <a href="https://code.claude.com/docs/en/cli-reference">Claude Code reference</a>.</li>
</ul>`)}
<h3>Follow the evidence</h3>
<p>What if the agent has to request the tree through a tool? <a href="../006-mcp-preview/">See how an MCP reply hid this fix</a>. Then <a href="../007-rollback/">test an agent’s database migration under a restricted Java runtime</a>.</p>
</section>
</div></article></main>
<footer class="site-footer"><div class="wrap footer-inner"><a href="../">All experiments</a><a href="../../#android-accessibility">Android accessibility work</a></div></footer>
<script src="/count-views.js" defer></script><noscript><img class="gc" src="https://tronk12.goatcounter.com/count?p=%2Fmeasured%2F005-compose-accessibility%2F" alt="" width="1" height="1"></noscript>
</body></html>`;
fs.writeFileSync(path.join(dir,'index.html'),html+rest+'\n');
