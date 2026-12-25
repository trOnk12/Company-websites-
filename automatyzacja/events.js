// Fixed actions only. Never include contact text, arbitrary campaign data, or full URLs.
(() => {
  'use strict';
  const service = '/automatyzacja/';
  const dutch = service + 'nl/';
  const cases = '/automatyzacja/case-study/';
  const workshop = `${cases}warsztat/`;
  const pages = new Map([[service, 'offer'], [dutch, 'offer-nl'], [cases, 'case-study'], [workshop, 'workshop']]);
  const path = location.pathname.replace(/(?:\/index\.html|\/?$)/, '/');
  if (!pages.has(path)) return;
  const nl = path === dutch;
  const review = nl || path === service;

  const search = new URLSearchParams(location.search);
  const campaign = [search.get('utm_content'), search.get('utm_campaign')]
    .map(value => value?.toUpperCase()).find(value => /^F\d{2,3}$/.test(value || ''));
  const privacy = navigator.globalPrivacyControl || ['1','yes'].includes(navigator.doNotTrack) ||
    globalThis.doNotTrack === '1' || navigator.webdriver || search.get('analytics') === 'off';
  const siteOff = () => {
    try { return globalThis.localStorage.getItem('pachulski:analytics') === 'off'; }
    catch { return true; }
  };
  const optKey = 'services-analytics-optout';
  let optedOut = false;
  try { optedOut = localStorage.getItem(optKey) === '1'; } catch {}
  const tags = ['facebook','messenger','instagram','whatsapp','linkedin','google','olx','qr','flyer'];
  const tag = (search.get('utm_source') || '').toLowerCase();
  let referral = 'direct-or-unknown';
  if (document.referrer) {
    try {
      const host = new URL(document.referrer).hostname;
      const domains = {facebook:'facebook.com',messenger:'messenger.com',instagram:'instagram.com',
        whatsapp:'whatsapp.com',linkedin:'linkedin.com',google:'google.com',olx:'olx.pl',own:'pachulski.dev'};
      const matches = domain => host === domain || host.endsWith('.' + domain);
      referral = matches('google.pl') ? 'google' : matches('fb.com') ? 'facebook' :
        Object.keys(domains).find(key=>matches(domains[key])) || 'other';
    } catch { referral = 'other'; }
  }
  const media = tags.includes(tag) ? tag : tags.includes(referral) ? referral : '';
  if (campaign || media || search.get('analytics') === 'off') {
    for (const link of document.querySelectorAll('a[href]')) {
      const target = new URL(link.href);
      if (target.origin !== location.origin || !pages.has(target.pathname) ||
          target.pathname === path) continue;
      if (campaign) target.searchParams.set('utm_content', campaign);
      if (media) target.searchParams.set('utm_source', media);
      if (search.get('analytics') === 'off') target.searchParams.set('analytics', 'off');
      link.href = target.href;
    }
  }
  if (location.hostname !== 'pachulski.dev' || privacy) return;

  const toggle = document.querySelector('#services-optout');
  if (toggle) {
    const control = document.querySelector('#services-control');
    const sync = () => { control.hidden = siteOff(); };
    sync();
    globalThis.addEventListener('pageshow', sync);
    globalThis.addEventListener('storage', sync);
    const label = () => {
      toggle.textContent = nl
        ? (optedOut ? 'Statistieken inschakelen' : 'Statistieken uitschakelen')
        : (optedOut ? 'Włącz statystyki' : 'Wyłącz statystyki');
    };
    label();
    toggle.addEventListener('click', () => {
      optedOut = !optedOut;
      try {
        localStorage.setItem(optKey, optedOut ? '1' : '0');
      } catch {
        document.querySelector('#services-opt-status').textContent = nl ? 'Deze keuze geldt totdat je de pagina sluit.' : 'Ustawienie działa tylko do zamknięcia tej strony.';
      }
      label();
    });
  }
  const suffix = campaign || media || 'unspecified';
  const seen = new Set();
  function count(eventPath, isEvent, once = false) {
    if (optedOut || siteOff() || (once && seen.has(eventPath))) return;
    if (once) seen.add(eventPath);
    const query = new URLSearchParams({ p: eventPath, rnd: String(Math.random()).slice(2, 8) });
    const source = media || referral;
    query.set('r',source);
    query.set('q','?' + new URLSearchParams({utm_campaign:'b2b-'+suffix,utm_source:source}));
    if (globalThis.screen?.width > 0) query.set('s', String(globalThis.screen.width));
    if (isEvent) query.set('e', 'true');
    const pixel = new Image();
    pixel.referrerPolicy = 'no-referrer';
    pixel.src = `https://tronk12.goatcounter.com/count?${query}`;
  }

  const first = name => count('b2b/' + name + '/' + suffix, true, true);
  if (campaign || media) count(`b2b/visit-${pages.get(path)}/${suffix}`, false);
  else count(path, false);

  if (review) {
    document.querySelector('#book-test')?.addEventListener('click', () => first('booking-test'));
    document.querySelector('#book-fix')?.addEventListener('click', () => first('booking-fix'));
    // A clipboard write can fail. The page signals success after the write resolves.
    document.addEventListener('review:copied', () => first('contact-copy'));
  }

  document.addEventListener('click', event => {
    const link = event.target.closest('a[href]');
    if (!link) return;
    const destination = new URL(link.href);
    const fromOffer = review && destination.origin === location.origin;
    if (fromOffer && destination.pathname === location.pathname && destination.hash === '#przyklad') {
      first('jump-example');
    } else if (fromOffer && destination.pathname === (nl ? dutch + 'reservering.pdf' : service + 'przeglad-rezerwacji.pdf')) {
      first('open-report');
    } else if (fromOffer && destination.pathname === '/korepetycje/') {
      first('open-tutoring-example');
    } else if (destination.origin === location.origin && destination.pathname === path && destination.hash === '#kontakt') {
      first('jump-contact-' + pages.get(path));
    } else if (destination.protocol === 'mailto:' && link.closest('#kontakt')) {
      if (seen.has('b2b/contact-intent/' + suffix)) first('contact-repeat');
      first('contact-intent');
      count(`b2b/contact-email/${suffix}`, true);
    } else if (fromOffer && destination.pathname === cases) {
      count(`b2b/open-case-study/${suffix}`, true);
    } else if (destination.origin === location.origin && path !== workshop && destination.pathname === workshop) {
      count(`b2b/open-workshop/${suffix}`, true);
    } else if (destination.origin === location.origin && [cases, workshop].includes(path) &&
        destination.pathname === service && destination.hash === '#kontakt') {
      count(`b2b/${path === workshop ? 'workshop-contact' : 'case-contact'}/${suffix}`, true);
    }
  });
  document.querySelector('#aurora-preview')?.addEventListener('submit', () => first('salon-preview'));
  const video = document.querySelector('.workshop-video');
  video?.addEventListener('playing', () => first('workshop-video-start'));
  video?.addEventListener('ended', () => first('workshop-video-end'));
  document.querySelector('#workshop-form')?.addEventListener('submit', () => {
    count(`b2b/workshop-preview/${suffix}`, true);
  });
  document.querySelector('#demo-scenarios')?.addEventListener('submit', event => {
    const scenario = event.submitter?.value;
    if (['complete','partial','incomplete'].includes(scenario)) count(`b2b/demo-${scenario}/${suffix}`, true);
  });
})();
