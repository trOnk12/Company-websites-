# Automatyzacje: działające flow i materiały demo

Prawdziwe automatyzacje zbudowane jako Zapier workflows (TypeScript, `@zapier/zapier-durable`), plus materiały do sekcji oferty na `/automatyzacja/`. Ten folder nie jest publikowany na stronie (podkreślnik na początku nazwy).

## Flow

| Flow | Poziom | Start | Co robi | Test (13.12.2026) |
|---|---|---|---|---|
| [`01-zapytanie-do-notion`](workflows/01-zapytanie-do-notion/workflow.ts) | Podstawy | Gmail: nowy mail w skrzynce z „zapytanie”, „wycena”, „rezerwacja” lub „współpraca” w temacie | Tworzy kartę klientki w Notion (pod stroną „Klienci – zapytania (demo automatyzacji)”): nadawca, e-mail, data, treść, link do maila, zadanie „odpisać w 24 h” | Zaliczony: testowe zapytanie „Anna Testowa” utworzyło stronę w Notion |
| [`02-przypomnienie-o-wizycie`](workflows/02-przypomnienie-o-wizycie/workflow.ts) | Podstawy | Google Calendar: 1 dzień przed wydarzeniem z „Wizyta” w tytule | Wysyła gościom mail z przypomnieniem (termin, miejsce, opis). Właściciel kalendarza nie dostaje kopii, wydarzenia bez gości są pomijane | Zaliczony: testowa wizyta wysłała mail na `m.pachulski94+klient@gmail.com` |

Oba workflow są prywatne na koncie Zapier i na razie **nie są opublikowane** (czekają na zgodę na włączenie). Edytor:

- https://zapier.com/workflow/01a26ef2-d855-77bd-bbee-171a77356579
- https://zapier.com/workflow/01a26ef2-e048-7a1e-badd-8dae7aa6b806

Połączenia (Gmail, Google Calendar, Notion) są podpięte w Zapierze przez aliasy `gmail_main` i `notion_main`; w kodzie nie ma tokenów.

## Media

- `media/automatyzacja-demo.gif` (800 px, pętla 12 s) i `media/automatyzacja-demo.mp4` (1200×676): animacja zaawansowanego przepływu „System treści na autopilocie”. To schemat koncepcji, nie nagranie działającego systemu.
- `media/render-demo.py`: skrypt, który rysuje animację (cairo + ffmpeg). `python3 render-demo.py` renderuje MP4, `python3 render-demo.py 4.0` zapisuje klatkę z 4. sekundy.

## Szkic sekcji

`sekcja-automatyzacje-szkic.html` to szkic sekcji „Automatyzacje” (trzy poziomy, przykład, pakiety, proces). Jest samodzielną stroną z własnym stylem i fontami z Google, więc **nie** spełnia zasad strony (CSP `self`, komponenty z `DESIGN-SYSTEM.md`). Przed dodaniem do `/automatyzacja/` treść trzeba przenieść na istniejące komponenty.
