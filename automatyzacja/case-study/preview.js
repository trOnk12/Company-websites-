// The demonstration uses only the fixed example choices rendered on this page.
(() => {
  const form = document.getElementById('aurora-preview');
  if (!form) return;
  const result = document.getElementById('aurora-result');
  document.getElementById('aurora-static').hidden = true;
  form.hidden = false;

  form.addEventListener('change', () => {
    result.textContent = 'Wybierz „Pokaż podgląd zgłoszenia”, żeby zobaczyć, co dostałby salon.';
    result.dataset.variant = 'idle';
  });
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    result.textContent = `Zgłoszenie dla salonu: ${data.get('service')} · ${data.get('day')} · ${data.get('time')}. Termin czeka na potwierdzenie.`;
    result.dataset.variant = 'success';
  });
})();
