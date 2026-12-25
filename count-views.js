// Static pages only. Keep the existing canonical paths without forwarding the current URL.
(() => {
  'use strict';
  if (location.hostname !== 'pachulski.dev' || navigator.webdriver || navigator.globalPrivacyControl ||
      /^(1|yes)$/i.test(navigator.doNotTrack || window.doNotTrack || '') ||
      new URLSearchParams(location.search).get('analytics') === 'off') return;
  try {
    if (localStorage.getItem('pachulski:analytics') === 'off') return;
  } catch { return; }
  const link = document.querySelector('link[rel="canonical"]');
  if (!link) return;
  const canonical = new URL(link.href);
  if (canonical.origin !== location.origin) return;
  const q = new URLSearchParams({p:canonical.pathname,rnd:String(Math.random()).slice(2,10)});
  const pixel = new Image();
  pixel.referrerPolicy = 'no-referrer';
  pixel.src = 'https://tronk12.goatcounter.com/count?' + q;
})();
