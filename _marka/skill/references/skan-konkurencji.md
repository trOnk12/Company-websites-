# Skan konkurencji w Chrome

Otwórz stronę konkurenta i wykonaj ten skrypt (Claude in Chrome: javascript_tool). Zwraca kolory tła z największą
powierzchnią, kolory przycisków i linków, font nagłówka i tekstu oraz nagłówek H1. Działa też dla kolorów w formatach
oklch/color(), bo przelicza je przez canvas.

```js
(() => { const cv=document.createElement('canvas'); cv.width=cv.height=1; const x=cv.getContext('2d',{willReadFrequently:true});
const toHex = c => { if(!c||c==='transparent'||/rgba\(0, 0, 0, 0\)/.test(c)) return null; x.clearRect(0,0,1,1); x.fillStyle='#000'; x.fillStyle=c; x.fillRect(0,0,1,1); const d=x.getImageData(0,0,1,1).data; if(d[3]<128) return null; return '#'+[d[0],d[1],d[2]].map(v=>v.toString(16).padStart(2,'0')).join(''); };
const bg={}, fg={};
document.querySelectorAll('body *').forEach(el=>{const r=el.getBoundingClientRect(); if(r.width*r.height<200||r.top>3000) return; const s=getComputedStyle(el); const b=toHex(s.backgroundColor); if(b) bg[b]=(bg[b]||0)+r.width*r.height; if(el.tagName==='A'||el.tagName==='BUTTON'){const c=toHex(s.backgroundColor)||toHex(s.color); if(c) fg[c]=(fg[c]||0)+1;}});
const top=o=>Object.entries(o).sort((a,b)=>b[1]-a[1]).slice(0,6).map(x=>x[0]);
const f = sel => { const e = document.querySelector(sel); return e ? getComputedStyle(e).fontFamily.split(',')[0].replace(/["']/g,'') : null; };
return JSON.stringify({title:document.title, bg:top(bg), buttons:top(fg), h:f('h1')||f('h2'), body:f('p')||f('body'), h1:(document.querySelector('h1')||document.querySelector('h2')||{}).innerText?.slice(0,100)}); })()
```

Do `konkurencja[].kolory` wpisz kolory wyróżniające (pomiń biel, prawie biel i prawie czerń, chyba że dominują).
Jeśli lokalne firmy nie mają stron, skanuj miejsca, gdzie klient je widzi: Booksy, profil na Instagramie, katalog.
