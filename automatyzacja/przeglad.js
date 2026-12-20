// Replay the same ordering as the paper example. No network or booking API.
(() => {
  'use strict';
  const nl = document.documentElement.lang === 'nl';
  const byId = id => document.getElementById(id);
  const before = byId('book-test');
  const after = byId('book-fix');
  function replay(conditional) {
    // Both clients have already loaded the free slot. Ania writes first.
    let owner = null;
    function write(name) {
      if (conditional && owner !== null) return (nl ? 'Volgeboekt' : 'Termin zajęty');
      owner = name;
      return (nl ? 'Bevestigd' : 'Potwierdzono');
    }
    const a = write('Ania');
    const b = write('Bartek');
    byId('anna').textContent = a;
    byId('bartek').textContent = b;
    byId('owner').textContent = owner;
    before.setAttribute('aria-pressed', String(!conditional));
    after.setAttribute('aria-pressed', String(conditional));
    const status = byId('outcome');
    status.dataset.variant = conditional ? 'success' : 'error';
    status.textContent = conditional
      ? (nl ? 'Eén bevestiging. Ania heeft de plek. Bartek kiest een ander tijdstip.' : 'Jedno potwierdzenie. Ania ma termin, Bartek wybiera inny.')
      : (nl ? 'Twee bevestigingen. Alleen Bartek staat nog in de agenda.' : 'Dwa potwierdzenia. W kalendarzu Bartek zastąpił Anię.');
  }
  before.addEventListener('click', () => replay(false));
  after.addEventListener('click', () => replay(true));
  replay(false);
  byId('static-outcome').hidden = true;
  byId('booking-controls').hidden = false;

  if (navigator.clipboard && navigator.clipboard.writeText) {
    byId('copy-tools').hidden = false;
    byId('copy-address').addEventListener('click', async () => {
      const result = byId('copy-result');
      try {
        await navigator.clipboard.writeText(byId('address').textContent.trim());
        result.dataset.variant = 'success';
        result.textContent = (nl ? 'E-mailadres gekopieerd.' : 'Adres skopiowany.');
        document.dispatchEvent(new Event('review:copied'));
      } catch {
        result.dataset.variant = 'error';
        result.textContent = (nl ? 'Selecteer het adres hierboven en kopieer het zelf.' : 'Zaznacz adres powyżej i skopiuj go ręcznie.');
      }
    });
  }
})();
