'use strict';

const scenarios = {
  complete: {
    message: 'Dzień dobry, proszę o wycenę montażu klimatyzacji. Mieszkanie 45 m² we Wschowie.',
    service: 'Montaż klimatyzacji',
    town: 'Wschowa',
    area: '45 m²',
  },
  partial: {
    message: 'Dzień dobry, ile kosztuje montaż klimatyzacji w mieszkaniu we Wschowie?',
    service: 'Montaż klimatyzacji',
    town: 'Wschowa',
  },
  incomplete: {
    message: 'Dzień dobry, poproszę o wycenę montażu klimatyzacji.',
    service: 'Montaż klimatyzacji',
  },
};

function prepareInquiry({ service, town, area }) {
  const missing = [!town && 'miejscowość', !area && 'metraż'].filter(Boolean);
  return {
    service,
    town: town ?? 'Do uzupełnienia',
    area: area ?? 'Do uzupełnienia',
    step: missing.length
      ? 'Szkic do akceptacji: Dzień dobry, proszę podać ' + missing.join(' i ') + ' lokalu.'
      : 'Przekaż ekipie do wyceny. Ekipa ustala cenę i termin.',
  };
}

if (typeof module !== 'undefined') module.exports = { scenarios, prepareInquiry };

if (typeof document !== 'undefined') {
  const form = document.getElementById('demo-scenarios');
  const message = document.getElementById('demo-message');
  const result = document.getElementById('demo-record');
  const status = document.getElementById('demo-result');
  const buttons = Array.from(form.querySelectorAll('button'));

  for (const button of buttons) {
    button.setAttribute('aria-pressed', String(button.value === 'complete'));
  }
  form.addEventListener('submit', event => {
    event.preventDefault();
    const key = event.submitter?.value;
    if (!Object.hasOwn(scenarios, key)) return;
    const scenario = scenarios[key];
    const record = prepareInquiry(scenario);
    message.textContent = scenario.message;
    for (const field of result.querySelectorAll('[data-field]')) {
      field.textContent = record[field.dataset.field];
    }
    for (const button of buttons) {
      button.setAttribute('aria-pressed', String(button.value === key));
    }
    status.textContent = record.step;
  });
  form.hidden = false;
}
