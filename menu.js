'use strict';

// Native fragment navigation moves focus but leaves the popover over the destination.
const siteMenu = document.getElementById('home-menu');
siteMenu?.addEventListener('click', event => {
  if (event.defaultPrevented || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
  if (event.target.closest('a[href^="#"]')) siteMenu.hidePopover?.();
});

// Let Tab leave the disclosure without covering the next focused link.
if (siteMenu?.hidePopover) {
  const trigger = document.querySelector('[popovertarget="home-menu"]');
  document.addEventListener('focusin', event => {
    if (siteMenu.matches(':popover-open') && event.target !== trigger && !siteMenu.contains(event.target)) {
      siteMenu.hidePopover();
    }
  });
  const wide = matchMedia('(min-width: 52rem)');
  wide.addEventListener('change', () => {
    if (wide.matches && trigger?.closest('.portal-nav')) siteMenu.hidePopover();
  });
}

// Offer the interactive challenge on the English homepage. The static lab directory
// and testing lesson also link to the written version when scripting is disabled.
if (location.pathname === '/' || location.pathname === '/index.html') {
  const hero = document.querySelector('.home-hero-grid .hero-text');
  if (hero && !hero.querySelector('a[href*="labs/still-green/"]')) {
    const row = document.createElement('p');
    row.className = 'small';
    const play = document.createElement('a');
    play.className = 'text-action';
    play.dataset.ui = 'action';
    play.dataset.variant = 'text';
    play.href = '/labs/still-green/';
    play.textContent = 'Play Still Green · Can you break the app while both tests pass?';
    row.append(play);
    hero.insertBefore(row, hero.querySelector(':scope > .small'));
  }
}
