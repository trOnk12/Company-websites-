// Static pages only. Keep the existing canonical paths without forwarding the current URL.
(() => {
  'use strict';
  if (new URLSearchParams(location.search).get('analytics') === 'off') {
    // Preserve uncounted previews between the mileage notes and their exercises.
    document.querySelectorAll('article.card a[href]').forEach(a => {
      const url = new URL(a.href);
      if (url.origin !== location.origin ||
          !/^\/(?:labs\/(?:trip-receipts|missing-trip)\/|learning\/(?:ai-agent-mcp-queue|mcp-wrong-trip|one-tap-two-trips)(?:\.html)?)$/.test(url.pathname)) return;
      url.searchParams.set('analytics','off');
      a.href = url.href;
    });
    return;
  }
  if (location.hostname !== 'pachulski.dev' || navigator.webdriver || navigator.globalPrivacyControl ||
      /^(1|yes)$/i.test(navigator.doNotTrack || window.doNotTrack || '')) return;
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
