---
name: marka-z-dowodami
description: Tworzy markę strony www małej firmy (hasło, nagłówki, ton, kolory, fonty, znak rozpoznawczy, dowody) wyłącznie z faktów o tej firmie i sprawdza ją skryptem pod kątem generyczności. Użyj, gdy Mateusz prosi o markę, identyfikację, wygląd lub teksty strony dla klienta albo dla siebie.
---

# Marka z dowodami

Zasada, z której wynika wszystko: **każda decyzja o marce musi wskazywać fakt o tej konkretnej firmie.** Jeśli decyzja
pasowałaby do dowolnej firmy z tej branży, jest generyczna i wraca do poprawy. Nie oceniasz tego na oko, tylko skryptem
`scripts/check_brand.py`.

## Kroki

### 1. Fakty (bez nich nie zaczynaj)
Zbierz co najmniej 8 faktów, każdy z ID (F1, F2...), źródłem i listą `konkrety` (nazwy własne, liczby, przedmioty,
miejsca). Pytania do klienta: `references/wywiad.md`. Źródła, które nadają się na fakt: rozmowa z właścicielem, jego
stare posty, prawdziwe opinie klientów (dosłownie), cennik, zdjęcia miejsca, wyszukiwane frazy. Twoje przypuszczenie
nie jest faktem. Brakujący fakt zapisz jako pytanie do klienta, nie wymyślaj go.

Zbierz też `slowa_klienta`: zwroty, których klienci naprawdę używają (opinie, wiadomości, frazy z Google).

### 2. Skan konkurencji (min. 2 firmy, prawdziwe strony)
Otwórz strony lub profile (Booksy, Instagram, katalogi), z którymi klient będzie porównywany, i odczytaj kolory, font
nagłówków i hasło. W Chrome użyj skryptu z `references/skan-konkurencji.md`, który zwraca kolory z największą
powierzchnią i fonty. Zapisz to w `konkurencja`. To strefa zakazana: marka ma się od niej różnić.

### 3. Decyzje w `brand.json`
Schemat: `examples/schemat.json`; gotowe przykłady, które przeszły kontrolę: `examples/przyklad-*.json`. Każde pole ma `dowod: ["F2", ...]`.
- **pozycjonowanie**: jedno zdanie „dla kogo, co, czym różni się od konkurencji”. Musi zawierać konkret.
- **haslo** i 3-5 **naglowki** (każdy z krótkim `opis`: 2 zdania do klienta, tylko z faktów przy tym nagłówku): zdaj test podmiany. Wstaw w głowie nazwę konkurenta: jeśli zdanie dalej pasuje, przepisz je.
  Najprościej: liczba, miejsce, nazwa przedmiotu, słowo klienta.
- **ton**: 3 przymiotniki „jest” i 3 „nie jest”, każdy uzasadniony faktem.
- **kolory** (role: glowny, akcent, tlo, tekst): kolor ma pochodzić z prawdziwej rzeczy z faktów (ściana salonu,
  kolor zeszytu, tablica, opakowanie produktu), a nie z „psychologii kolorów”. Unikaj klisz branży i kolorów Tailwinda.
- **fonty** (role: naglowki, tekst): font nagłówków z charakterem uzasadnionym faktem (np. ręczne pismo z kartek
  korepetytora, szyld). Tekst może być neutralny.
- **motyw**: jeden znak rozpoznawczy z prawdziwej rzeczy firmy (kratka z zeszytu, wzór płytek w salonie), nie gradient,
  nie fale, nie ikonka mózgu.
- **zdjecia**: zasady (prawdziwe miejsce, prawdziwe ręce przy pracy), bez stocków.
- **dowody_na_stronie**: min. 3. Status `mamy` tylko wtedy, gdy wskazujesz fakt. Reszta to `do_zebrania` z instrukcją,
  jak to zebrać. Nigdy nie wymyślaj opinii ani liczb.

### 4. Sprawdzenie skryptem (obowiązkowe)
```
python3 scripts/check_brand.py brand.json --korpus <katalog z markami innych klientów>
```
10 kryteriów (K1-K10), 100 pkt. Twarde: ślad dowodów, test podmiany, zero frazesów, fonty, paleta, kontrast WCAG,
odległość od konkurencji (ΔE ≥ 20), dowody bez zmyśleń. `--korpus` wykrywa, że AI powtarza tę samą markę u różnych klientów.
Werdykt `ODRZUCONA` lub `DO POPRAWY`: popraw dokładnie to, co wskazał raport, i uruchom ponownie. Uwagi o kliszach
(font „modny wybór AI”, klisza branży, psychologia kolorów, powtórka z innym klientem) też poprawiaj, chyba że klient sam o to prosił. Maks. 3 rundy; jeśli dalej
pada, brakuje faktów: wróć do kroku 1 i zapytaj klienta.

### 5. Plansza marki dla klienta
```
python3 scripts/render_board.py plansza.html brand.json [inne wersje do porównania...]
```
Plansza pokazuje każdą decyzję razem z faktem, z którego wynika, i wynik kontroli. To jest „konkretny dowód” dla klienta:
widzi, że marka powstała z jego firmy, a nie z szablonu. Opublikuj ją jako artefakt.

### 6. Strona www z marki (gdy klient zaakceptował planszę)
```
python3 scripts/render_site.py brand.json strona.html --kontakt kontakt.json
python3 scripts/check_site.py brand.json strona.html
```
Generator składa stronę tylko z marki: hasło, nagłówki z opisami, dowody ze statusem `mamy`, kontakt
(`{"telefon","email","adres","cta"}`) i znak rozpoznawczy jako wzór CSS (kratka, kafle, cegła, schemat). Dowody
`do_zebrania` trafiają do żółtego paska „Wersja robocza”, nigdy na stronę jako gotowe. Pole `uwaga` w brand.json
pokazuje się nad stroną (np. „firma fikcyjna”). `check_site.py` sprawdza 6 rzeczy: tylko fonty i kolory marki,
wszystkie teksty z marki są na stronie, zero frazesów, żadnych liczb i twierdzeń spoza faktów, brakujące dowody nie
udają gotowych. Każda ręczna poprawka strony = ponowne `check_site.py`. Pasek „Wersja robocza” znika dopiero wtedy,
gdy wszystkie dowody mają status `mamy`.

## Zmiany w skilla
Po każdej zmianie list w `scripts/generic_lists.json` albo skryptów uruchom `python3 -m unittest discover -s tests`.
Testy psują przyjętą markę na 13 sposobów (frazes, font domyślny, kolor Tailwinda, zmyślona liczba, tytuł,
opinia bez faktu, kolor konkurencji itd.) i sprawdzają, że łapie to właściwe kryterium, a stronę z marki psują
wstrzykniętym fontem, kolorem, frazesem i liczbą. Nowa dziura znaleziona w praktyce = nowy test.

## Czego nie robić
- Nie zaczynaj od kolorów ani nastroju. Najpierw fakty.
- Nie poprawiaj raportu, poprawiaj markę. Nie dopisuj faktów pod decyzję po fakcie.
- Nie traktuj wyniku 100/100 jako gwarancji gustu: skrypt łapie generyczność, a ładność oceniasz na planszy z klientem.
