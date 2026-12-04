'use strict';

const L = require('./build-learning');
const DS = require('./design-system');
const { scenarios, prepareInquiry } = require('../automatyzacja/demo');

function automationPage() {
  const render = DS.render;
  const email = 'm.pachulski94@gmail.com';
  const subject = 'Automatyzacja zapytań w mojej firmie';
  const mailto = `mailto:${email}?subject=${encodeURIComponent(subject)}`;
  const initial = prepareInquiry(scenarios.complete);
  const demo = render('feature-panel', 'dark', {
    title: 'Od wiadomości do wyceny',
    titleId: 'demo-title',
    bodyHtml: `<p>Symulacja dla fikcyjnej firmy montażowej. Wybierz, jaką wiadomość dostała ekipa.</p>
      <form class="actions demo-scenarios" id="demo-scenarios" aria-label="Wybierz przykładowe zapytanie" hidden>
        ${render('action', 'secondary', { text: 'Pełne dane', submitValue: 'complete' })}
        ${render('action', 'secondary', { text: 'Brakuje danych', submitValue: 'incomplete' })}
      </form>
      <div class="workflow-card">
        <p class="workflow-label">Wiadomość klienta</p>
        <blockquote id="demo-message">${L.esc(scenarios.complete.message)}</blockquote>
        <p class="workflow-label">Karta zapytania dla ekipy</p>
        <dl id="demo-record">
          <dt>Usługa</dt><dd data-field="service">${L.esc(initial.service)}</dd>
          <dt>Miejscowość</dt><dd data-field="town">${L.esc(initial.town)}</dd>
          <dt>Metraż</dt><dd data-field="area">${L.esc(initial.area)}</dd>
        </dl>
        ${render('status', 'idle', { id: 'demo-result', text: initial.step })}
      </div>`,
  });

  return L.page({
    title: 'Automatyzacja zapytań dla firm usługowych – Mateusz Pachulski',
    description: 'Zamień wiadomości klientów w uporządkowane zapytania do wyceny. Pomagam małym firmom usługowym we Wschowie i zdalnie.',
    canonical: `${L.SITE}/automatyzacja/`, base: '../', lang: 'pl', feed: false, styleVersion: 'portal-4', script: 'demo.js',
    image: `${L.SITE}/automatyzacja/og.png`, imageAlt: 'Zapytania gotowe do wyceny. Mateusz Pachulski, automatyzacja dla firm usługowych.',
    portalHeader: render('site-header', 'menu', { base: '../', lang: 'pl', services: true }),
    body: `<article class="wrap service-page">
      <div class="service-opening">
        <header class="service-intro">
          <p class="eyebrow">Firmy usługowe · Wschowa i zdalnie</p>
          <h1>Zapytania gotowe do wyceny.</h1>
          <p class="lede">Kiedy jesteś u klienta, kolejne wiadomości czekają w skrzynce. Pomagam zbierać z nich potrzebne dane, żeby po powrocie można było od razu zająć się wyceną.</p>
          <div class="actions">
            ${render('action', 'primary', { text: 'Opisz swój proces', href: '#kontakt' })}
            ${render('action', 'text', { text: 'Zobacz, jak to działa', href: '#demo' })}
          </div>
        </header>
        <div id="demo" class="service-demo">${demo}</div>
      </div>

      <section class="section service-section" aria-labelledby="process-title">
        <h2 id="process-title">Zacznijmy od jednego procesu</h2>
        <ol class="service-steps">
          <li><h3>Sprawdzamy, co dziś robisz ręcznie</h3><p>Oglądamy kilka zanonimizowanych zapytań. Ustalamy, jakie informacje są potrzebne do wyceny i komu powinny trafić.</p></li>
          <li><h3>Testujemy zwykłe i niepełne wiadomości</h3><p>Podpinam jeden kanał, np. formularz lub skrzynkę. Sprawdzamy, czy karta zawiera potrzebne dane i czy brakujące informacje kończą się szkicem dopytania.</p></li>
          <li><h3>Porównujemy pracę przed i po</h3><p>Mierzymy czas potrzebny na przygotowanie zapytania do wyceny i liczymy ręczne poprawki. Dostajesz instrukcję obsługi i wyłączenia procesu.</p></li>
        </ol>
      </section>

      <section class="section service-section service-contact" id="kontakt" aria-labelledby="service-contact-title">
        <div>
          <h2 id="service-contact-title">Co najczęściej przepisujesz z wiadomości?</h2>
          <p>Napisz w dwóch zdaniach, skąd przychodzą zapytania i co robisz z nimi dalej. Ustalimy zakres i koszt przed rozpoczęciem.</p>
        </div>
        <p class="actions">
          ${render('action', 'primary', { text: 'Napisz do mnie', href: mailto })}
          <a class="text-action" href="mailto:${email}">${email}</a>
        </p>
      </section>
    </article>`,
    footer: `<p class="small"><a href="../" lang="en">Mateusz Pachulski · English portfolio</a></p>`,
  });
}

module.exports = { automationPage };
