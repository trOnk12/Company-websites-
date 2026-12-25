// No analytics on this page. Only change the preference after an explicit click.
(() => {
  'use strict';
  const key='pachulski:analytics';
  const status=document.getElementById('state');
  const toggle=document.querySelector('#choice button');
  const en=!navigator.language?.toLowerCase().startsWith('pl') && location.hash==='#en';
  if (en) {
    document.documentElement.lang='en';
    document.querySelectorAll('[data-en]').forEach(node=>{node.textContent=node.dataset.en;});
  }
  const word=(pl,english)=>en?english:pl;
  function failed() {
    toggle.hidden=true;
    status.dataset.variant='error';
    status.textContent=word('Nie udało się zapisać ustawienia. Użyj poniższego linku do quizu bez pomiaru lub otwórz tę stronę w zwykłej karcie.', 'This browser could not save the setting. Use the uncounted quiz link below or open this page in a regular tab.');
  }
  function show() {
    try {
      const off=localStorage.getItem(key)==='off';
      toggle.hidden=false;
      toggle.dataset.off=String(off);
      toggle.textContent=off?word('Cofnij wykluczenie','Remove exclusion'):word('Nie licz moich wejść','Exclude my visits');
      status.dataset.variant=off?'success':'idle';
      status.textContent=off?word('Gotowe. Ta przeglądarka pomija Twoje odsłony i kliknięcia na pachulski.dev.', 'Done. This browser excludes your page views and clicks on pachulski.dev.'):
        word('Ta przeglądarka nie ma ustawionego wykluczenia dla całej strony.', 'This browser has no site-wide exclusion.');
    } catch { failed(); }
  }
  toggle.addEventListener('click',()=>{
    try {
      const exclude=toggle.dataset.off!=='true';
      if (exclude) localStorage.setItem(key,'off');
      else localStorage.removeItem(key);
      if ((localStorage.getItem(key)==='off')!==exclude) return failed();
      show();
    } catch { failed(); }
  });
  window.addEventListener('storage',show);
  window.addEventListener('pageshow',show);
  show();
})();
