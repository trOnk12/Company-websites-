'use strict';

const L = require('./build-learning');
const DS = require('./design-system');
const { workshopPreview } = require('./build-workshop');
const { scenarios, prepareInquiry } = require('../automatyzacja/demo');

const APPOINTMENT_FIELDS = [
  { key: 'service', label: 'Usługa', options: ['Strzyżenie', 'Koloryzacja', 'Konsultacja'] },
  { key: 'day', label: 'Dzień', options: ['Wtorek', 'Czwartek', 'Sobota'] },
  { key: 'time', label: 'Preferowana pora', options: ['Po 16.00', 'Przed 12.00', 'Między 12.00 a 16.00'] },
];

function appointmentSummary() {
  return `<dl class="aurora-fields">${APPOINTMENT_FIELDS.map(({ label, options }) =>
    `<div><dt>${L.esc(label)}</dt><dd>${L.esc(options[0])}</dd></div>`).join('')}</dl>`;
}

function auroraOfferPreview() {
  return `<figure class="aurora-feature">
    <figcaption>
      <p>Projekt koncepcyjny</p>
      <strong>Jak salon dostaje kompletne zapytanie o wizytę</strong>
      ${DS.render('action', 'text', { text: 'Porównaj przed i po', href: 'case-study/' })}
    </figcaption>
    <div class="aurora-feature-screen">
      <p class="aurora-brand">Aurora</p>
      <p class="aurora-screen-title">Zapytaj o wizytę</p>
      ${appointmentSummary()}
    </div>
  </figure>`;
}

function automationPage() {
  const render = DS.render;
  const email = 'm.pachulski94@gmail.com';
  const subject = 'Strona lub obsługa zapytań w mojej firmie';
  const mailto = `mailto:${email}?subject=${encodeURIComponent(subject)}`;
  const initial = prepareInquiry(scenarios.complete);
  const demo = render('feature-panel', 'dark', {
    title: 'Od wiadomości do wyceny',
    titleId: 'demo-title',
    bodyHtml: `<p>Symulacja dla fikcyjnej firmy montażowej. Klient pisze na firmowy adres. Ekipa czyta wiadomość w swojej skrzynce. Jeśli brakuje danych, szkic dopytania może czekać na zatwierdzenie w tym samym wątku Gmaila.</p>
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
    title: 'Projektowanie stron i automatyzacja dla małych firm – Mateusz Pachulski',
    description: 'Pomagam małym firmom ze Wschowy i zdalnie poprawić stronę na telefonie oraz uprościć obsługę zapytań i rezerwacji.',
    canonical: `${L.SITE}/automatyzacja/`, base: '../', lang: 'pl', feed: false, styleVersion: 'portal-8', script: ['demo.js', 'events.js'], analyticsImage: false,
    image: `${L.SITE}/automatyzacja/og.png`, imageAlt: 'Zapytania gotowe do wyceny. Mateusz Pachulski, automatyzacja dla firm usługowych.',
    portalHeader: render('site-header', 'menu', { base: '../', lang: 'pl', services: true, brandLink: BRAND_PAGE_PUBLIC }),
    body: `<article class="wrap service-page">
      <div class="service-opening offer-opening">
        <header class="service-intro">
          <p class="eyebrow">Mateusz Pachulski · Wschowa i zdalnie</p>
          <h1>Strony dla firm usługowych</h1>
          <p class="lede">Projektuję strony i poprawiam te, które już działają. Klient może łatwo zapytać o wycenę lub termin z telefonu, a Ty dostajesz dane potrzebne do odpowiedzi.</p>
          <div class="actions">
            ${render('action', 'primary', { text: 'Porozmawiajmy o Twojej stronie', href: '#kontakt' })}
            ${render('action', 'text', { text: 'Zobacz projekt warsztatu', href: 'case-study/warsztat/' })}
          </div>
        </header>
        ${workshopPreview()}
      </div>
${servicesSection()}
      <section class="section service-section" aria-labelledby="offer-case-title">
        <h2 id="offer-case-title">Jak wygląda obsługa zgłoszenia</h2>
        <p>Klient wypełnia formularz na stronie. Zgłoszenie trafia do wskazanej skrzynki firmowej. Pracownik otwiera je, sprawdza termin lub dopytuje o brakujące informacje.</p>
        ${render('action', 'text', { text: 'Zobacz, gdzie trafia zgłoszenie', href: 'case-study/warsztat/#film' })}
      </section>
      <section class="section service-section" aria-labelledby="offer-aurora-title">
        <h2 id="offer-aurora-title">Drugi projekt · salon Aurora</h2>
        ${auroraOfferPreview()}
      </section>
      <section class="section service-section" aria-labelledby="process-demo-title">
        <h2 id="process-demo-title">Co robisz, gdy w zapytaniu brakuje danych?</h2>
        <p><a href="#demo">Zobacz, jak to działa</a></p>
        <div id="demo" class="service-demo">${demo}</div>
      </section>
${examplesSection()}

      <section class="section service-section" aria-labelledby="process-title">
        <h2 id="process-title">Zacznijmy od jednego procesu</h2>
        <ol class="service-steps">
          <li><h3>Sprawdzamy, co dziś robisz ręcznie</h3><p>Oglądamy kilka zanonimizowanych zapytań. Ustalamy, jakie informacje są potrzebne do wyceny i komu powinny trafić.</p></li>
          <li><h3>Testujemy zwykłe i niepełne wiadomości</h3><p>Podpinam jeden kanał, np. formularz lub skrzynkę. Sprawdzamy, czy karta zawiera potrzebne dane i czy brakujące informacje kończą się szkicem dopytania.</p></li>
          <li><h3>Porównujemy pracę przed i po</h3><p>Mierzymy czas potrzebny na przygotowanie zapytania do wyceny i liczymy ręczne poprawki. Dostajesz instrukcję obsługi i wyłączenia procesu.</p></li>
        </ol>
      </section>
${BRAND_PAGE_PUBLIC ? `
      <section class="section service-section" aria-labelledby="brand-title">
        <h2 id="brand-title">Potrzebujesz też strony?</h2>
        <p>Robię marki i strony www z faktów o firmie, z kontrolą, która wyłapuje frazesy i zmyślone liczby.</p>
        ${render('action', 'secondary', { text: 'Marka i strona z dowodami', href: 'marka/' })}
      </section>` : ''}

      <section class="section service-section service-contact" id="kontakt" aria-labelledby="service-contact-title">
        <div>
          <h2 id="service-contact-title">Na którym kroku robi się trudno?</h2>
          <p>Opisz jedną sytuację, która często się powtarza. Jeśli chodzi o stronę, dołącz link. Jeśli chodzi o pracę z wiadomościami lub AI, napisz, co dziś robisz ręcznie. Ustalimy zakres i koszt przed rozpoczęciem.</p>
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

function servicesSection() {
  return `<section class="section service-section" aria-labelledby="services-title">
    <h2 id="services-title">W czym mogę pomóc</h2>
    <ul class="service-steps service-offers">
      <li><h3>Strona i kontakt z telefonu</h3><p>Mogę przygotować nową stronę lub przejrzeć jedno zadanie na obecnej. Dostajesz zrzut ekranu, decyzję o najważniejszej zmianie i porównanie tego samego zadania przed i po.</p></li>
      <li><h3>Obsługa zapytań w skrzynce</h3><p>Porządkuję dane z jednego formularza lub skrzynki. Pracownik dostaje kartę sprawy we wskazanym miejscu i może zatwierdzić szkic odpowiedzi przed wysyłką.</p></li>
      <li><h3>Nauka AI na przykładzie z firmy</h3><p>Na sesji 1:1 przechodzimy przez jedno zadanie na przykładowych danych, np. przygotowanie szkicu odpowiedzi. Dostajesz instrukcję, z którą możesz powtórzyć proces samodzielnie.</p></li>
    </ul>
  </section>`;
}

function casePage() {
  const render = DS.render;
  const contact = '../#kontakt';
  const practice = `<form id="aurora-preview" hidden aria-label="Przykładowe zapytanie do salonu">
    ${APPOINTMENT_FIELDS.map(({ key, label, options }) =>
      `<label class="aurora-input">${L.esc(label)}
        <select name="${key}">${options.map(value => `<option>${L.esc(value)}</option>`).join('')}</select>
      </label>`).join('')}
    ${render('action', 'primary', { text: 'Pokaż podgląd zgłoszenia', submitValue: 'preview' })}
  </form>`;
  return L.page({
    title: 'Case study: prostsze zapytanie o wizytę w salonie – Mateusz Pachulski',
    description: 'Przykład projektu dla fikcyjnego salonu Aurora. Porównaj kontakt z telefonu przed i po zmianie.',
    canonical: `${L.SITE}/automatyzacja/case-study/`, base: '../../', lang: 'pl', feed: false,
    styleVersion: 'portal-7', script: ['../events.js', 'preview.js'], analyticsImage: false,
    image: `${L.SITE}/automatyzacja/case-study/og.png`,
    imageAlt: 'Aurora, fikcyjny salon. Otwarta wiadomość i formularz z trzema polami pokazane obok siebie.',
    portalHeader: render('site-header', 'menu', { base: '../../', lang: 'pl', services: true, servicePage: 'case-study' }),
    body: `<article class="wrap service-page aurora-case">
      <header class="service-intro case-intro">
        <p class="eyebrow">Projekt koncepcyjny · fikcyjny salon Aurora</p>
        <h1>Jak klientka pyta o termin z&nbsp;telefonu</h1>
        <p class="lede">Marta chce strzyżenie we wtorek po 16. Porównałem, co salon dostaje z luźnej wiadomości i z krótkiego formularza.</p>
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
            <figcaption><strong>Po zmianie</strong><span>Wypróbuj formularz na przykładowych danych</span></figcaption>
            <div class="aurora-phone aurora-phone-after">
              <p class="aurora-brand">Aurora</p>
              <p class="aurora-screen-title">Zapytaj o wizytę</p>
              <div id="aurora-static">${appointmentSummary()}</div>
              ${practice}
              ${render('status', 'idle', { id: 'aurora-result', text: 'Termin potwierdza salon.' })}
            </div>
          </figure>
        </div>
      </section>
      <section class="section service-section case-evidence" aria-labelledby="evidence-title">
        <h2 id="evidence-title">Co zmieniłem i&nbsp;jak sprawdziłbym efekt</h2>
        <div>
          <p>Klientka podaje usługę, dzień i porę za jednym razem. Właścicielka nadal sprawdza dostępność i potwierdza termin. Ten podgląd działa wyłącznie w przeglądarce.</p>
          <p>W prawdziwym salonie porównałbym <strong>odsetek kompletnych zapytań</strong> i <strong>czas do pierwszej odpowiedzi</strong> w dwóch równych okresach, ze źródłem w tej samej skrzynce.</p>
        </div>
      </section>
      <section class="section service-section service-contact" id="kontakt" aria-labelledby="case-contact">
        <div><h2 id="case-contact">Masz podobną ścieżkę na swojej stronie?</h2><p>Podeślij link i napisz, na którym kroku klienci najczęściej potrzebują pomocy.</p></div>
        ${render('action', 'primary', { text: 'Porozmawiajmy o Twojej stronie', href: contact })}
      </section>
    </article>`,
    footer: '<p class="small"><a href="../">Oferta dla firm</a> · <a href="warsztat/">Projekt warsztatu</a></p>',
  });
}

// Przykłady na /automatyzacja/: każdy od problemu klienta, tylko automatyzacje działające i przetestowane
// na prawdziwych kontach (12.2026, _automatyzacja/README.md: flow w nawiasie).
const EXAMPLE_GROUPS = [
  {
    title: 'Obsługa klientów',
    items: [
      { problem: '„Odpisuję wieczorem, a klientka już umówiła się gdzie indziej.”', does: 'Gdy przychodzi zapytanie, AI w minutę przygotowuje szkic odpowiedzi w tym samym wątku: z imieniem, usługą i pytaniem o to, czego brakuje, np. termin.', you: 'Czytasz szkic i klikasz „Wyślij”. Nic nie wychodzi samo.', flow: '03' },
      { problem: '„Klienci zapominają o wizytach.”', does: 'Dzień przed wizytą z kalendarza klient dostaje przypomnienie z datą i godziną po polsku.', you: 'Wpisujesz wizytę do kalendarza jak dotąd.', flow: '02' },
      { problem: '„Mam mało opinii w Google.”', does: 'Po wizycie klient dostaje podziękowanie z linkiem do opinii. Przy nowej opinii dostajesz szkic odpowiedzi, a przy ocenie 3 lub niższej osobny alarm.', you: 'Zatwierdzasz odpowiedź na opinię. Nic nie publikuje się samo.', flow: '08, 06' },
      { problem: '„Po rezerwacji przepisuję dane i wysyłam instrukcję.”', does: 'Rezerwacja z kalendarza online tworzy kartę klienta i wysyła mail z przygotowaniem do wizyty. Do newslettera trafia tylko ktoś, kto się zgodził.', you: 'Sprawdzasz kartę przed wizytą.', flow: '05' },
    ],
  },
  {
    title: 'Tworzenie treści',
    items: [
      { problem: '„Nie mam czasu ani pomysłu na posty.”', does: 'Wpisujesz temat w kalendarz treści. AI dopisuje opis, hashtagi i 3 pierwsze zdania do wyboru, a post czeka na akceptację.', you: 'Poprawiasz, wybierasz zdjęcie i publikujesz.', flow: '07' },
      { problem: '„Nie wiem, co w tym tygodniu jest najważniejsze.”', does: 'Rano w dni robocze dostajesz plan dnia z kalendarza i skrzynki, a w poniedziałek raport tygodnia z 3 wnioskami.', you: 'Czytasz 2 minuty zamiast przeglądać 4 aplikacje.', flow: '04, 09' },
    ],
  },
];

function examplesSection() {
  return `
      <section class="section service-section" aria-labelledby="examples-title">
        <h2 id="examples-title">Co mogę zautomatyzować</h2>
        <p>Każdy przykład działa i był testowany na prawdziwych kontach (Gmail, Kalendarz Google, Notion, Calendly). Ważne decyzje zostają u Ciebie.</p>
        ${EXAMPLE_GROUPS.map(group => `<h3 class="examples-group">${L.esc(group.title)}</h3>
        <ul class="service-examples">
          ${group.items.map(item => `<li>
            <p class="example-problem">${L.esc(item.problem)}</p>
            <p><strong>Co robi automat:</strong> ${L.esc(item.does)}</p>
            <p><strong>Co zostaje u Ciebie:</strong> ${L.esc(item.you)}</p>
          </li>`).join('\n          ')}
        </ul>`).join('\n        ')}
      </section>`;
}

// Strona /automatyzacja/marka/ jest schowana (decyzja Mateusza 13.12.2026). Zmień na true, żeby ją przywrócić:
// zbuduje się strona, wróci link z /automatyzacja/, pozycja w menu i wpis w sitemap.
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

module.exports = { EXAMPLE_GROUPS, BRAND_PAGE_PUBLIC, automationPage, casePage, brandPage, INTERVIEW, AB_TEST, EXAMPLE_SOURCES };
