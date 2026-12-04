'use strict';

const L = require('./build-learning');
const DS = require('./design-system');
const { facts } = require('../automatyzacja/demo');

function automationPage() {
  const render = DS.render;
  const mailto = `mailto:m.pachulski94@gmail.com?subject=${encodeURIComponent('Automatyzacja obsługi zapytań')}`;
  const examples = ['Ile kosztuje manicure hybrydowy?', 'Jak zmienić termin wizyty?', 'Czy macie jutro wolny termin?'];
  const demo = render('feature-panel', 'dark', {
    title: 'Zapytaj przykładowy salon',
    titleId: 'demo-title',
    bodyHtml: `<p>Wypróbuj odpowiedź na podstawie cennika i zasad salonu. Ten pokaz wyszukuje gotowe odpowiedzi lokalnie w przeglądarce.</p>
      <form id="sample-questions" hidden>
        ${render('search-field', 'search', { id: 'demo-question', label: 'Twoje pytanie', placeholder: 'Np. jak umówić wizytę?', maxLength: 180 })}
        <div class="actions">
          ${render('action', 'primary', { text: 'Zapytaj', submitValue: '' })}
          ${examples.map(question => render('action', 'secondary', { text: question, submitValue: question })).join('\n')}
        </div>
      </form>
      ${render('status', 'idle', { id: 'demo-result' })}`,
  });

  return L.page({
    title: 'Automatyzacja obsługi zapytań dla małych firm – Mateusz Pachulski',
    description: 'Uporządkuj powtarzalne zapytania klientów, cennik i zapisy. Wdrożenie jednego procesu dla małych firm w okolicach Wschowy lub zdalnie.',
    canonical: `${L.SITE}/automatyzacja/`, base: '../', lang: 'pl', feed: false, styleVersion: 'portal-3', script: 'demo.js',
    portalHeader: render('site-header', 'menu', { base: '../', lang: 'pl', services: true }),
    body: `<article class="wrap narrow service-page">
      <header class="hero">
        <p class="eyebrow">Dla małych firm · Wschowa i okolice · zdalnie</p>
        <h1>Mniej pytań o ceny. Prostsze zapisy.</h1>
        <p class="lede">Pomagam uporządkować to, co klienci najczęściej piszą i o co pytają. Zaczynam od jednego procesu, który dziś zabiera Ci czas.</p>
        <div class="actions">
          ${render('action', 'primary', { text: 'Opisz swój proces', href: mailto })}
          ${render('action', 'secondary', { text: 'Wypróbuj demo', href: '#demo' })}
        </div>
      </header>
      <div id="demo">${demo}</div>
      <section class="section" aria-labelledby="scope-title">
        <h2 id="scope-title">Co można wdrożyć</h2>
        <ul>
          <li><strong>Prostsze zapisy.</strong> Sprawdzam drogę od strony lub profilu firmy do wyboru terminu. Poprawiam ten odcinek, na którym klienci się gubią.</li>
          <li><strong>Obsługa powtarzalnych pytań.</strong> Porządkuję cennik i zasady, tak żeby asystent mógł znaleźć odpowiedź. Pytania spoza bazy trafiają do pracownika.</li>
          <li><strong>Szkice odpowiedzi do akceptacji.</strong> Jeśli problem dotyczy skrzynki, można zacząć od przygotowywania szkiców. Wysyłkę zatwierdza pracownik.</li>
        </ul>
      </section>
      <section class="section" aria-labelledby="cost-title">
        <h2 id="cost-title">Zakres i koszt</h2>
        <p>Ustalamy jeden proces, źródła odpowiedzi i sytuacje, które przejmuje człowiek. Przed rozpoczęciem podaję osobno koszt wdrożenia, narzędzi i ewentualnej opieki. Wdrożenie na kontach firmy obejmuje instrukcję aktualizacji odpowiedzi.</p>
        ${render('action', 'text', { text: 'Napisz, które pytanie wraca najczęściej', href: mailto })}
      </section>
      <section class="section" aria-labelledby="sources-title">
        <h2 id="sources-title">Dokumenty użyte w demo</h2>
        <p>To dane fikcyjnego salonu. Pytania wpisane w demo pozostają w Twojej przeglądarce.</p>
        <dl>${facts.map(fact => `<dt id="${L.esc(fact.id)}"><strong>${L.esc(fact.title)}</strong></dt><dd>${L.esc(fact.text)}</dd>`).join('\n')}</dl>
      </section>
    </article>`,
    footer: `<p class="small"><a href="../">Portfolio Mateusza Pachulskiego</a></p>`,
  });
}

module.exports = { automationPage };
