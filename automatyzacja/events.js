// Fixed navigation events. Never include contact text, arbitrary campaign data, or full URLs.
(() => {
  'use strict';
  const service = '/automatyzacja/';
  const cases = '/automatyzacja/case-study/';
  const path = location.pathname.replace(/(?:\/index\.html|\/?$)/, '/');
  if ([service, cases].includes(path) === false) return;

  const search = new URLSearchParams(location.search);
  const campaign = [search.get('utm_content'), search.get('utm_campaign')]
    .find(value => /^F\d{2,3}$/.test(value || ''));
  const privacy = navigator.globalPrivacyControl || navigator.doNotTrack === '1' ||
    navigator.webdriver || search.get('analytics') === 'off';

  const media = search.get('utm_source') === 'facebook' ? 'facebook' : '';
  if (campaign || search.get('analytics') === 'off') {
    for (const link of document.querySelectorAll('a[href]')) {
      const target = new URL(link.href);
      if (target.origin !== location.origin || ![service, cases].includes(target.pathname) ||
          target.pathname === path) continue;
      if (campaign) target.searchParams.set('utm_content', campaign);
      if (media) target.searchParams.set('utm_source', media);
      if (search.get('analytics') === 'off') target.searchParams.set('analytics', 'off');
      link.href = target.href;
    }
  }
  if (location.hostname !== 'pachulski.dev' || privacy) return;

  function count(eventPath, isEvent) {
    const query = new URLSearchParams({ p: eventPath, rnd: String(Math.random()).slice(2, 8) });
    if (isEvent) query.set('e', 'true');
    const pixel = new Image();
    pixel.referrerPolicy = 'no-referrer';
    pixel.src = `https://tronk12.goatcounter.com/count?${query}`;
  }

  const suffix = campaign || (media ? 'facebook' : 'unspecified');
  if (campaign || media) count(`b2b/visit-${path === cases ? 'case-study' : 'offer'}/${suffix}`, false);
  else count(path, false);

  document.addEventListener('click', event => {
    const link = event.target.closest('a[href]');
    if (!link) return;
    const destination = new URL(link.href);
    if (destination.protocol === 'mailto:' && link.closest('#kontakt')) {
      count(`b2b/contact-email/${suffix}`, true);
    } else if (destination.origin === location.origin && path === service && destination.pathname === cases) {
      count(`b2b/open-case-study/${suffix}`, true);
    } else if (destination.origin === location.origin && path === cases &&
        destination.pathname === service && destination.hash === '#kontakt') {
      count(`b2b/case-contact/${suffix}`, true);
    }
  });
  document.querySelector('#demo-scenarios')?.addEventListener('submit', event => {
    const scenario = event.submitter?.value;
    if (scenario === 'complete' || scenario === 'incomplete') count(`b2b/demo-${scenario}/${suffix}`, true);
  });
})();
