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
