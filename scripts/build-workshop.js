'use strict';

const L = require('./build-learning');
const { render } = require('./design-system');

const WORKSHOP_PATH = 'automatyzacja/case-study/warsztat/';

function workshopPreview() {
  return `<figure class="workshop-feature">
    <figcaption>
      <p class="eyebrow">Przykład dla fikcyjnego warsztatu</p>
      <h2>Od formularza do skrzynki warsztatu</h2>
      <p>Kierowca wybiera usługę. Mechanik dostaje zgłoszenie z danymi auta i decyduje, kiedy może je przyjąć.</p>
      ${render('action', 'text', { text: 'Wypróbuj formularz warsztatu', href: 'case-study/warsztat/#demo-warsztatu' })}
    </figcaption>
    <div class="workshop-ticket">
      <p class="workshop-brand">Warsztat Podnośnik</p>
      <p class="small">Podgląd skrzynki warsztatu</p>
      <p><strong>Wymiana oleju · Škoda Fabia 2016</strong><br>Preferowany dzień: środa<br>Do kontaktu z kierowcą</p>
    </div>
  </figure>`;
}

function workshopPage() {
  const sectionLinks = render('section-nav', 'links', {
    label: 'Na tej stronie', links: [
      { text: 'Wypróbuj zgłoszenie', href: '#demo-warsztatu' },
      { text: 'Obejrzyj przepływ', href: '#film' },
      { text: 'Poznaj założenia', href: '#brief' },
    ],
  });
  return L.page({
    title: 'Warsztat Podnośnik · projekt strony i obsługi zgłoszeń',
    description: 'Case study dla fikcyjnego warsztatu. Wypróbuj ścieżkę od strony kierowcy do firmowej skrzynki i zobacz, kiedy mechanik musi dopytać.',
    canonical: `${L.SITE}/${WORKSHOP_PATH}`, base: '../../../', lang: 'pl', feed: false,
    styleVersion: 'portal-8', script: ['../../events.js', 'preview.js'], analyticsImage: false,
    image: `${L.SITE}/automatyzacja/og.png`,
    imageAlt: 'Mateusz Pachulski · zapytania gotowe do wyceny',
    portalHeader: render('site-header', 'menu', { base: '../../../', lang: 'pl', services: true }),
    body: `<article class="wrap service-page">
      <header class="service-intro case-intro">
        <p class="eyebrow">Projekt koncepcyjny · fikcyjny warsztat samochodowy</p>
        <h1>Warsztat Podnośnik</h1>
        <p class="lede">Kierowca chce sprawdzić, czy warsztat wymieni olej w jego aucie, i zapytać o środę. Zaprojektowałem stronę na telefon oraz zgłoszenie, które warsztat może obsłużyć w swojej skrzynce.</p>
        ${sectionLinks}
      </header>

      <section id="demo-warsztatu" class="section service-section" aria-labelledby="workshop-demo-title">
        <h2 id="workshop-demo-title">Co widzi kierowca i co dostaje warsztat</h2>
        <p class="workshop-lede">Wypróbuj wymianę oleju z danymi auta i przypadek, w którym tych danych brakuje. Wersja pokazowa używa wyłącznie przykładowych danych, a każde zgłoszenie pozostaje w tej karcie przeglądarki.</p>
        <div class="workshop-split" id="workshop-recording">
          <div class="workshop-ticket workshop-site">
            <p class="workshop-role">Strona kierowcy</p>
            <p class="workshop-brand">Podnośnik <span>· serwis aut</span></p>
            <p class="small">Okolice Wschowy · pn.–pt. 8.00–17.00 <span class="workshop-example">(dane przykładowe)</span></p>
            <h3>Zapytaj o serwis auta</h3>
            <p>Wymieniamy olej i filtry, sprawdzamy hamulce i diagnozujemy usterki. Po zgłoszeniu oddzwonimy w godzinach pracy.</p>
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
              <p class="small workshop-sample">Preferowany dzień: środa. Kontakt: przykładowy numer do oddzwonienia.</p>
              ${render('action', 'primary', { text: 'Pokaż, co dostanie warsztat', submitValue: 'preview' })}
            </form>
            ${render('status', 'idle', { id: 'workshop-status', text: '' })}
            <div id="workshop-jump" hidden>${render('action', 'text', { text: 'Zobacz podgląd skrzynki', href: '#skrzynka' })}</div>
            <p id="workshop-fallback">Przykład zgłoszenia: wymiana oleju w Škodzie Fabii z 2016 r., preferowana środa, kontakt telefoniczny. Warsztat sprawdza grafik i oddzwania.</p>
          </div>
          <div class="workshop-ticket workshop-inbox" id="skrzynka" tabindex="-1">
            <p class="workshop-role">Skrzynka firmowa</p>
            <h3>Przyjęcia serwisowe</h3>
            <p>Na działającej stronie wysłanie formularza tworzy e-mail w firmowej skrzynce. Tutaj widzisz jego podgląd.</p>
            <div class="workshop-message">
              <p id="workshop-idle">Przykład zawiera usługę, auto, dzień i kontakt. Jeśli brakuje informacji o aucie, pracownik dopyta podczas rozmowy.</p>
              <div id="workshop-message" hidden>
                <p class="small">Ostatnie zgłoszenie w podglądzie</p>
                <p><strong id="workshop-subject"></strong></p>
                <dl>
                  <div><dt>Auto</dt><dd id="workshop-inbox-car"></dd></div>
                  <div><dt>Preferowany dzień</dt><dd>Środa</dd></div>
                  <div><dt>Kontakt</dt><dd>Przykładowy numer telefonu</dd></div>
                </dl>
                <p id="workshop-next"></p>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section id="film" class="section service-section case-evidence" aria-labelledby="workshop-video-title">
        <h2 id="workshop-video-title">Gdzie wpada zgłoszenie?</h2>
        <div>
          <video class="workshop-video" controls playsinline preload="none" width="800" height="600" aria-label="Niemy pokaz formularza kierowcy i skrzynki warsztatu">
            <source src="zgloszenie.mp4" type="video/mp4">
            <a href="zgloszenie.mp4">Otwórz nagranie</a>
          </video>
          <p>W nagraniu zobaczysz tę samą ścieżkę w działającym demo.</p>
          <ol>
            <li>Kierowca wybiera usługę i dane auta. W demo środa i przykładowy numer są już uzupełnione.</li>
            <li>Na stronie widzi informację, że warsztat potwierdzi termin. W firmowej skrzynce pojawia się temat i szczegóły zgłoszenia.</li>
            <li>Gdy danych auta brakuje, wiadomość prosi pracownika o dopytanie podczas rozmowy. Warsztat sprawdza kalendarz i oddzwania z propozycją.</li>
          </ol>
        </div>
      </section>

      <section id="brief" class="section service-section case-evidence" aria-labelledby="workshop-brief-title">
        <h2 id="workshop-brief-title">Zlecenie i hipotezy o klientach</h2>
        <div>
          <p><strong>Firma w tym scenariuszu.</strong> Niezależny warsztat pod Wschową, dwa stanowiska. Właściciel pracuje przy autach i przegląda jedną firmową skrzynkę między zleceniami. Gdy ktoś pyta wieczorem przez komunikator, informacje o samochodzie i terminie często trzeba doprecyzować. To założenia projektowe.</p>
          <p><strong>Kasia, dojeżdża autem do pracy.</strong> Wie, że potrzebuje wymiany oleju. Wieczorem porównuje warsztaty na telefonie. Chce od razu poznać zakres usług i zaproponować dzień bez rozmowy.</p>
          <p><strong>Piotr, pierwszy raz w tym warsztacie.</strong> Wie, że auto robi nietypowy hałas, i ma tylko ogólny opis. Potrzebuje kontaktu z człowiekiem. Wybiera diagnostykę, a szczegóły ustala podczas rozmowy.</p>
          <p>Persony są roboczymi hipotezami. Właściciela zapytałbym, które dane i kanały faktycznie są potrzebne. Kierowcom dałbym obie sprawy do załatwienia na swoich telefonach i obserwował, gdzie szukają pomocy.</p>
        </div>
      </section>

      <section class="section service-section case-evidence" aria-labelledby="workshop-decisions-title">
        <h2 id="workshop-decisions-title">Od wizytówki do zapytania</h2>
        <div>
          <p><strong>Punkt wyjścia w scenariuszu.</strong> Kierowca trafia z map na wizytówkę z numerem telefonu i ogólnym opisem napraw. Wieczorem odkłada kontakt albo wysyła wiadomość typu „da się w środę?”. Właściciel musi ustalić usługę, auto i możliwość oddzwonienia.</p>
          <p><strong>Decyzje w projekcie.</strong> Na pierwszym ekranie pokazuję zakres usług, godziny i następny krok. Prośba o termin kończy się propozycją dnia. Kalendarz warsztatu weryfikuje pracownik, bo diagnostyki i prostej wymiany oleju nie da się wpisać w identyczne okna.</p>
          <p><strong>Pierwsze wdrożenie.</strong> Mobilna strona, formularz, stały format wiadomości na jednej firmowej skrzynce i widoczny telefon jako alternatywa. Walidacja i dostarczanie wiadomości wymagają serwera. Jeśli wiadomość nie dotrze, strona pokaże błąd i numer telefonu. Na start pola porządkują dane według stałych reguł. Ewentualny szkic AI ma sens później, jeśli ręczne odpowiedzi wciąż zabierają czas.</p>
          <p><strong>Przekazanie właścicielowi.</strong> Strona na jego domenie, wiadomości na jego koncie i instrukcja zmiany godzin, usług oraz adresu odbiorczego. Przed startem testujemy pełne zgłoszenie, brak danych oraz awarię dostarczenia.</p>
        </div>
      </section>

      <section class="section service-section case-evidence" aria-labelledby="workshop-metrics-title">
        <h2 id="workshop-metrics-title">Jak sprawdziłbym wynik</h2>
        <div>
          <p><strong>Test prototypu.</strong> Na własnym telefonie poproś użytkownika o znalezienie wymiany oleju, zaproponowanie środy i powiedzenie, czy termin jest już ustalony. Następnie poproś o zapytanie o usterkę bez szczegółowych danych. Zapisz wykonanie zadania, pierwszy wybór i momenty zawahania.</p>
          <p><strong>Pomiar w prawdziwym warsztacie.</strong> Przez cztery tygodnie przed uruchomieniem zapisuj w tej samej ewidencji wszystkie odebrane zapytania ze strony oraz sprawy, w których trzeba dopytać o podstawowe informacje. Po uruchomieniu porównaj liczbę odebranych zapytań i odsetek spraw wymagających dopytania w oknach tej samej długości w odczytach po 30 i 90 dniach. Odnotuj zmianę reklamy, sezon i liczbę zapytań. Kliknięcie formularza to osobna miara od zgłoszenia, które warsztat faktycznie otrzymał.</p>
          <p>Status projektu: działający prototyp. Pomiar użytkowników i wyniki sprzedażowe czekają na pilotaż.</p>
        </div>
      </section>

      <section id="kontakt" class="section service-section service-contact" aria-labelledby="workshop-contact-title">
        <div><h2 id="workshop-contact-title">Chcesz pokazać mi, jak klienci trafiają do Twojej firmy?</h2><p>Podeślij stronę lub wizytówkę i wskaż najczęstsze pytanie klientów. Zaczniemy od jednej ścieżki na telefonie.</p></div>
        ${render('action', 'primary', { text: 'Porozmawiajmy o Twojej stronie', href: '../../#kontakt' })}
      </section>
    </article>`,
    footer: '<p class="small"><a href="../../">Oferta dla firm</a> · <a href="../">Projekt salonu Aurora</a></p>',
  });
}

module.exports = { WORKSHOP_PATH, workshopPage, workshopPreview };
