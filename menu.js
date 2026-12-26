'use strict';

// Native fragment navigation moves focus but leaves the popover over the destination.
const siteMenu = document.getElementById('home-menu');
siteMenu?.addEventListener('click', event => {
  if (event.defaultPrevented || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
  if (event.target.closest('a[href^="#"]')) siteMenu.hidePopover?.();
});
