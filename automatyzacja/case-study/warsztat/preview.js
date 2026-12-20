// One fictional diary. A request never reserves a slot or leaves this page.
(() => {
  'use strict';
  const get = id => document.getElementById('workshop-' + id);
  const form = get('form');
  const services = {
    oil: { name: 'Wymiana oleju', minutes: 45 },
    diagnostics: { name: 'Diagnostyka usterki', minutes: 60 },
  };
  const diary = [
    { id: 'wed', name: 'Środa', phrase: 'w środę', start: '16.30', minutes: 30 },
    { id: 'thu', name: 'Czwartek', phrase: 'w czwartek', start: '16.15', minutes: 45 },
    { id: 'fri', name: 'Piątek', phrase: 'w piątek', start: '16.30', minutes: 60 },
  ];
  const status = get('status');
  const message = get('message');
  form.addEventListener('change', () => {
    message.hidden = true;
    get('idle').hidden = false;
    status.textContent = '';
    status.dataset.variant = 'idle';
  });
  form.addEventListener('submit', event => {
    event.preventDefault();
    const { service, day, car } = form.elements;
    const job = services[service.value];
    const index = diary.findIndex(row => row.id === day.value);
    const wanted = diary[index];
    const slot = diary.slice(index).find(row => row.minutes >= job.minutes);
    const unknown = car.value === 'unknown';
    get('subject').textContent = job.name;
    get('inbox-car').textContent = unknown ? 'Auto do ustalenia w rozmowie' : car.selectedOptions[0].text;
    get('request').textContent = day.selectedOptions[0].text;
    get('slots').replaceChildren(...diary.map(row => {
      const item = document.createElement('li');
      const tag = document.createElement('span');
      tag.textContent = unknown ? (row === wanted ? 'prośba' : '') :
        row === slot ? 'propozycja' : row === wanted ? 'za krótko' : '';
      item.append(row.name + ' · ' + row.minutes + ' min', tag);
      if (tag.textContent) item.className = row === slot && !unknown ? 'match' : 'wanted';
      return item;
    }));
    const reason = slot === wanted ? 'Jest wystarczająco dużo czasu.' :
      'Brakuje ' + (job.minutes - wanted.minutes) + ' min. Najbliższe wolne miejsce jest ' + slot.phrase + '.';
    get('next').textContent = unknown ? 'Przed ustaleniem czasu pracy trzeba poznać auto.' :
      'Potrzeba ' + job.minutes + ' min. ' + reason;
    get('reply').textContent = unknown ? '„Jaki to model i rocznik? Sprawdzę, ile czasu potrzebujemy.”' :
      '„Czy pasuje ' + slot.phrase + ' o ' + slot.start + '?”';
    get('idle').hidden = true;
    message.hidden = false;
    status.dataset.variant = 'success';
    status.textContent = unknown ? 'Warsztat dopyta o auto. Termin pozostaje otwarty.' :
      'Warsztat zadzwoni po sprawdzeniu grafiku. To jeszcze nie rezerwacja.';
    const inbox = document.getElementById('skrzynka');
    inbox.focus({preventScroll:true});
    inbox.scrollIntoView({block:'nearest',behavior:'instant'});
  });
  get('fallback').hidden = true;
  form.hidden = false;
})();
