// Fictional free intervals in minutes from midnight. No booking or network access.
(() => {
  const form = document.getElementById('aurora-preview');
  if (!form) return;
  const result = document.getElementById('aurora-result');
  const duration = { Strzyżenie: 60, Koloryzacja: 120, Konsultacja: 30 };
  const windows = {
    'Po 16.00': [16, 20], 'Przed 12.00': [8, 12], 'Między 12.00 a 16.00': [12, 16],
  };
  const diary = {
    Wtorek: [[10,11],[13,14],[17,18]],
    Czwartek: [[9,11],[12,14],[17,19]],
    Sobota: [[9,11],[13,14]],
  };
  const phrases = {Wtorek:'we wtorek', Czwartek:'w czwartek', Sobota:'w sobotę'};
  const clock = minutes => Math.floor(minutes / 60) + '.' + String(minutes % 60).padStart(2,'0');
  document.getElementById('aurora-static').hidden = true;
  form.hidden = false;
  form.addEventListener('change', () => {
    result.textContent = 'Sprawdź, czy w wybranej porze wystarczy czasu na tę usługę.';
    result.dataset.variant = 'idle';
  });
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const service = data.get('service'), day = data.get('day'), time = data.get('time');
    const [from, to] = windows[time];
    const minutes = duration[service];
    const room = date => diary[date].map(([a,b]) => ({
      start: Math.max(a,from) * 60, length: Math.max(0, Math.min(b,to) - Math.max(a,from)) * 60,
    }));
    // The fictitious schedule repeats weekly. Keep the requested time band.
    const days = Object.keys(diary);
    const startDay = days.indexOf(day);
    const options = days.slice(startDay).concat(days.slice(0,startDay));
    const candidate = options.find(d => room(d).some(slot => slot.length >= minutes));
    const first = room(candidate).find(slot => slot.length >= minutes).start;
    const available = Math.max(...room(day).map(slot => slot.length));
    const why = candidate === day ? '' : available ?
      ' Najdłuższe wolne okno ma tylko ' + available + ' min.' :
      day === 'Sobota' ? ' W sobotę salon zamyka się o 14.00.' : ' Brak wolnego miejsca o tej porze.';
    const when = days.indexOf(candidate) < startDay ? 'w przyszłym tygodniu ' : '';
    const reply = document.createElement('strong');
    reply.textContent = '„Czy pasuje Pani ' + when + phrases[candidate] + ' od ' + clock(first) + ' do ' + clock(first + minutes) + '?”';
    result.replaceChildren(service + ' · ' + day + ' · ' + time + '\nPotrzeba ' + minutes + ' min.' + why,
      reply, 'Termin czeka na potwierdzenie.');
    result.dataset.variant = 'success';
  });
})();
