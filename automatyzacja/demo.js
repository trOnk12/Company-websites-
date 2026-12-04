'use strict';

const facts = [
  { id: 'demo-cennik', title: 'Cennik', text: 'Manicure hybrydowy kosztuje 95 zł i trwa 60 minut. Zdjęcie hybrydy kosztuje 35 zł i trwa 20 minut.' },
  { id: 'demo-zapisy', title: 'Zapisy', text: 'Termin potwierdza recepcja po otrzymaniu zapytania. W wiadomości podaj nazwę usługi i preferowany dzień.' },
  { id: 'demo-odwolanie', title: 'Zmiana terminu', text: 'Jeśli chcesz odwołać wizytę lub przełożyć termin, skontaktuj się z recepcją najpóźniej 24 godziny przed wizytą.' },
];

function findAnswer(question) {
  const q = question.toLowerCase().normalize('NFD').replace(/\p{Diacritic}/gu, '').replaceAll('ł', 'l');
  // The sample documents contain no live calendar or treatment advice.
  if (/\b(?:dzis|dzisiaj|jutro|pojutrze|woln\w*|dostepn\w*|alerg\w*|ciaz\w*|zdrow\w*|zagoj\w*)\b/.test(q)) return null;

  const price = /\b(?:cennik|koszt\w*|cen[ay]|ile|drogo)\b/.test(q);
  const knownService = /\b(?:hybryd\w*|manicure)\b/.test(q);
  const cancellation = /\b(?:odwol\w*|anul\w*|przeloz\w*|zmien\w*|zmiana|zrezygn\w*)\b/.test(q);
  const booking = /\b(?:umow\w*|zapis\w*|zarezerw\w*|rezerwac\w*)\b/.test(q);
  const matches = [
    price && (knownService || /^\s*cennik\W*$/u.test(q)),
    booking && !cancellation,
    cancellation,
  ];
  const matched = facts.filter((_, index) => matches[index]);
  return matched.length === 1 ? matched[0] : null;
}

if (typeof module !== 'undefined') module.exports = { facts, findAnswer };

if (typeof document !== 'undefined') {
  const form = document.getElementById('sample-questions');
  const field = document.getElementById('demo-question');
  const result = document.getElementById('demo-result');
  form.hidden = false;

  form.addEventListener('submit', event => {
    event.preventDefault();
    const example = event.submitter?.value;
    if (example) field.value = example;
    const question = field.value.trim();
    const fact = findAnswer(question);
    if (!fact) {
      result.dataset.variant = 'idle';
      result.textContent = question
        ? 'W dokumentach przykładowego salonu nie ma odpowiedzi na to pytanie. Pracownik salonu mógłby pomóc.'
        : 'Wpisz pytanie albo wybierz jeden z przykładów.';
      return;
    }

    const source = document.createElement('a');
    source.href = `#${fact.id}`;
    source.textContent = fact.title;
    result.dataset.variant = 'success';
    result.replaceChildren(fact.text, ' Źródło: ', source);
  });
}
