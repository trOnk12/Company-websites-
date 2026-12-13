# Automatyzacje: działające flow i materiały demo

Prawdziwe automatyzacje zbudowane jako Zapier workflows (TypeScript, `@zapier/zapier-durable`), plus materiały do sekcji oferty na `/automatyzacja/`. Ten folder nie jest publikowany na stronie (podkreślnik na początku nazwy).

## Flow

| Flow | Poziom | Start | Co robi | Test (13.12.2026) |
|---|---|---|---|---|
| [`01-zapytanie-do-notion`](workflows/01-zapytanie-do-notion/workflow.ts) | Podstawy | Gmail: nowy mail w skrzynce z „zapytanie”, „wycena”, „rezerwacja” lub „współpraca” w temacie | Tworzy kartę klientki w Notion (pod stroną „Klienci – zapytania (demo automatyzacji)”): nadawca, e-mail, data, treść, link do maila, zadanie „odpisać w 24 h” | Zaliczony: testowe zapytanie „Anna Testowa” utworzyło stronę w Notion |
| [`02-przypomnienie-o-wizycie`](workflows/02-przypomnienie-o-wizycie/workflow.ts) | Podstawy | Google Calendar: 1 dzień przed wydarzeniem z „Wizyta” w tytule | Wysyła gościom mail z przypomnieniem (termin, miejsce, opis). Właściciel kalendarza nie dostaje kopii, wydarzenia bez gości są pomijane | Zaliczony: testowa wizyta wysłała mail na `m.pachulski94+klient@gmail.com` |

| [`03-zapytanie-ai-szkic-odpowiedzi`](workflows/03-zapytanie-ai-szkic-odpowiedzi/workflow.ts) | Średni (AI) | Gmail: ten sam filtr zapytań co 01 | AI by Zapier wyciąga imię, usługę, termin i braki, a potem zapisuje w Gmailu **szkic** odpowiedzi w tym samym wątku. Nic nie jest wysyłane | Zaliczony: zapytanie „Kasia z salonu Bella” dało poprawne pola i szkic w Gmailu |
| [`04-poranny-brief`](workflows/04-poranny-brief/workflow.ts) | Średni (AI) | Harmonogram: dni robocze 7:30 (czas Warszawy) | Dzisiejsze spotkania + nieprzeczytane maile z doby → AI pisze plan dnia → mail do właściciela. Do AI trafiają tylko tytuły i nadawcy, bez treści maili | Zaliczony: 5 spotkań, 15 maili, plan dnia wysłany na własną skrzynkę |
| [`05-rezerwacja-calendly-system`](workflows/05-rezerwacja-calendly-system/workflow.ts) | Zaawansowany | Calendly: nowa rezerwacja | Karta w Notion, zapis do grupy MailerLite **tylko przy zgodzie z formularza**, AI pisze mail „jak się przygotować”, Gmail wysyła go klientowi | Zaliczony po poprawce (pierwszy test wykrył błąd: data liczona poza krokiem) |
| [`06-opinia-google-ai-odpowiedz`](workflows/06-opinia-google-ai-odpowiedz/workflow.ts) | Średni (AI) | Wizytówka Google: nowa opinia | AI pisze publiczną odpowiedź i ocenia, czy sprawa jest pilna; właściciel dostaje mail z opinią i odpowiedzią do wklejenia | Zaliczony po poprawce (pierwszy test: notatka dla właściciela trafiła do publicznej odpowiedzi) |
| [`07-kalendarz-tresci-ai`](workflows/07-kalendarz-tresci-ai/workflow.ts) | Średni (AI) | Notion: nowy pomysł w bazie „Kalendarz treści” | AI dopisuje opis posta, hashtagi i 3 haczyki; status „Do akceptacji”. Nie nadpisuje opisu napisanego ręcznie | Zaliczony: pomysł „Metamorfoza: bob przed świętami” dostał opis, 10 hashtagów i 3 haczyki w Notion |
| [`08-po-wizycie-prosba-o-opinie`](workflows/08-po-wizycie-prosba-o-opinie/workflow.ts) | Podstawy | Google Calendar: koniec wydarzenia z „Wizyta” | Goście dostają podziękowanie z prośbą o opinię w Google (link do uzupełnienia w `REVIEW_LINK`) | Zaliczony: mail na adres +klient |
| [`09-raport-tygodniowy`](workflows/09-raport-tygodniowy/workflow.ts) | Zaawansowany | Harmonogram: poniedziałek 8:00 | Spotkania (zeszły i ten tydzień), statusy w kalendarzu treści, liczba zapisanych w MailerLite → 3 wnioski AI → mail. Liczby liczy kod, nie AI | Zaliczony po poprawce: próbne zapytanie pokazało, że Notion zwraca status jako obiekt, nie tekst |
| [`10-wywiad-fakty-marki`](workflows/10-wywiad-fakty-marki/workflow.ts) | Zaawansowany (AI + Notion) | Gmail: mail na `m.pachulski94+wywiad@gmail.com` | Odpowiedzi z wywiadu (12 pytań) albo notatki z rozmowy → AI wyciąga fakty w formacie skilla `marka-z-dowodami` (bez dopisywania), słowa klientów, konkurencję i pytania o braki → karta w Notion „Klienci – marka i strona (lejek)” z briefem JSON → mail do właściciela. Nic nie idzie do klienta | Zaliczony po poprawce (pierwszy test: blok kodu w Notion ma limit 2000 znaków, brief dzielony na części). Na żywo: mail „klient zero” → 18 faktów, 9 pytań, karta w ok. 2 min |
| [`11-pomiar-efektu`](workflows/11-pomiar-efektu/workflow.ts) | Zaawansowany (dowody) | Harmonogram: poniedziałek 7:00 | Ostatnie 7 dni: zapytania od firm, maile o korepetycjach, mediana czasu 1. odpowiedzi, wątki bez odpowiedzi (Gmail API), opinie i średnia (API wizytówki Google), wizyty i lekcje (Kalendarz) → wiersz w Notion „Pomiary efektu”. Liczy kod, nie AI; błąd źródła trafia do „Uwagi” | Zaliczony: pierwszy pomiar 2026-W50 (same zera, sprawdzone niezależnie tym samym zapytaniem w Gmailu) |
| [`12-notatka-na-posty`](workflows/12-notatka-na-posty/workflow.ts) | Średni (AI + Notion) | Gmail: mail na `m.pachulski94+tresci@gmail.com` | Jedna krótka notatka (np. z telefonu po wizycie) → AI pisze post na Facebooka, opis na Instagram z hashtagami i 3 haczykami oraz wpis na wizytówkę Google, tylko z faktów z notatki → 3 wiersze w „Kalendarzu treści” (status „Do akceptacji”, daty: jutro, pojutrze, za 3 dni) + lista „do sprawdzenia” (zgoda na zdjęcia) → mail do właściciela. Nic nie jest publikowane | Zaliczony 14.12: notatka „metamorfoza bob” → 3 wiersze w Notion, bez dopisanych faktów, AI samo wskazało sprawdzenie zgody na wizerunek |

Stan 14.12.2026: wszystkie 12 włączone. Testy na żywo (prawdziwe zdarzenia, nie próbne dane): 02 (wydarzenie w kalendarzu → przypomnienie), 05 (rezerwacja w Calendly przez API → karta, mail z AI; bez zgody na newsletter, więc bez MailerLite), 07 (nowy pomysł w Notion → opis AI w ok. 1 min). 02 przeszedł test na żywo (prawdziwe wydarzenie w kalendarzu → mail z przypomnieniem), potem dostał polski format daty („poniedziałek, 14 grudnia 12:15”). Wszystkie workflow są prywatne na koncie Zapier. Edytor:

- 01: https://zapier.com/workflow/01a26ef2-d855-77bd-bbee-171a77356579
- 02: https://zapier.com/workflow/01a26ef2-e048-7a1e-badd-8dae7aa6b806
- 03: https://zapier.com/workflow/01a26ef8-4efb-759a-af82-b36e8922113f
- 04: https://zapier.com/workflow/01a26ef8-53c3-7a1e-b026-bcb3af3b1f1f
- 05: https://zapier.com/workflow/01a26f1f-1047-757e-8aeb-b30faac17937
- 06: https://zapier.com/workflow/01a26f1f-14ab-7bef-8c0f-a9061d064bcb
- 07: https://zapier.com/workflow/01a26f2b-1767-7bfb-b790-dcec5872d404
- 08: https://zapier.com/workflow/01a26f2b-1d8e-72a4-9d51-8888feab6ca9
- 09: https://zapier.com/workflow/01a26f2b-2276-7323-b3a0-058646f80d7e
- 10: https://zapier.com/workflow/01a27050-6803-7f40-9aab-53ddfc9b556d
- 11: https://zapier.com/workflow/01a2708f-e659-7983-a3fa-920d4cde8551
- 12: https://zapier.com/workflow/01a271a9-e208-7207-be49-d532682c898b

01 i 03 reagują na ten sam mail. Na produkcji warto włączyć jeden z nich albo połączyć je w jeden flow (karta w Notion + szkic odpowiedzi).

Połączenia (Gmail, Google Calendar, Notion) są podpięte w Zapierze przez aliasy `gmail_main`, `calendar_main` i `notion_main`; AI by Zapier używa modelu zarządzanego przez Zapier. W kodzie nie ma tokenów.

## Media

- `media/automatyzacja-demo.gif` (800 px, pętla 12 s) i `media/automatyzacja-demo.mp4` (1200×676): animacja zaawansowanego przepływu „System treści na autopilocie”. To schemat koncepcji, nie nagranie działającego systemu.
- `media/render-demo.py`: skrypt, który rysuje animację (cairo + ffmpeg). `python3 render-demo.py` renderuje MP4, `python3 render-demo.py 4.0` zapisuje klatkę z 4. sekundy.

## Szkic sekcji

`sekcja-automatyzacje-szkic.html` to szkic sekcji „Automatyzacje” (trzy poziomy, przykład, pakiety, proces). Jest samodzielną stroną z własnym stylem i fontami z Google, więc **nie** spełnia zasad strony (CSP `self`, komponenty z `DESIGN-SYSTEM.md`). Przed dodaniem do `/automatyzacja/` treść trzeba przenieść na istniejące komponenty.
