# Korepetycje: jak zdobyć pierwszych uczniów

Strona: https://pachulski.dev/korepetycje/ (po polsku, dla rodziców i uczniów z okolicy). Oferta: matematyka od 4 klasy do matury, online
albo na miejscu (Lgiń, Wschowa, Sława i okolice do ok. 20 km): 50 zł (klasy 4–8, egzamin ósmoklasisty) i 60 zł (liceum, technikum, matura
podstawowa) za 60 minut; pierwsze 20 minut za darmo. Uzasadnienie ceny: sekcja „Cena (6 grudnia 2026)”. Zmiany na stronie nie mogą psuć wyglądu, który Mateusz zaakceptował.

## Zrobione na stronie (24 listopada 2026)

- Tytuł i opis z frazami, których szuka rodzic: „korepetycje z matematyki online, klasy 4–6, Wschowa”.
- Adres kanoniczny, strona w `sitemap.xml`, dane strukturalne (usługa, cena 45 zł, Lgiń, Wschowa).
- Podgląd linku na Facebooku, Messengerze i WhatsAppie: `korepetycje/og.png` (zdjęcie, cena, klasy).
- Telefon +48 789 174 023, SMS i link do WhatsApp przy głównym przycisku. Numer jest też w trzech tekstach do udostępnienia.
- FAQ o lekcji, płatności i odwołaniu. Przy kontakcie informacja o odpowiedzi zwykle w ciągu godziny.
- Test: `tests/tutoring.test.js`.

## Do zrobienia przez Mateusza (to przyniesie uczniów szybciej niż sama strona)

1. **Wizytówka w Google (Google Business Profile)** jako firma usługowa bez adresu publicznego: obszar Wschowa,
   Lgiń, Sława, Góra; kategoria „Korepetytor”; link do strony. To ona pokazuje się w Mapach na „korepetycje
   matematyka Wschowa”.
2. **Profil na e-korepetycje.net**: dopisać matematykę (od 4 klasy do matury) i link do strony, uzgodnić ceny z cennikiem strony; tam są już opinie 5,0/5.
3. **Lokalne grupy na Facebooku** (Wschowa, Sława, Lgiń, grupy rodziców szkół): post poniżej; link pokaże podgląd.
4. **Ogłoszenie na tablicy** w szkole, bibliotece, sklepie w Lginiu: kartka A5 z ceną i kodem QR do strony.

## Z telefonu jednym dotknięciem

`https://pachulski.dev/korepetycje/udostepnij/` (ukryta przed Google; dodaj do ekranu głównego telefonu):
wybierz jedną z 3 wersji tekstu i dotknij Facebook (udostępnij w grupie), WhatsApp, Messenger albo OLX;
tekst z linkiem jest od razu w schowku. Publikujesz Ty, więc to zgodne z regulaminami grup i Facebooka.
Automat z GitHub Actions też uruchomisz z telefonu: aplikacja GitHub → repozytorium → Actions →
„Publish tutoring offer” → Run workflow.

## Automatyczna publikacja (`scripts/publish-tutoring.mjs` + `.github/workflows/publish-tutoring.yml`)

Publikuje tylko tam, gdzie pozwala oficjalne API, i nic nie robi bez Twoich kluczy (sekrety w GitHub:
Settings → Secrets and variables → Actions). Bez `--send` skrypt tylko pokazuje, co by wysłał.

- **Fanpage na Facebooku**: co drugi poniedziałek post z linkiem do strony (3 wersje tekstu na zmianę).
  Załóż stronę „Korepetycje z matematyki – Mateusz Pachulski”, w Meta for Developers utwórz aplikację, wygeneruj
  długoterminowy token strony z uprawnieniem `pages_manage_posts`, zapisz `FB_PAGE_ID` i `FB_PAGE_TOKEN`.
- **Grupy na Facebooku: nie da się automatycznie.** Meta wyłączyła publikowanie w grupach przez API (kwiecień 2024);
  boty logujące się na prywatne konto łamią regulamin i kończą się blokadą. Udostępniaj post ze strony do grup
  ręcznie (Udostępnij → W grupie), raz na 2 tygodnie, zgodnie z zasadami każdej grupy.
- **OLX**: jedno ogłoszenie przez oficjalne Partner API, z automatycznym przedłużaniem; kolejne uruchomienia je
  aktualizują. Kroki (jednorazowo):
  1. developer.olx.pl → zaloguj się kontem OLX, „Partner details”, dodaj aplikację z Redirect URI
     `https://pachulski.dev/korepetycje/olx/`; po akceptacji OLX dostaniesz `OLX_CLIENT_ID` i `OLX_CLIENT_SECRET`.
  2. `node scripts/publish-tutoring.mjs olx-categories` (i dalej z `parentId`): znajdź kategorię korepetycji.
     Uwaga: przez API w Polsce działa tylko część kategorii; jeśli korepetycji tam nie ma, ogłoszenie dodaj
     ręcznie na olx.pl (raz; OLX sam je przedłuża), a skrypt pomiń.
  3. `olx-attributes <id>`: wymagane atrybuty kategorii → sekret `OLX_ATTRIBUTES` (JSON).
  4. Otwórz `https://www.olx.pl/oauth/authorize/?client_id=…&response_type=code&scope=read write v2&redirect_uri=https://pachulski.dev/korepetycje/olx/`,
     skopiuj kod ze strony i uruchom `olx-token <kod>` → sekret `OLX_REFRESH_TOKEN`.
  5. Sekrety `OLX_CATEGORY_ID`, `OLX_CITY_ID` (Lgiń lub Wschowa, z `/api/partner/cities`), `OLX_CONTACT_NAME`;
     po pierwszym ogłoszeniu `OLX_ADVERT_ID`. Pierwsze uruchomienie zrób ręcznie (Actions → Run workflow)
     i sprawdź ogłoszenie na OLX; format zapytania o token sprawdzimy wtedy na żywo.

## Cena (6 grudnia 2026)

Decyzja: **50 zł / 60 minut** w szkole podstawowej (klasy 4–8, egzamin ósmoklasisty) i **60 zł / 60 minut** w liceum
i technikum (matura podstawowa). Wcześniej 45 / 50 / 60 zł za 45 minut, czyli 60, 67 i 80 zł za godzinę.

Dlaczego:
- Rynek w 2026 r. (ogłoszenia, sprawdzone 6 grudnia): we Wschowie nauczyciel matematyki bierze 70 zł / 60 min, najtańsza oferta
  to 40 zł / 45 min w podstawówce i 50 zł w liceum. Mediana w Polsce to ok. 60 zł / h, w podstawówce ok. 53 zł, w liceum ok. 66 zł
  (analiza ogłoszeń e-korepetycje.net, lipiec 2026). Online w Lesznie od 50 zł / h.
- Poprzednia stawka za liceum (80 zł / h) była wyższa niż u lokalnego nauczyciela, a strona nie ma jeszcze opinii z matematyki.
  Rodzic wybrałby nauczyciela.
- Pełna godzina za okrągłą kwotę jest łatwiejsza do porównania („50 zł za godzinę”) i daje więcej za jeden dojazd.
- Cel teraz to pierwsi uczniowie i opinie, nie najwyższa stawka.

Kiedy podnieść: po 5 prawdziwych opiniach o matematyce albo gdy grafik jest pełny. Nowym uczniom wtedy 60 / 70 zł; obecni zostają
przy swojej cenie do końca roku szkolnego. Nie pisać „promocja” ani „ostatnie miejsca”, jeśli to nieprawda.

## Kryteria dobrej strony (sprawdzaj przy każdej zmianie)

Rodzic klika post na Facebooku, na telefonie, w przeglądarce Facebooka. Strona jest dobra, gdy:
1. **W 5 sekund wiadomo co, dla kogo, gdzie i za ile:** nagłówek, klasy, online i na miejscu, cena za godzinę.
2. **Kontakt to jedno dotknięcie** i działa w przeglądarce Facebooka: SMS z gotowym tekstem, telefon, WhatsApp, zawsze w zasięgu kciuka.
3. **Widać, kto uczy:** twarz, imię, miejscowość, wykształcenie, prawdziwe opinie ze źródłem.
4. **Widać, jak uczy, na każdym poziomie:** przykład dla klas 4–6, klasy 8 i liceum, z rozwiązaniem krok po kroku.
5. **Zero ryzyka:** darmowe 20 minut, płatność po lekcji, jasne zasady odwołania, rodzic może być obok.
6. **Nic wymyślonego:** żadnych opinii, wyników ani „ostatnich miejsc”, których nie ma.
7. **Podgląd linku sprzedaje:** zdjęcie, aktualna cena i „20 minut za darmo” na obrazku podglądu.
8. **Poprawna polszczyzna:** jedna forma zwracania się (na „Ty”), bez jednoliterowych słów na końcu linii.
9. **Działa szybko i bez błędów:** jedna lekka strona, bez błędów w konsoli, bez przewijania w bok na telefonie.
10. **Da się znaleźć:** tytuł z „korepetycje z matematyki” i „Wschowa”, dane strukturalne z ceną, strona w sitemap.

## Start w grupach na Facebooku (plan z 6 grudnia 2026)

Strona jest gotowa na ruch z Facebooka:
- **Na telefonie główny przycisk to SMS z gotowym tekstem**, bo w przeglądarce wbudowanej w Facebooka link do poczty bywa zawodny. Na komputerze nadal jest e-mail.
- **Są przykłady dla każdego poziomu:** ułamki (klasy 4–6), procenty z kurtką (klasa 8, link `#procenty` otwiera to zadanie) i suma 1 + 2 + … + 100 (liceum).
- **Obrazki do postów są w `korepetycje/fb/`:** `oferta.jpg` (zdjęcie, ceny, telefon) i `zagadka.jpg` (zadanie z kurtką). Na stronie `udostepnij/` są do pobrania jednym dotknięciem.
- **Wersja „Zagadka” na stronie `udostepnij/`** ma tekst pod obrazek z zagadką.

### Raz, przed pierwszym postem (ok. 30 minut)
1. Profil na Facebooku: wyraźne zdjęcie twarzy, a w „Informacjach” praca „Korepetycje z matematyki” i miejscowość. Rodzic najpierw kliknie w profil.
2. Na swoim telefonie kliknij „Napisz SMS” na stronie i sprawdź, czy otwiera się wiadomość z gotowym tekstem.
3. Znajdź grupy. Wpisz w wyszukiwarkę grup: Wschowa, Sława, Szlichtyngowa, Lgiń, a do tego „ogłoszenia”, „mamy”, „rodzice”. Do lekcji online przydadzą się też grupy z Leszna i Głogowa. W każdej przeczytaj zasady: wiele grup pozwala na ogłoszenia tylko w wybrany dzień albo w przypiętym wątku.

### Pierwsze dwa tygodnie
1. **Dzień 1: oferta.** Dodaj `oferta.jpg` i tekst 1 w 2–3 największych grupach, które pozwalają na ogłoszenia. Dobra pora to wieczór w tygodniu albo niedziela wieczorem, kiedy rodzice planują tydzień (to zasada z doświadczenia, nie pomiar).
2. **Dzień 3–4: zagadka.** Dodaj `zagadka.jpg` z tekstem „Zagadka” tam, gdzie wolno publikować takie posty. Na komentarze odpowiadaj krótko i życzliwie, a po dniu dopisz rozwiązanie w komentarzu z linkiem do `#procenty`. W komentarzach nie sprzedawaj.
3. **Odpisuj w ciągu godziny**, bo tak obiecuje strona. Rodzic, który czeka do jutra, pisze do kogoś innego.
4. **Zapisuj, skąd są kontakty:** grupa, data, wiadomość, czy była lekcja. Wystarczy notatka w telefonie. Po dwóch tygodniach widać, która grupa działa.
5. **Co 2 tygodnie nowy post**, inny niż poprzedni (inna zagadka albo inny tekst). Ten sam post wklejany często grupy traktują jak spam.

### Dobry moment
W grudniu i styczniu szkoły robią próbne egzaminy ósmoklasisty i próbne matury, a przed feriami rodzice zaczynają szukać pomocy. To dobry czas na pierwszy post.

### Po pierwszych uczniach
- Poproś rodzica o krótką opinię w wizytówce Google. Opinie o matematyce to dziś największa luka na stronie.
- Prawdziwą opinię dopisz na stronę (zasada niżej: tylko prawdziwe, z podpisem).
- Następne zagadki do postów: zadania, z którymi przychodzą uczniowie. To najlepszy materiał, bo dotyczy tego, czego właśnie uczą się dzieci w okolicy.

## Gotowe posty do grup (6 grudnia 2026)

**Post 1: oferta** (dodaj zdjęcie `korepetycje/fb/oferta.jpg`):

> Dzień dobry! Jestem Mateusz z Lginia i uczę matematyki od 4 klasy do matury, u ucznia w okolicy Wschowy albo online. Pierwsze 20 minut za darmo, potem od 50 zł za godzinę. Na początek wystarczy jedno zadanie, z którym dziecko ma kłopot: rozrysujemy je razem krok po kroku.
> Tel., SMS, WhatsApp: 789 174 023
> Przykładowe zadania i szczegóły: https://pachulski.dev/korepetycje/

**Post 2: zagadka**, 2–3 dni później (dodaj zdjęcie `korepetycje/fb/zagadka.jpg`; bez linku i bez reklamy, żeby ludzie zgadywali w komentarzach):

> Zagadka dla ósmoklasisty (i rodzica): kurtka kosztowała 200 zł. Najpierw potaniała o 20%, potem podrożała o 20%. Ile kosztuje teraz? A) 200 zł, B) 192 zł, C) 208 zł. Napisz w komentarzu A, B albo C. Rozwiązanie jutro!

**Komentarz pod zagadką, następnego dnia:**

> Rozwiązanie: B) 192 zł. Obniżka: 20% z 200 zł to 40 zł, zostaje 160 zł. Podwyżkę liczymy już od 160 zł: 20% to 32 zł, więc 160 + 32 = 192 zł. Dlatego cena nie wraca do 200 zł. Takie zadania rozrysowujemy na lekcjach. Jeśli dziecko potrzebuje pomocy z matematyką: 789 174 023, a więcej przykładów jest tu: https://pachulski.dev/korepetycje/#procenty


**Kolejne zagadki, co 2 tygodnie** (obrazki w `korepetycje/fb/`, teksty na `udostepnij/`, bez linku w poście):

- `zagadka-suma.jpg`: „Zagadka dla licealisty (i rodzica): ile to 1 + 2 + 3 + … + 100? Bez kalkulatora, da się w pamięci w minutę. A) 5000, B) 5050, C) 10 100. Napisz w komentarzu A, B albo C. Rozwiązanie jutro!”
  Komentarz następnego dnia: „Rozwiązanie: B) 5050. Łączymy liczby w pary z dwóch końców: 1 + 100, 2 + 99, 3 + 98… Każda para daje 101, a par jest 50, więc 50 · 101 = 5050. To ten sam pomysł, co wzór na sumę ciągu arytmetycznego z matury. Jeśli dziecko potrzebuje pomocy z matematyką: 789 174 023, więcej przykładów: https://pachulski.dev/korepetycje/#ciagi”
- `zagadka-ulamki.jpg`: „Zagadka dla piątoklasisty (i rodzica): co jest większe, dwie trzecie pizzy czy trzy piąte pizzy? A) 2/3, B) 3/5, C) tyle samo. Napisz w komentarzu A, B albo C. Rozwiązanie jutro!”
  Komentarz następnego dnia: „Rozwiązanie: A) 2/3. Sprowadzamy oba ułamki do piętnastych: 2/3 = 10/15, a 3/5 = 9/15. 10 kawałków to więcej niż 9, więc dwie trzecie pizzy to więcej. Najłatwiej to zobaczyć na rysunku pizzy pokrojonej na 15 kawałków. Jeśli dziecko potrzebuje pomocy z matematyką: 789 174 023, więcej przykładów: https://pachulski.dev/korepetycje/#przyklad”

**Ulotka A5 na tablice ogłoszeń:** `korepetycje/fb/ulotka-a5.pdf` (szkoła, biblioteka, sklep w Lginiu, przychodnia). Drukuj w 100%, bez dopasowania; potnij paski z numerem na dole wzdłuż kresek. Przed wydrukiem zeskanuj kod QR telefonem: ma otworzyć https://pachulski.dev/korepetycje/.

Teksty 1–3 i zagadki są też na `korepetycje/udostepnij/` (kopiowanie jednym dotknięciem).

## Zasada

Nie wpisywać na stronę ani do danych strukturalnych opinii, których nie ma; opinie z programowania są podpisane
jako opinie z programowania i linkują do źródła.

## Zakres (22 listopada 2026)

Mateusz: „dlaczego nie liceum?”. Decyzja: **od 4 klasy do matury, online i na miejscu.** Rynek (raport
`_tutoring-review-2026-11-21.md`): we Wschowie jedyna konkurencja uczy klasy 4–8 i maturę za 90 zł/h, tylko na
miejscu; matura podstawowa w regionie kosztuje 60–100 zł/h. Cena 60 zł / 45 min (80 zł/h) była wtedy w środku rynku; 6 grudnia 2026 zmieniona, patrz „Cena”.
Zasada: nie pisać o wynikach matur ani zdawalności, dopóki nie ma uczniów po egzaminie; opisywać tylko sposób pracy.
## Ustalone 6 grudnia 2026 (Mateusz: „podejmij najlepsze decyzje”)

- Dojazd: Lgiń, Wschowa, Sława i okolice do ok. 20 km (Mateusz ma auto), w cenie lekcji.
- Lekcje online: Google Meet (rozmowa we dwoje bez limitu czasu na darmowym koncie; Zoom za darmo kończy po 40 min), tablica Excalidraw („Live collaboration”, bez konta; zapisać jako obrazek przed zamknięciem karty), GeoGebra do wykresów i geometrii. Uczeń pisze w zeszycie i pokazuje do kamery albo wysyła zdjęcie. Plan B: telefon + zdjęcia na WhatsAppie. Tablet graficzny (XP-Pen Deco / Wacom One S) kupić przy pierwszym uczniu online.
- Po każdej lekcji: zdjęcie notatki i jedno zdanie do rodzica (co poszło dobrze, co poćwiczyć). Obiecane na stronie w „Jak wygląda lekcja…”, więc trzeba to robić albo usunąć zdanie.

## Do ustalenia
- Przetestować przycisk SMS w aplikacji Facebook na iPhonie i na Androidzie.
- Dalej niż ok. 20 km od Lginia: dopłata za dojazd albo lekcje online (do ustalenia przy pierwszym takim zapytaniu).
- Potwierdzenie numeru WhatsApp +48 789 174 023; opcjonalnie nazwa m.me do Messengera.
- Liczba lekcji tygodniowo i stałe wolne terminy (wtedy dopisać jedną linijkę „Wolne: …” pod ceną).
- Sprawdzenie kwestii JDG przed pierwszą płatną lekcją.
- Matura rozszerzona dopiero po samodzielnym rozwiązaniu dwóch ostatnich arkuszy CKE.
- Autentyczna opinia rodzica po pierwszych uczniach matematyki.
- Opcjonalny licznik bez cookies wyłącznie za zgodą Mateusza.

## Jak piszemy (6 grudnia 2026)

Sprawdzone na prawdziwych ogłoszeniach korepetytorów (e-korepetycje.net, OLX) i dwóch świeżych czytelnikach: „mamie szóstoklasisty spod Wschowy” i polskim redaktorze.

- Pierwsza osoba, bez zwracania się do czytelnika na „Ty”: „Prowadzę…”, „Dojeżdżam…”, „proszę o SMS”. Strona jest dla rodziców, często starszych; „Ty” brzmi poufale, „Państwo” w każdym zdaniu urzędowo.
- Zwykłe zdania zamiast „Etykieta. Treść” i „X: Y” (brzmią jak instrukcja albo tekst z AI).
- Bez kalk: „indywidualnie”, nie „jeden na jeden”; „wystawili opinie”, nie „zostawili”; „na e-korepetycje.net”.
- Bez frazesów: „bez stresu i na luzie”, „profesjonalnie”, „skuteczne przygotowanie”.
- Konkret zamiast przymiotników: paski papieru, zdjęcie notatek po lekcji.
- Uczciwie o braku opinii z matematyki: „dopiero zbieram opinie”. Po pierwszych lekcjach poprosić rodzica o 1–2 zdania.
- Każdą większą zmianę tekstu dać do przeczytania świeżemu czytelnikowi w roli rodzica i zapytać: co brzmi nienaturalnie, czego brakuje, czy napisałbyś SMS.

Pytania rodzica, na które strona jeszcze nie odpowiada (do uzupełnienia przez Mateusza, nie zmyślać): czy uczył już matematyki dzieci z podstawówki, stałe wolne terminy (popołudnia, soboty), czy da się chodzić co tydzień o stałej porze.
