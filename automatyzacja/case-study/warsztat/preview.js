// Fixed fictional scenarios. This preview does not store or send any data.
(() => {
  'use strict';
  const form = document.getElementById('workshop-form');
  const services = { oil: 'Wymiana oleju', diagnostics: 'Diagnostyka usterki' };
  const cars = { fabia: 'Škoda Fabia 2016', unknown: 'Do ustalenia w rozmowie' };
  const status = document.getElementById('workshop-status');
  const message = document.getElementById('workshop-message');
  const jump = document.getElementById('workshop-jump');

  form.addEventListener('submit', event => {
    event.preventDefault();
    const service = services[form.elements.service.value];
    const car = form.elements.car.value;
    const needsDetails = car === 'unknown';
    document.getElementById('workshop-subject').textContent = service;
    document.getElementById('workshop-inbox-car').textContent = cars[car];
    document.getElementById('workshop-next').textContent = needsDetails
      ? 'Przy oddzwonieniu dopytaj o model i rocznik auta.'
      : 'Sprawdź grafik na środę i oddzwoń do kierowcy.';
    document.getElementById('workshop-idle').hidden = true;
    message.hidden = false;
    jump.hidden = false;
    status.textContent = needsDetails
      ? 'Podgląd zgłoszenia gotowy. Warsztat dopyta o auto przez telefon.'
      : 'Podgląd zgłoszenia gotowy. Warsztat oddzwoni po sprawdzeniu grafiku.';
  });
  document.getElementById('workshop-fallback').hidden = true;
  form.hidden = false;
})();
