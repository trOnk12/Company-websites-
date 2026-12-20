'use strict';

const L = require('./build-learning');
const { render } = require('./design-system');

const WORKSHOP_PATH = 'automatyzacja/case-study/warsztat/';

function workshopPage() {
  const sectionLinks = render('section-nav', 'links', {
    label: 'Na tej stronie', links: [
      { text: 'Wypróbuj zgłoszenie', href: '#demo-warsztatu' },
      { text: 'Zobacz nagranie', href: '#film' },
      { text: 'Decyzje projektowe', href: '#brief' },
    ],
  });
  return L.page({
    title: 'Warsztat Podnośnik · projekt strony i obsługi zgłoszeń',
    description: 'Case study dla fikcyjnego warsztatu. Wypróbuj ścieżkę od strony kierowcy do firmowej skrzynki i zobacz, kiedy mechanik musi dopytać.',
    canonical: `${L.SITE}/${WORKSHOP_PATH}`, base: '../../../', lang: 'pl', feed: false,
    styleVersion: 'portal-8', styles: ['../../uslugi.css?v=1'], script: ['../../events.js?v=2', 'preview.js?v=2'], analyticsImage: false,
    image: `${L.SITE}/automatyzacja/og.png`, imageWidth: 1800, imageHeight: 800,
    imageAlt: 'Strony WWW dla małych firm. Lgiń i Wschowa.',
    portalHeader: render('site-header', 'menu', { base: '../../../', lang: 'pl', services: true, servicePage: 'workshop' }),
    body: `<article class="wrap service-page garage">
      <header class="service-intro case-intro">
        <p class="byline">Projekt koncepcyjny &nbsp; / &nbsp; Fikcyjny warsztat</p>
        <h1>Warsztat Podnośnik</h1>
        <p class="lede">„Da radę w środę po 16?” Mechanik ma wtedy pół godziny. Na wymianę oleju potrzebuje 45 minut. Jak odpowiedzieć, żeby kierowca nie przyjechał na próżno?</p>
        ${sectionLinks}
      </header>

      <section id="demo-warsztatu" class="section service-section" aria-labelledby="workshop-demo-title">
        <h2 id="workshop-demo-title">Od telefonu kierowcy do skrzynki warsztatu</h2>
        <p class="workshop-lede">Zmień dzień lub wybierz „Podam przez telefon”. To próba na fikcyjnych danych. Niczego nie wysyłasz ani nie rezerwujesz.</p>
        <div class="workshop-split" id="workshop-recording">
          <div class="workshop-site">
            <p class="byline">01 &nbsp; / &nbsp; Na stronie warsztatu</p>
            <h3>Zapytaj o termin</h3>
            <form id="workshop-form" aria-label="Przykładowe zgłoszenie serwisowe" hidden>
              <div class="workshop-field">
                <label for="workshop-service">Usługa</label>
                <select id="workshop-service" name="service">
                  <option value="oil">Wymiana oleju</option>
                  <option value="diagnostics">Diagnostyka usterki</option>
                </select>
              </div>
              <div class="workshop-field">
                <label for="workshop-car">Auto</label>
                <select id="workshop-car" name="car">
                  <option value="fabia">Škoda Fabia 2016</option>
                  <option value="unknown">Podam przez telefon</option>
                </select>
              </div>
              <div class="workshop-field">
                <label for="workshop-day">Kiedy możesz przyjechać?</label>
                <select id="workshop-day" name="day">
                  <option value="wed">Środa po 16.00</option>
                  <option value="thu">Czwartek po 16.00</option>
                  <option value="fri">Piątek po 16.00</option>
                </select>
              </div>
              <p class="small">Do oddzwonienia &nbsp; ••• ••• ••7</p>
              ${render('action', 'primary', { text: 'Pokaż, co dostanie warsztat', submitValue: 'preview' })}
            </form>
            ${render('status', 'idle', { id: 'workshop-status', text: '' })}
            <p id="workshop-fallback">Przykład zgłoszenia: wymiana oleju w Škodzie Fabii z 2016 r., środa po 16. Mechanik sprawdza grafik i oddzwania z propozycją czwartku o 16.15.</p>
          </div>
          <div class="workshop-inbox" id="skrzynka" tabindex="-1" role="region" aria-label="Skrzynka warsztatu i propozycja odpowiedzi">
            <div id="workshop-idle">
              <p class="byline">02 &nbsp; / &nbsp; Przed zmianą</p>
              <h3>„Da radę w środę?”</h3>
              <p>Mechanik musi zapytać o usługę i samochód, zanim otworzy kalendarz.</p>
              <p>Zobacz, co zmienia wybór usługi i podanie modelu auta w formularzu.</p>
            </div>
            <div id="workshop-message" hidden>
              <p class="byline"><svg width="20" height="16" viewBox="0 0 20 16" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="1.5"><rect x="1" y="1" width="18" height="14" rx="2"/><path d="M1 3l9 6 9-6"/></svg> 02 &nbsp; / &nbsp; E-mail do warsztatu</p>
              <h3 id="workshop-subject"></h3>
              <p><span id="workshop-inbox-car"></span><br><span id="workshop-request"></span> · tel. ••• ••• ••7</p>
              <h4>Grafik mechanika po 16.00</h4>
              <ul id="workshop-slots"></ul>
              <p id="workshop-next"></p>
              <h4>Co powiedzieć kierowcy</h4>
              <blockquote id="workshop-reply"></blockquote>
              ${render('action', 'text', { text: 'Zmień zgłoszenie', href: '#workshop-service' })}
            </div>
          </div>
        </div>
      </section>

      <section id="brief" class="section service-section case-evidence" aria-labelledby="workshop-brief-title">
        <h2 id="workshop-brief-title">Dlaczego nie dałem kierowcy przycisku „Rezerwuj”?</h2>
        <div>
          <p>W tym projekcie właściciel ma dwa stanowiska i odbiera też zlecenia przez telefon. Kiedy Kasia po pracy szuka terminu, mechanik może właśnie wpisać kogoś do papierowego zeszytu. Strona tego nie wie.</p>
          <p>Dlatego Kasia proponuje dzień. Właściciel dostaje jedno zgłoszenie na firmowy e-mail. Sprawdza swój grafik i oddzwania. Dopiero wtedy wpisuje wizytę. Czasy w przykładzie pochodzą z fikcyjnego grafiku.</p>
          <p>Piotr pożyczył auto i nie pamięta rocznika. Może wybrać „Podam przez telefon”. Mechanik od razu wie, o co dopytać. Gdyby pole było obowiązkowe, Piotr mógłby wpisać przypadkowy rok.</p>
          ${render('disclosure','plain',{labelHtml:'Co jeśli wiadomość nie dotrze?',bodyHtml:'<p>Na stronie klienta pokazałbym numer telefonu również poza formularzem. Gdy serwer nie przyjmie zgłoszenia, kierowca zobaczy błąd i zachowa wypełnione pola. Przed startem sprawdziłbym odbiór próbnej wiadomości w firmowej skrzynce i reakcję strony po odłączeniu sieci.</p>'})}
        </div>
      </section>
      <section class="section service-section case-evidence" aria-labelledby="workshop-metrics-title">
        <h2 id="workshop-metrics-title">Po czym poznam, że to działa?</h2>
        <div>
          <p>Po próbie zapytałbym kierowcę, czy może już jechać do warsztatu. Jeśli tak zrozumiał komunikat, poprawiłbym go przed uruchomieniem strony.</p>
          <p>Przez cztery tygodnie przed zmianą i cztery tygodnie po niej policzyłbym, w ilu sprawach mechanik mógł od razu zaproponować godzinę. Porównałbym ich udział we wszystkich zapytaniach ze strony. Osobno sprawdziłbym liczbę umówionych wizyt.</p>
          <p>To prototyp. Nie mierzyłem sprzedaży ani czasu pracy warsztatu.</p>
        </div>
      </section>
      <section id="film" class="section service-section case-evidence" aria-labelledby="workshop-video-title">
        <h2 id="workshop-video-title">Gdzie trafia zgłoszenie?</h2>
        <div>
          <p>W 18 sekund zobaczysz, co trafia na e-mail warsztatu i jak brak jednej informacji zmienia rozmowę.</p>
          <video class="workshop-video" controls playsinline preload="none" width="648" height="918" poster="podglad.png" aria-label="Wymiana oleju z danymi auta i bez nich, pokaz bez dźwięku">
            <source src="zgloszenie.mp4?v=2" type="video/mp4">
            <a href="zgloszenie.mp4?v=2">Otwórz nagranie</a>
          </video>
          ${render('disclosure','plain',{labelHtml:'Przeczytaj opis nagrania',bodyHtml:'<p>Kierowca chce wymienić olej w Škodzie Fabii z 2016 roku w środę po 16. Na e-mail warsztatu przychodzą usługa, auto, dzień i numer do oddzwonienia. W grafiku zostało 30 minut, a potrzeba 45. Mechanik proponuje czwartek o 16.15.</p><p>Za drugim razem kierowca wybiera „Podam przez telefon”. Mechanik dopytuje o model i rocznik, zanim zaproponuje godzinę.</p>'})}
        </div>
      </section>
      <section id="kontakt" class="section service-section service-contact" aria-labelledby="workshop-contact-title">
        <div><h2 id="workshop-contact-title">Co musisz wiedzieć przed oddzwonieniem?</h2><p>Podeślij stronę lub wizytówkę i wskaż najczęstsze pytanie klientów. Sprawdzę, czy na telefonie łatwo je zadać.</p></div>
        ${render('action', 'primary', { text: 'Porozmawiajmy o Twojej stronie', href: '../../#kontakt' })}
      </section>
    </article>`,
    footer: '<p class="small"><a href="../../">Oferta dla firm</a> · <a href="../">Projekt salonu Aurora</a></p>',
  });
}

module.exports = { WORKSHOP_PATH, workshopPage };
