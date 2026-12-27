'use strict';
const fs = require('node:fs');
const path = require('node:path');
const {render}=require('./design-system');
const {parseBody,renderBlocks,esc}=require('./build-learning');
const base=path.join(__dirname,'..','measured');
const config=[
 ['006-mcp-preview','MCP-Preview-Lab.zip','MCP · Python SDK 2.4.0','A smaller response hid a Compose accessibility fix. Adding 516 bytes across six MCP replies eliminated three false alarms.'],
 ['007-rollback','RollbackLab.zip','Coding agents · Java 21','A Codex migration passed three transition tests on a full JDK. See why H2 needed a compiler at startup and how a SQL synonym fixed it.']
];
function choice(labels,panels,legend,context){
 return `<div class="repair"><h3>${legend}</h3><p class="note">${context}</p>
 <div role="group" aria-label="${legend}" hidden data-switch="replay" class="switch">${labels.map((text,i)=>render('action','secondary',{text}).replace('<button ',`<button aria-controls="replay-${i}" aria-pressed="${!i}" `)).join('')}</div>
 ${render('status','idle',{id:'replay-status'})}
 ${panels.map((text,i)=>`<div id="replay-${i}" data-pane="replay"><p class="eyebrow">${labels[i]}</p>${text}</div>`).join('')}
 <p class="note">Replay of recorded results. The browser does not run the test.</p></div>`;
}
function compare(dir,mcp){
 const load=name=>JSON.parse(fs.readFileSync(path.join(dir,'data',name+'.json'),'utf8'));
 if(mcp){
  const formats=load('results').formats;
  return choice(['Button only','With children','Full tree'],['direct','both','full'].map(mode=>{
    const a=formats[mode],k=a.filter(x=>x.case==='K2');
    const total=a.reduce((n,r)=>n+r.bytes,0);
    const wrong=a.filter(x=>x.structured_view!==x.test_passed).length;
    return `<div class="branch"><div><b>Before fix</b>${k[0].structured_view?'Search':'Absent'}</div><div><b>After fix</b>${k[1].structured_view?'Search':'Absent'}</div><div><b>Total bytes</b>${total.toLocaleString('en')} B</div></div>
    <p class="result ${wrong?'fail':'pass'}">${wrong?`${wrong} false alarms. The fix is invisible.`:'All six outcomes agree with the Compose tests.'}</p>`;
  }),'Does the client see the fix?', 'The first two columns show the name visible in the reply for K2. The total counts JSON-RPC response bytes for three previews, each rendered twice.');
 }
 return choice(['Rename','Agent patch','SQL repair'],['rename','first','repair'].map(kind=>{
  const rows=['full','limited','compiler'].map((profile,i)=>{
   const data=load(kind+'-'+profile);
   const last=data.trace.at(-1);
   const verdict=data.passed?'Passed':last.error?'Startup failed':`HTTP ${last.actual[0]}`;
   return `<tr><th scope="row">${['Full JDK','Restricted runtime','Restore jdk.compiler'][i]}</th><td>${verdict}</td></tr>`;
  });
  return `<table><caption>One database through four process starts, stopping at the first failure</caption><thead><tr><th>Launch profile</th><th>Outcome</th></tr></thead><tbody>${rows.join('')}</tbody></table>`;
 }),'Which change survives rollback?', 'Each profile starts with a fresh database. The legacy service tries to read both reservations and replay Ben’s request.');
}
for (const [slug,zip,tag,description] of config){
 const dir=path.join(base,slug);
 const md=fs.readFileSync(path.join(dir,'data/article.md'),'utf8');
 const [head,...lines]=md.trim().split('\n');
 const title=esc(head.replace(/^# /,''));
 const ctx={file:slug,cards:new Map(),links:new Set()};
 const [lead,...sections]=parseBody('## Introduction\n'+lines.join('\n'),ctx);
 const show=blocks=>renderBlocks(blocks,ctx).replaceAll('<div class="table-wrap">','<div class="table-wrap" role="region" aria-label="Comparison table" tabindex="0">');
 const number=slug.slice(0,3);
 const study=require('./content-map').experiments.find(item=>item.href===`measured/${slug}/`);
 const related=study.lessons.map(route=>`<a href="../../${route}">${esc(require('./content-map').lessonDetails(route).title)}</a>`).join(' · ');
 const nav=render('site-header','menu',{base:'../../',current:'articles'});
 const download=render('action','primary',{text:'Download the lab',href:zip}).replace('<a ','<a download ');
 const content=sections.map((s,i)=>`<section><h2>${esc(s.title)}</h2>${show(s.blocks)}${i===(number==='006'?0:2)?compare(dir,number==='006'):''}</section>`).join('\n');
 const html=`<!doctype html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${title} · Measured #${number} · Mateusz Pachulski</title>
<meta name="description" content="${description}">
<meta name="author" content="Mateusz Pachulski">
<meta property="og:title" content="${title}"><meta property="og:description" content="${description}">
<meta property="og:type" content="article"><meta property="og:url" content="https://pachulski.dev/measured/${slug}/">
<meta property="og:image" content="https://pachulski.dev/measured/${slug}/og.png">
<meta property="og:image:alt" content="${title}">
<meta property="og:image:width" content="1200"><meta property="og:image:height" content="630">
<meta name="twitter:card" content="summary_large_image">
<meta name="referrer" content="strict-origin-when-cross-origin">
<meta http-equiv="Content-Security-Policy" content="default-src 'self'; style-src 'self'; script-src 'self'; font-src 'self'; img-src 'self' data: https://tronk12.goatcounter.com; connect-src 'none'; base-uri 'none'; object-src 'none'">
<link rel="canonical" href="https://pachulski.dev/measured/${slug}/">
<link rel="stylesheet" href="../../style.css?v=nav-1">
<link rel="stylesheet" href="../005-compose-accessibility/lab.css">
<script defer src="/menu.js"></script><script defer src="../../snippets.js"></script><script defer src="../005-compose-accessibility/lab.js"></script>
</head><body class="portal-ui"><a class="skip-link" href="#main">Skip to content</a>
${nav}
<main id="main"><article class="experiment"><div class="reading">
<header class="paper-intro"><p class="eyebrow"><a href="../../learning/">Articles</a> / <a href="../">Measured</a> / ${number} &nbsp;·&nbsp; ${tag}</p>
<h1>${title}</h1>
<p class="byline">Mateusz Pachulski &nbsp;·&nbsp; 21 December 2026</p>
${show(lead.blocks)}</header>
${content}
<section><h2>Code and recorded runs</h2>${download}<p class="note">Check the README before running. The archive includes the source, setup instructions and captured results.</p>
<p>Related lessons · ${related}</p>
<p><a href="../005-compose-accessibility/">Two identical buttons. One accessibility bug.</a> · <a href="../${config[number==='006'?1:0][0]}/">${number==='006'?'The Java rollback test':'What the MCP client missed'}</a></p></section>
</div></article></main>
<footer class="site-footer"><div class="wrap footer-inner"><a href="../">All experiments</a><a href="../../">Mateusz Pachulski</a></div></footer>
<script src="/count-views.js" defer></script><noscript><img class="gc" src="https://tronk12.goatcounter.com/count?p=%2Fmeasured%2F${slug}%2F" alt="" width="1" height="1"></noscript>
</body></html>`;
 fs.writeFileSync(path.join(dir,'index.html'),html+'\n');
}
