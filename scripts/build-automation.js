'use strict';

const L = require('./build-learning');
const DS = require('./design-system');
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

// Decorative calendar from the cover. The heading and actions remain live text.
function calendar() {
  const dates = ['Pn','Wt','Śr','Cz','Pt','So','Nd', ...Array.from({ length: 28 }, (_, i) => i + 1)];
  return `<div class="paper-month" aria-hidden="true">
    <strong>Wolny termin?</strong>
    <div>${dates.map(d => `<span>${d}${d === 17 ? '<svg viewBox="0 0 87 70" fill="none"><path d="M61 9 C43 4 -8 19 7 47 C20 74 82 57 81 27 C79 -2 31 8 15 26" stroke="currentColor" stroke-width="4" stroke-linecap="round"/></svg>' : ''}</span>`).join('')}</div>
  </div>`;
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
    bodyHtml: `<p>Wybierz wiadomość. To przykład bez wysyłki.</p>
      <form class="actions demo-scenarios" id="demo-scenarios" aria-label="Wybierz przykładowe zapytanie" hidden>
        ${render('action', 'secondary', { text: 'Pełne dane', submitValue: 'complete' })}
        ${render('action', 'secondary', { text: 'Bez metrażu', submitValue: 'partial' })}
        ${render('action', 'secondary', { text: 'Brakuje danych', submitValue: 'incomplete' })}
      </form>
      <div class="workflow-card">
        <p class="workflow-label">Wiadomość klienta</p>
        <blockquote id="demo-message">${L.esc(scenarios.complete.message)}</blockquote>
        <p class="workflow-label">Co wiadomo z e-maila</p>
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
    canonical: `${L.SITE}/automatyzacja/`, base: '../', lang: 'pl', feed: false, styleVersion: 'portal-8', styles: ['uslugi.css?v=1'], script: ['demo.js?v=2', 'events.js?v=2'], analyticsImage: false,
    image: `${L.SITE}/automatyzacja/og.png`, imageWidth: 1800, imageHeight: 800, imageAlt: 'Strony WWW dla małych firm. Lgiń i Wschowa. Kartka kalendarza z zakreśloną środą.',
    portalHeader: render('site-header', 'menu', { base: '../', lang: 'pl', services: true, brandLink: BRAND_PAGE_PUBLIC }),
    body: `<article class="service-page offer">
      <header class="service-intro">
        <div class="cover">
          <div class="wrap cover-art">
            <p>Lgiń &nbsp; / &nbsp; Wschowa</p>
            <h1 aria-label="Strony WWW dla małych firm">Strony WWW <em>dla ma<span class="letter-l">ł</span>ych firm<svg aria-hidden="true" viewBox="0 0 295 20" fill="none"><path d="M5 17 Q101 1 257 5 Q293 6 288 8 Q216 8 139 15" stroke="currentColor" stroke-width="4" stroke-linecap="round"/></svg></em></h1>
            ${calendar()}
          </div>
        </div>
        <div class="wrap intro-line">
          <p>Projektuję i poprawiam strony. Klient pyta o termin z telefonu, a Ty dostajesz e-mail z informacjami potrzebnymi do odpowiedzi.</p>
          <div class="actions">
            ${render('action', 'primary', { text: 'Opowiedz mi o swojej firmie', href: '#kontakt' })}
            ${render('action', 'text', { text: 'Zobacz projekt warsztatu', href: 'case-study/warsztat/' })}
          </div>
        </div>
      </header>
      <div class="wrap">
      <section id="przycisk" class="section service-section field-report" aria-labelledby="own-case">
        <div>
          <p class="byline">Z mojej strony &nbsp; / &nbsp; Korepetycje</p>
          <h2 id="own-case">Kto zasłonił przycisk? Ja.</h2>
          <p>Chciałem, żeby numer telefonu był zawsze pod ręką. Przykleiłem więc pasek kontaktu do dołu ekranu. Na małym telefonie zakrył ponad połowę przycisku do wyboru dnia.</p>
          <p>Skróciłem opis o dwie linijki i zmieniłem „Zaproponuj termin” na „Zaproponuj dzień”. Pasek został. Cały przycisk widać od razu.</p>
        </div>
        <div class="proof">
          <figure><figcaption>Przed <span>28 px pod paskiem</span></figcaption><img src="przed.png" width="320" height="290" alt="Pasek SMS, Zadzwoń i WhatsApp zasłania napis Zaproponuj termin."></figure>
          <figure><figcaption>Po <span>18 px odstępu</span></figcaption><img src="po.png" width="320" height="290" alt="Przycisk Zaproponuj dzień widać w całości nad tym samym paskiem."></figure>
          <p class="small">Dwa zrzuty z testu w Chromium. Ten sam fragment ekranu 320 × 760 px, bez przewijania.</p>
        </div>
        <div class="check-proof">
          ${render('disclosure','plain',{labelHtml:'Jak to sprawdziłem?',bodyHtml:'<p>W obu wersjach pasek zaczynał się na wysokości 691 px od góry. Dolna krawędź przycisku przesunęła się z 719 na 673 px. Sprawdziłem też, czy przycisk otwiera kalendarz. Nie mam jeszcze danych o wpływie poprawki na zapisy.</p>'})}
          ${render('action','text',{text:'Otwórz stronę korepetycji',href:'../korepetycje/?analytics=off'})}
        </div>
      </section>
      <section class="section service-section cases" id="projekty" aria-labelledby="projects-title">
        <p class="byline">Dwa projekty dla fikcyjnych firm</p>
        <h2 id="projects-title">Co dzieje się po kliknięciu?</h2>
        <article>
          <h3>Warsztat Podnośnik</h3>
          <div><p>„Wymienicie olej w środę po 16?”</p>
            <p>Mechanik ma jeszcze pół godziny. Sprawdź, co zaproponuje, gdy na wymianę potrzebuje 45 minut.</p>
            ${render('action','text',{text:'Sprawdź grafik warsztatu',href:'case-study/warsztat/#demo-warsztatu'})}</div>
        </article>
        <article>
          <h3>Salon Aurora</h3>
          <div><p>„Macie coś wolnego po pracy?”</p>
            <p>Na strzyżenie wystarczy godzina. Na koloryzację potrzeba dwóch. Zmień usługę i zobacz, kiedy salon może przyjąć Martę.</p>
            ${render('action','text',{text:'Porównaj przed i po',href:'case-study/'})}</div>
        </article>
      </section>
      <section class="section service-section" aria-labelledby="process-demo-title">
        <h2 id="process-demo-title">Co odpisać na „Ile kosztuje montaż?”</h2>
        <p>Instalator dostaje e-mail w Gmailu. Jeśli brakuje danych do wyceny, w tym samym wątku może czekać gotowe pytanie do klienta. Instalator czyta je i sam decyduje o wysłaniu.</p>
        ${render('action','text',{text:'Zobacz, jak to działa',href:'#demo'})}
        <div id="demo" class="service-demo">${demo}</div>
      </section>
${examplesSection()}
${servicesSection()}
${BRAND_PAGE_PUBLIC ? `
      <section class="section service-section" aria-labelledby="brand-title">
        <h2 id="brand-title">Potrzebujesz też strony?</h2>
        <p>Robię marki i strony www z faktów o firmie, z kontrolą, która wyłapuje frazesy i zmyślone liczby.</p>
        ${render('action', 'secondary', { text: 'Marka i strona z dowodami', href: 'marka/' })}
      </section>` : ''}

      <section class="section service-section service-contact" id="kontakt" aria-labelledby="service-contact-title">
        <div>
          <h2 id="service-contact-title">Co ma załatwić klient na Twojej stronie?</h2>
          <p>Podeślij link i jedno zadanie, np. „Spróbuj umówić wymianę opon z telefonu”. Jeśli dopiero planujesz stronę, wystarczy opis usługi i miejscowość. Zanim zaczniemy, ustalimy zakres i cenę.</p>
        </div>
        <p class="actions">
          ${render('action', 'primary', { text: 'Napisz do mnie', href: mailto })}
          <a class="text-action" href="mailto:${email}">${email}</a>
        </p>
      </section>
      </div>
    </article>`,
    footer: `<p class="small"><a href="../" lang="en">Mateusz Pachulski · English portfolio</a></p>`,
  });
}

function servicesSection() {
  return `<section class="section service-section" aria-labelledby="services-title">
    <h2 id="services-title">Co mogę dla Ciebie zrobić</h2>
    <ul class="service-steps service-offers">
      <li><h3>Strona na telefon</h3><p>Od pierwszego szkicu po publikację na Twojej domenie. Na obecnej stronie mogę poprawić jeden problem i pokazać różnicę na dwóch zrzutach ekranu.</p></li>
      <li><h3>Formularz i skrzynka</h3><p>Ustalimy, co musisz wiedzieć przed oddzwonieniem. Podłączę formularz do Twojego e-maila i sprawdzimy razem, czy próbne zgłoszenie dotarło.</p></li>
      <li><h3>Lekcja AI dla właściciela</h3><p>Na fikcyjnym zapytaniu przygotujemy odpowiedź. Sprawdzimy, czy AI nie dopisało ceny lub terminu. Dostaniesz instrukcję i przykład do powtórzenia.</p></li>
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
    ${render('action', 'primary', { text: 'Sprawdź, co odpisze salon', submitValue: 'preview' })}
  </form>`;
  return L.page({
    title: 'Case study: prostsze zapytanie o wizytę w salonie – Mateusz Pachulski',
    description: 'Przykład projektu dla fikcyjnego salonu Aurora. Porównaj kontakt z telefonu przed i po zmianie.',
    canonical: `${L.SITE}/automatyzacja/case-study/`, base: '../../', lang: 'pl', feed: false,
    styleVersion: 'portal-8', styles: ['../uslugi.css?v=1'], script: ['../events.js?v=2', 'preview.js?v=2'], analyticsImage: false,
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
        <div><h2 id="case-contact">O co najczęściej dopytujesz przed wizytą?</h2><p>Podeślij link i napisz, na którym kroku klienci najczęściej potrzebują pomocy.</p></div>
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
      { problem: '„Ciągle dopytuję o to samo.”', does: 'W Gmailu pod pytaniem o wizytę pojawia się szkic odpowiedzi z prośbą o brakujący termin.', you: 'Czytasz szkic i klikasz „Wyślij”. Nic nie wychodzi samo.', flow: '03' },
      { problem: '„Klienci zapominają o wizytach.”', does: 'Dzień przed wizytą gość wydarzenia w Kalendarzu Google dostaje e-mail z godziną i miejscem.', you: 'Dodajesz klienta jako gościa. Bez adresu gościa przypomnienie nie wychodzi.', flow: '02' },
      { problem: '„Mam mało opinii w Google.”', does: 'Po wizycie klient dostaje podziękowanie z linkiem do opinii. Przy nowej opinii dostajesz szkic odpowiedzi, a przy ocenie 3 lub niższej osobny alarm.', you: 'Zatwierdzasz odpowiedź na opinię. Nic nie publikuje się samo.', flow: '08, 06' },
      { problem: '„Po rezerwacji przepisuję dane i wysyłam instrukcję.”', does: 'Po rezerwacji w Calendly powstaje karta w Notion. Gmail wysyła instrukcję przygotowania do wizyty. Do newslettera trafia tylko ktoś, kto się zgodził.', you: 'Sprawdzasz kartę przed wizytą.', flow: '05' },
    ],
  },
  {
    title: 'Tworzenie treści',
    items: [
      { problem: '„Nie mam czasu ani pomysłu na posty.”', does: 'Wpisujesz w Notion temat, np. „Jak przygotować włosy do koloryzacji”. AI dopisuje opis, hashtagi i 3 pierwsze zdania do wyboru, a post czeka na akceptację.', you: 'Poprawiasz, wybierasz zdjęcie i publikujesz.', flow: '07' },
      { problem: '„Nie wiem, co w tym tygodniu jest najważniejsze.”', does: 'Rano w dni robocze dostajesz plan dnia z kalendarza i skrzynki, a w poniedziałek raport tygodnia z 3 wnioskami.', you: 'Wybierasz, komu odpisać najpierw i które zadania przełożyć.', flow: '04, 09' },
    ],
  },
];

function examplesSection() {
  return `
      <section class="section service-section" aria-labelledby="examples-title">
        <h2 id="examples-title">Co mogę zautomatyzować</h2>
        <p>Przykłady z testów na moich kontach. Rozwiń pytanie, żeby zobaczyć, co trzeba zrobić samemu.</p>
        ${EXAMPLE_GROUPS.map(group => `<h3 class="examples-group">${L.esc(group.title)}</h3>
        <ul class="service-examples">
          ${group.items.map(item => `<li>${DS.render('disclosure','plain',{
            labelHtml: L.esc(item.problem), bodyHtml: `<p>${L.esc(item.does)}</p><p>${L.esc(item.you)}</p>`,
          })}</li>`).join('\n          ')}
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
