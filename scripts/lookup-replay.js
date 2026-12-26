'use strict';
const recording = require('../_learning/experiments/order-cache/observed.json');

// Render the actual Python results into HTML. No network request or model in the browser.
module.exports = function replay(kind) {
  const {render} = require('./design-system');
  const orders = kind === 'orders';
  const names = orders ? {'41':'Jacket','42':'Shoes'} : {ash:'Tuesday',cedar:'Monday'};
  const value = v => orders ? v : v + (v === 1 ? ' entry' : ' entries');
  const subject = orders ? 'order' : 'trip';
  const owner = orders ? 'Customer' : 'Driver';
  const renderEvent = (e,i) => {
    const key = Array.isArray(e.key) ? e.key.join(' / ') : e.key;
    const origin = e.reads === 1 ? 'Database' : 'Saved answer';
    return `<div class="read-row">
      <div><b>${i+1}. ${names[e.asked]}</b><span>Key · ${key}</span></div>
      <div><span>${origin}</span><b>${names[e.result.id]} · ${value(e.result.value)}</b></div>
    </div>`;
  };
  const views = Object.entries(recording[kind]).map(([mode,events])=>{
    const second=events[1], served=second.result, sent=second.sent;
    const separate=mode.endsWith('separate');
    const correct=served.id===second.asked;
    const reads=events.reduce((sum,e)=>sum+e.reads,0);
    if (correct!==separate || correct!==(second.checked!==null) || reads!==(separate ? 2 : 1))
      throw Error('Unexpected lookup trace for '+kind+' '+mode);
    const detail = correct
      ? 'Each '+subject+' has its own key. The second question made the app read the database again.'
      : 'Both questions used key '+second.key+'. The app skipped the second database lookup and put the first answer on the wrong '+subject+'.';
    return `<div data-run="${mode}"${mode==='forward_shared'?'':' hidden'}>
       <p class="key-label">${owner} ID${separate?' + '+subject+' ID':' only'} · ${reads} database read${reads===1?'':'s'}</p>
       ${events.map(renderEvent).join('')}
       <p class="handoff ${correct?'match':'wrong'}"><span>Second answer sent to the bot</span>
       <strong>${names[sent.id]} · ${value(sent.value)}</strong>
       <b>${correct?'Correct':'Wrong'}</b></p>
       <p class="reason">${detail}</p>
     </div>`;
  }).join('\n');
  const button=text=>render('action','secondary',{text});
  return `<div class="cache-demo" data-cache-replay="${kind}">
    <div class="switches" hidden>${button(orders?'Ask about shoes first':'Ask about Monday first')}${button(orders?'Include order ID':'Include trip ID')}</div>
    <div role="status" aria-atomic="true">${views}</div>
    <p class="without-controls">With separate keys, each request looks up its own record. Reverse the questions with a shared key and the second answer still comes from the first record.</p>
  </div>`;
};
