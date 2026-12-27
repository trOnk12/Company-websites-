'use strict';
const recording = require('../_learning/experiments/order-cache/observed.json');

// Every panel and SQL statement comes from the same Python run. Controls only
// choose which pair to show and which of the two handoffs to display.
module.exports = function replay(kind) {
  const {render} = require('./design-system');
  const {esc} = require('./build-learning');
  const orders = kind === 'orders';
  const names = orders ? {'41':'Jacket','42':'Shoes'} : {ash:'Tuesday',cedar:'Monday'};
  const value = v => orders ? v : v + (v === 1 ? ' entry' : ' entries');
  const subject = orders ? 'order' : 'trip';
  const owner = orders ? 'Customer' : 'Driver';
  const label = key => Array.isArray(key) ? '(' + key.join(', ') + ')' : String(key);
  const eventRow = (e,i) => {
    const origin = e.reads === 1 ? 'Database' : 'Saved answer';
    return `<div class="read-row">
      <div><b>${i+1}. ${names[e.asked]} · ${e.asked}</b><span>Key · ${label(e.key)}</span></div>
      <div><span>${origin}</span><b>${names[e.result.id]} · ${value(e.result.value)}</b></div>
    </div>`;
  };
  const sqlRow = (event,i) => {
    const before = event.keys_before.map(label).join(', ') || 'empty';
    const statement = event.sql.length ? '<code>' + esc(event.sql.join('\n')) + '</code>' : '<b>No SQL</b> · The key already exists.';
    return `<div class="sql-row"><b>${i+1}. ${names[event.asked]} · ${event.asked}</b>
      <span>Keys before lookup · ${before}</span>
      <span>Is ${label(event.key)} missing? ${event.reads ? 'Yes. Read and save.' : 'No. Reuse the copy.'}</span>
      ${statement}<span>Result · ${event.result.id} · ${value(event.result.value)}</span></div>`;
  };
  const views = Object.entries(recording[kind]).map(([mode,events])=>{
    const [first,second] = events;
    const served=second.result, sent=second.sent;
    const separate=mode.endsWith('_separate');
    const repeat=mode.startsWith('repeat_');
    const correct=served.id===second.asked;
    const reads=events.reduce((sum,e)=>sum+e.reads,0);
    if (correct!==(separate || repeat) || correct!==(second.checked!==null) || reads!==(separate && !repeat ? 2 : 1)
      || events.some(e => e.sql.length!==e.reads || Boolean(e.reads)===e.keys_before.map(label).includes(label(e.key)))
      || sent.id!==second.asked || sent.value!==served.value)
      throw Error('Unexpected lookup trace for '+kind+' '+mode);
    const oldKey = label(first.key), newKey = label(second.key);
    const detail = repeat
      ? 'Same '+subject+' twice. Key '+newKey+' holds the right record, so reusing it saves one read.'
      : separate
        ? 'The first answer is under '+oldKey+'. There’s nothing under '+newKey+' yet, so the second request runs its own query.'
        : 'Both requests use '+newKey+'. The second one finds '+served.id+' there and skips the database. Without the ID check, the reply would pair '+sent.id+' from the question with “'+value(served.value)+'” from '+served.id+'.';
    const guard = correct
      ? 'Asked for '+second.asked+', got '+served.id+'. The IDs match, so the reply can go through.'
      : 'Asked for '+second.asked+', got '+served.id+'. The check stops the reply. It can’t supply the missing '+(orders?'status':'count')+'.';
    const trace = render('disclosure','plain',{
      labelHtml:'Inspect the SQL trace',
      bodyHtml: events.map(sqlRow).join('') +
        `<p>Before building the reply, compare requested ID <b>${second.asked}</b> with returned ID <b>${served.id}</b>.</p>`
    });
    return `<div data-run="${mode}" data-valid="${correct}"${mode==='forward_shared'?'':' hidden'}>
       <p class="key-label">${owner} ID${separate?' + '+subject+' ID':' only'} · ${reads} database read${reads===1?'':'s'}</p>
       ${events.map(eventRow).join('')}
       <p class="handoff ${correct?'match':'wrong'}"><span>Outcome of the second request</span>
       <strong data-answer="${esc(names[sent.id]+' · '+value(sent.value))}">${names[sent.id]} · ${value(sent.value)}</strong>
       <b>${correct?'Correct':'Wrong'}</b></p>
       <p class="reason">${detail}</p>
       <p class="id-check" hidden>${guard}</p>
       ${trace}
     </div>`;
  }).join('\n');
  const button=text=>render('action','secondary',{text});
  return `<div class="cache-demo" data-cache-replay="${kind}">
    <div class="switches" hidden>${button('Reverse questions')}${button('Use both IDs')}${button(orders?'Ask about shoes twice':'Check Monday twice')}${button('Check returned ID')}</div>
    <div class="trace-announce" role="status" aria-atomic="true"></div>
    ${views}
    <p class="without-controls">With separate keys, each request looks up its own record. Reverse the questions with a shared key and the second answer still comes from the first record.</p>
  </div>`;
};
