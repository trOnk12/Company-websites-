'use strict';

const L = require('./build-learning');
const DS = require('./design-system');

const APPOINTMENT_FIELDS = [
  { key: 'service', label: 'Usługa', options: ['Strzyżenie', 'Koloryzacja', 'Konsultacja'] },
  { key: 'day', label: 'Dzień', options: ['Wtorek', 'Czwartek', 'Sobota'] },
  { key: 'time', label: 'Preferowana pora', options: ['Po 16.00', 'Przed 12.00', 'Między 12.00 a 16.00'] },
];

function appointmentSummary() {
  return `<dl class="aurora-fields">${APPOINTMENT_FIELDS.map(({ label, options }) =>
    `<div><dt>${L.esc(label)}</dt><dd>${L.esc(options[0])}</dd></div>`).join('')}</dl>`;
}

// The booking slips illustrate the precise failure reproduced by tests/booking-review.py.
function ticket(name, number, copy) {
  return `<div class="slip">
    <div><span>${copy.receipt}</span><span>0${number}</span></div>
    <strong>${name}</strong>
    <div class="slot">${copy.day} <b>18.00</b></div>
    <div class="stamp">${copy.confirmed}</div>
  </div>`;
}

function automationPage(lang = 'pl') {
  const nl = lang === 'nl';
  const base = nl ? '../../' : '../';
  const assets = nl ? '../' : '';
  const review = L.SITE + '/automatyzacja/';
  const copy = require('./review-copy')[lang];
  const { render } = DS;
  const email = 'm.pachulski94@gmail.com';
  const mailto = `mailto:${email}?subject=${encodeURIComponent(copy.service)}&body=${encodeURIComponent(copy.email)}`;
  const controls = (id, text) => render('action', 'secondary', { text }).replace('<button ', `<button id="${id}" `);
  const demo = render('feature-panel', 'dark', {
    title: copy.slot, titleId: 'godzina',
    bodyHtml: `<p>${copy.capacity}</p>
        <div id="booking-controls" hidden>
          <div class="switches">
            ${controls('book-test', copy.before)}
            ${controls('book-fix', copy.after)}
          </div>
          <dl class="ledger" aria-hidden="true">
            <div><dt>${copy.anna}</dt><dd id="anna"></dd></div>
            <div><dt>${copy.bartek}</dt><dd id="bartek"></dd></div>
            <div><dt>${copy.owner}</dt><dd id="owner"></dd></div>
          </dl>
          ${render('status', 'idle', { id: 'outcome' })}
        </div>
        <div id="static-outcome">
          <p>${copy.beforeResult}</p>
          <p>${copy.afterResult}</p>
        </div>`,
  });

  return L.page({
    title: copy.title,
    description: copy.description,
    canonical: nl ? review + 'nl/' : review, base, lang,
    alternates: { pl: review, nl: review + 'nl/' }, feed: false, styleVersion: 'portal-8',
    styles: [assets + 'przeglad.css?v=1'], script: ['/menu.js', assets + 'przeglad.js?v=1', assets + 'events.js?v=3'], analyticsImage: false,
    image: review + (nl ? 'nl/appcheck.png' : 'przeglad.png'),
    imageAlt: copy.imageAlt,
    portalHeader: render('site-header', 'menu', { base, lang, services: true, brandLink: BRAND_PAGE_PUBLIC }),
    body: `<article class="review">
      <header class="review-hero">
        <div class="wrap review-grid">
          <div>
            <div class="langs"><span class="label">${copy.service}</span>
              ${nl ? '<a href="../" lang="pl" hreflang="pl">Polski</a>' : '<a href="nl/" lang="nl" hreflang="nl">Nederlands</a>'}
            </div>
            <h1>${copy.headline}</h1>
            <p class="pitch">${copy.pitch}</p>
            <p class="fee">${copy.price}</p>
            <div class="review-actions">
              ${render('action', 'primary', { text: copy.availability, href: '#kontakt' })}
              ${render('action', 'text', { text: copy.example, href: '#przyklad' })}
            </div>
          </div>
          <div class="tickets" aria-hidden="true">
            ${ticket('Ania', 1, copy)}${ticket('Bartek', 2, copy)}
            <svg viewBox="0 0 310 90" fill="none" focusable="false"><path d="M65 76Q6 73 10 14M2 31Q10 10 11 13L23 27" stroke="currentColor" stroke-width="3" stroke-linecap="round"/></svg>
            <span>${copy.note}</span>
          </div>
        </div>
      </header>

      <div class="wrap">
        <section class="review-grid chapter" id="przyklad" aria-labelledby="sample-title">
          <div>
            <p class="label">${copy.demo}</p>
            <h2 id="sample-title">${copy.sampleTitle}</h2>
            <p>${copy.scenario}</p>
            <p>${copy.fault}</p>
            <p>${copy.fix}</p>
            ${render('action', 'text', { text: copy.report, href: nl ? 'reservering.pdf' : 'przeglad-rezerwacji.pdf' })}
          </div>
          <div class="example">
            ${demo}
            ${render('disclosure', 'plain', {
              labelHtml: copy.method,
              bodyHtml: `<p>${copy.evidence}</p>
              <p>${copy.limit} <a href="https://github.com/trOnk12/Company-websites-/blob/main/tests/booking-review.py">${copy.source}</a>.</p>`,
            })}
          </div>
        </section>

        <section class="review-grid chapter process" id="zakres" aria-labelledby="scope-title">
          <div>
            <p class="label">${copy.scope}</p>
            <h2 id="scope-title">${copy.scopeTitle}</h2>
            <p>${copy.scopeIntro}</p>
            <p class="fineprint">${copy.limits}</p>
          </div>
          <ol class="steps">
            <li><h3>${copy.step1}</h3><p>${copy.detail1}</p></li>
            <li><h3>${copy.step2}</h3><p>${copy.detail2}</p></li>
            <li><h3>${copy.step3}</h3><p>${copy.detail3}</p></li>
          </ol>
        </section>

        <section class="chapter byline" aria-labelledby="author-title">
          <h2 id="author-title">Mateusz Pachulski</h2>
          <div><p>${copy.about}</p>
          <p><a href="${base}measured/004-ai-written-tests/" hreflang="en">${copy.study}</a> · <a href="${base}#work" hreflang="en">Portfolio (EN)</a></p></div>
        </section>
      </div>

      <section id="kontakt" class="review-contact" aria-labelledby="contact-title">
        <div class="wrap review-grid">
          <div>
            <p class="label">${copy.availability}</p>
            <h2 id="contact-title">${copy.question}</h2>
            <p>${copy.contact}</p>
          </div>
          <div>
            <blockquote>${copy.quote}</blockquote>
            <div class="review-actions">
              ${render('action', 'primary', { text: copy.write, href: mailto })}
              <span id="copy-tools" hidden>${controls('copy-address', copy.copy)}</span>
            </div>
            <p class="address" id="address">${email}</p>
            ${render('status', 'idle', { id: 'copy-result' })}
          </div>
        </div>
      </section>
    </article>`,
    footer: `<p class="small"><a href="${base}" lang="en">Mateusz Pachulski · English portfolio</a></p>`,
  });
}

function casePage() {
  const render = DS.render;
  const contact = '../#kontakt';
  const practice = `<form id="aurora-preview" hidden aria-label="Przykładowe zapytanie do salonu">
    ${APPOINTMENT_FIELDS.map(({ key, label, options }) =>
      `<label class="aurora-input">${L.esc(label)}
        <select name="${key}">${options.map(value => `<option>${L.esc(value)}</option>`).join('')}</select>
      </label>`).join('')}
    ${render('action', 'primary', { text: 'Sprawdź, co odpisze salon', submitValue: 'preview' })}
  </form>`;
  return L.page({
    title: 'Case study: prostsze zapytanie o wizytę w salonie – Mateusz Pachulski',
    description: 'Przykład projektu dla fikcyjnego salonu Aurora. Porównaj kontakt z telefonu przed i po zmianie.',
    canonical: `${L.SITE}/automatyzacja/case-study/`, base: '../../', lang: 'pl', feed: false,
    styleVersion: 'portal-8', styles: ['../uslugi.css?v=1'], archive: true, script: ['../events.js?v=3', 'preview.js?v=2'], analyticsImage: false,
    image: `${L.SITE}/automatyzacja/case-study/og.png`,
    imageAlt: 'Aurora, fikcyjny salon. Otwarta wiadomość i formularz z trzema polami pokazane obok siebie.',
    portalHeader: render('site-header', 'menu', { base: '../../', lang: 'pl', services: true, servicePage: 'case-study' }),
    body: `<article class="wrap service-page aurora-case">
      <header class="service-intro case-intro">
        <p class="eyebrow">Projekt koncepcyjny · fikcyjny salon Aurora</p>
        <h1>Wolna godzina. Czy Marta zdąży?</h1>
        <p class="lede">Marta kończy pracę o 16. We wtorek fryzjerka ma wolne miejsce od 17 do 18. Na strzyżenie wystarczy. Co odpisać, jeśli Marta wybierze koloryzację?</p>
        ${render('action', 'text', { text: 'Wypróbuj formularz', href: '#formularz' })}
      </header>
      <section class="case-stage" aria-label="Porównanie ekranów kontaktu">
        <div class="case-comparison">
          <figure>
            <figcaption><strong>Przed zmianą</strong><span>Otwarte pole wiadomości</span></figcaption>
            <div class="aurora-phone">
              <p class="aurora-brand">Aurora</p>
              <p class="aurora-screen-title">Napisz do nas</p>
              <blockquote class="aurora-message">Dzień dobry, są wolne miejsca po pracy?</blockquote>
              <p class="aurora-reply"><strong>Salon musi dopytać</strong><br>O jaką usługę i dzień chodzi? Od której godziny pasuje?</p>
            </div>
          </figure>
          <figure id="formularz" tabindex="-1">
            <figcaption><strong>Po zmianie</strong><span>Zmień usługę i sprawdź odpowiedź</span></figcaption>
            <div class="aurora-phone aurora-phone-after">
              <p class="aurora-brand">Aurora</p>
              <p class="aurora-screen-title">Zapytaj o wizytę</p>
              <div id="aurora-static">${appointmentSummary()}</div>
              ${practice}
              ${render('status', 'idle', { id: 'aurora-result', text: 'Wtorek, 17.00–18.00 wystarczy na strzyżenie. Termin potwierdza salon.' })}
            </div>
          </figure>
        </div>
      </section>
      <section class="section service-section case-evidence" aria-labelledby="evidence-title">
        <h2 id="evidence-title">Dlaczego pytam o usługę przed godziną?</h2>
        <div>
          <p>W przykładowym salonie konsultacja trwa 30 minut, strzyżenie 60, a koloryzacja 120. Gdyby Marta najpierw wybrała 17.00, a później kolor, musiałaby zacząć od nowa.</p>
          <p>Właścicielka pracuje sama. Nie odpisuje podczas wizyt. Dlatego Marta wskazuje porę, a fryzjerka dostaje propozycję odpowiedzi i sprawdza aktualny kalendarz przed jej wysłaniem.</p>
          <p>W tym przykładzie we wtorek rano i po 16 są tylko godzinne przerwy. W czwartek po 16 są dwie godziny. Salon kończy pracę w sobotę o 14. Możesz sprawdzić te sytuacje bez wysyłania wiadomości.</p>
        </div>
      </section>
      <section class="section service-section case-evidence" aria-labelledby="aurora-pilot">
        <h2 id="aurora-pilot">Czy to ułatwi wizyty?</h2>
        <div>
          <p>To projekt do sprawdzenia. Przez dwa tygodnie policzyłbym, w ilu rozmowach salon proponuje godzinę już w pierwszej odpowiedzi. Po zmianie powtórzyłbym pomiar przez kolejne dwa tygodnie.</p>
          <p>Sprawdziłbym też, ile osób rezygnuje w trakcie formularza i ile wizyt faktycznie zapisano. Jeśli klientki porzucają formularz, zostawiłbym im możliwość napisania własnej wiadomości.</p>
        </div>
      </section>
      <section class="section service-section service-contact" id="kontakt" aria-labelledby="case-contact">
        <div><h2 id="case-contact">Budujesz własną aplikację?</h2><p>To archiwalny projekt koncepcyjny. Dziś sprawdzam, czy wybrana funkcja działa tak, jak planujesz.</p></div>
        ${render('action', 'primary', { text: 'Zapytaj o przegląd aplikacji', href: contact })}
      </section>
    </article>`,
    footer: '<p class="small"><a href="../">Przegląd aplikacji</a> · <a href="warsztat/">Projekt warsztatu</a></p>',
  });
}

// Strona /automatyzacja/marka/ jest schowana (decyzja Mateusza 13.12.2026). Zmień na true, żeby ją przywrócić:
// zbuduje się strona, wróci pozycja w menu i wpis w sitemap.
const BRAND_PAGE_PUBLIC = false;

// Pytania wywiadu: te same co w skillu marka-z-dowodami (references/wywiad.md) i w automacie wywiadu (flow 10).
const INTERVIEW = [
  'Od kiedy to robisz i jak zaczęłaś/zacząłeś?',
  'Gdzie dokładnie pracujesz? Opisz miejsce: ściany, meble, widok.',
  'Kto jest Twoim najczęstszym klientem i z czym przychodzi?',
  'Co klienci mówią po wizycie? Wklej 3 prawdziwe opinie lub wiadomości.',
  'Z czym klienci przychodzą zdenerwowani?',
  'Czego nie robisz, choć konkurencja robi?',
  'Z której usługi jesteś najbardziej dumna/dumny i dlaczego?',
  'Ile kosztuje i ile trwa najczęstsza usługa?',
  'Liczby: ile lat, ilu klientów, ocena w Google lub na Booksy.',
  'Zdjęcia przed/po, certyfikaty, szkolenia: jakie dokładnie?',
  'Z kim klienci Cię porównują?',
  'Jaka strona lub marka Ci się podoba, a której nie znosisz?',
];

// Wyniki testu A/B z 13.12.2026 (repozytorium: _marka/wyniki/). Zmieniaj tylko razem z plikami wyników.
const AB_TEST = [
  {
    label: 'Korepetytor matematyki (prawdziwe fakty)',
    plain: '30/100, odrzucona',
    method: '100/100, przyjęta',
    caught: 'kolory i fonty domyślne dla AI, przycisk z kontrastem 2,05:1, dopisany „dyplom inżynierski”',
  },
  {
    label: 'Salon fryzjerski (firma fikcyjna)',
    plain: '90/100, odrzucona',
    method: '100/100, przyjęta',
    caught: '„ponad 200 zachwyconych klientek” przy 213 opiniach, „100% uwagi”, „mistrzowskie blondy”',
  },
];

// Skąd wzięła się każda widoczna decyzja na obrazku przykładu (_marka/wyniki/aurora-skill.json).
const EXAMPLE_SOURCES = [
  ['Zielony kolor i wzór w tle', 'zielone kafle z lat 60. przy myjni, zostawione po dawnym zakładzie fryzjerskim'],
  ['Font nagłówków', 'Poltawski Nowy, polska antykwa w duchu tych samych kafli; Playfair Display odrzucony jako klisza'],
  ['Hasło', 'specjalizacja (naprawa domowych farbowań, blondy) i miejsce (kamienica przy rynku)'],
  ['Wyróżniony dowód', 'ocena 4,9 z 213 opinii na Booksy, przepisana bez zaokrągleń'],
];

function brandPage() {
  const render = DS.render;
  const email = 'm.pachulski94+wywiad@gmail.com';
  const subject = 'Wywiad do strony: [nazwa firmy]';
  const body = `Nazwa firmy i miejscowość:\n\n${INTERVIEW.map((q, i) => `${i + 1}. ${q}\n`).join('\n')}`;
  const mailto = `mailto:${email}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
  const evidence = render('feature-panel', 'dark', {
    title: 'Test: zwykłe AI kontra metoda z dowodami',
    titleId: 'test-title',
    bodyHtml: `<p>Ten sam model AI dostał te same fakty o firmie i ten sam skan konkurencji. Raz zwykłe polecenie „zaprojektuj markę”, raz metoda z dowodami. Wynik liczy skrypt kontrolny, nie model. Test z 13 grudnia 2026.</p>
      ${AB_TEST.map(row => `<div class="workflow-card">
        <p class="workflow-label">${L.esc(row.label)}</p>
        <dl>
          <dt>Zwykłe polecenie</dt><dd>${L.esc(row.plain)}</dd>
          <dt>Metoda z dowodami</dt><dd>${L.esc(row.method)}</dd>
          <dt>Co złapała kontrola</dt><dd>${L.esc(row.caught)}</dd>
        </dl>
      </div>`).join('\n      ')}`,
  });
  const criteria = [
    'Każda decyzja wskazuje fakt o firmie.',
    'Hasło i nagłówki nie pasują do konkurenta po podmianie nazwy.',
    'Zero frazesów typu „indywidualne podejście” i „z pasją”.',
    'Font nagłówków nie jest domyślnym fontem szablonów i AI.',
    'Kolory nie są domyślnymi kolorami frameworków ani kliszą branży.',
    'Tekst i przyciski są czytelne (kontrast według WCAG).',
    'Kolor główny różni się od kolorów lokalnej konkurencji.',
    'Na stronie nie ma liczb, opinii ani tytułów spoza faktów.',
    'Strona mówi słowami klientów.',
    'Znak rozpoznawczy pochodzi z prawdziwej rzeczy z firmy.',
  ];

  return L.page({
    title: 'Marka i strona www z dowodami – Mateusz Pachulski',
    description: 'Strona www dla małej firmy, w której każde zdanie, kolor i font wynika z faktów o firmie. Kontrola wyłapuje frazesy, zmyślone liczby i wygląd z szablonu.',
    canonical: `${L.SITE}/automatyzacja/marka/`, base: '../../', lang: 'pl', feed: false, styleVersion: 'portal-4',
    image: `${L.SITE}/automatyzacja/marka/og.png`, imageAlt: 'Strona, której nie da się pomylić z szablonem. Mateusz Pachulski, marka i strona www z dowodami.',
    portalHeader: render('site-header', 'menu', { base: '../../', lang: 'pl', services: true, servicePage: 'marka', brandLink: true }),
    body: `<article class="wrap service-page">
      <div class="service-opening">
        <header class="service-intro">
          <p class="eyebrow">Małe firmy · Wschowa i zdalnie</p>
          <h1>Strona, której nie da się pomylić z szablonem.</h1>
          <p class="lede">Każde zdanie, kolor i font na Twojej stronie wynika z faktów o Twojej firmie. Program kontrolny sprawdza, czy AI niczego nie zmyśliło i nie powtórzyło wyglądu konkurencji.</p>
          <div class="actions">
            ${render('action', 'primary', { text: 'Zacznij od wywiadu', href: '#kontakt' })}
            ${render('action', 'text', { text: 'Zobacz wynik testu', href: '#test' })}
          </div>
        </header>
        <div id="test" class="service-demo">${evidence}</div>
      </div>

      <section class="section service-section" aria-labelledby="process-title">
        <h2 id="process-title">Jak powstaje marka i strona</h2>
        <ol class="service-steps">
          <li><h3>Wywiad</h3><p>Odpowiadasz na 12 pytań mailem albo w rozmowie. Odpowiedzi zamieniam na listę faktów i pytań o to, czego brakuje.</p></li>
          <li><h3>Skan konkurencji</h3><p>Sprawdzam kolory, fonty i hasła firm, z którymi porównują Cię klienci, także na Booksy i Instagramie.</p></li>
          <li><h3>Marka z kontrolą</h3><p>Hasło, nagłówki, kolory i fonty. Każda decyzja wskazuje fakt, a program kontrolny musi ją przyjąć.</p></li>
          <li><h3>Plansza do akceptacji</h3><p>Widzisz każdą decyzję obok faktu, z którego wynika. Poprawiamy, zanim powstanie strona.</p></li>
          <li><h3>Strona www</h3><p>Tylko w kolorach i fontach marki. Brakujące opinie i zdjęcia czekają na liście do zebrania, a nie są wymyślane.</p></li>
          <li><h3>Pomiar przed i po</h3><p>Od pierwszego tygodnia automat co poniedziałek liczy zapytania, czas Twojej odpowiedzi i opinie w Google. Po 30 i 90 dniach dostajesz porównanie. Do tego <a href="../">automatyzacje</a>, jeśli chcesz.</p></li>
        </ol>
      </section>

      <section class="section service-section service-example" aria-labelledby="example-title">
        <h2 id="example-title">Przykład: strona z faktów</h2>
        <figure>
          <img src="przyklad-salon.jpg" width="1200" height="615" loading="lazy" alt="Górna część strony fikcyjnego salonu Studio Włosów Aurora: hasło o naprawie domowych farbowań i chłodnych blondach przy rynku we Wschowie, zielony wzór kafli i ocena 4,9 na Booksy z 213 opinii.">
          <figcaption>Fikcyjny salon ze Wschowy, zrobiony z 10 faktów z wywiadu. Firma jest wymyślona na potrzeby testu.</figcaption>
        </figure>
        <dl class="example-sources">
          ${EXAMPLE_SOURCES.map(([what, why]) => `<dt>${L.esc(what)}</dt><dd>${L.esc(why)}</dd>`).join('')}
        </dl>
      </section>

      <section class="section service-section" aria-labelledby="criteria-title">
        <h2 id="criteria-title">Co sprawdza kontrola</h2>
        <p>Marka przechodzi dopiero wtedy, gdy spełnia twarde kryteria i ma co najmniej 80 na 100 punktów.</p>
        ${render('disclosure', 'plain', { labelHtml: 'Wszystkie 10 kryteriów', bodyHtml: `<ol>${criteria.map(c => `<li>${L.esc(c)}</li>`).join('')}</ol>` })}
      </section>

      <section class="section service-section service-contact" id="kontakt" aria-labelledby="service-contact-title">
        <div>
          <h2 id="service-contact-title">Zacznij od 12 pytań</h2>
          <p>Kliknij przycisk: w mailu są już pytania. Odpowiedz krótko, własnymi słowami, i wklej prawdziwe opinie klientów. Odpiszę z listą faktów i tym, czego jeszcze brakuje. Zakres i koszt ustalimy przed rozpoczęciem.</p>
          <p class="small">Twoje odpowiedzi porządkuje AI (Zapier, AI by Zapier) na moim koncie, a notatki trafiają do mojego Notion. Nie wpisuj danych wrażliwych, np. o zdrowiu klientów. Na Twoją prośbę usunę odpowiedzi i notatki.</p>
        </div>
        <p class="actions">
          ${render('action', 'primary', { text: 'Odpowiedz na pytania mailem', href: mailto })}
          <a class="text-action" href="mailto:${email}">${email}</a>
        </p>
        ${render('disclosure', 'plain', { labelHtml: 'Pytania z wywiadu', bodyHtml: `<ol>${INTERVIEW.map(q => `<li>${L.esc(q)}</li>`).join('')}</ol>` })}
      </section>
    </article>`,
    footer: `<p class="small"><a href="../">Oferta automatyzacji</a> · <a href="../../" lang="en">Mateusz Pachulski · English portfolio</a></p>`,
  });
}

module.exports = { BRAND_PAGE_PUBLIC, automationPage, casePage, brandPage, INTERVIEW, AB_TEST, EXAMPLE_SOURCES };
