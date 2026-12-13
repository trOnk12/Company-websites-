# Marka z dowodami

Skill i wyniki testów usługi „Marka i strona z dowodami” (`/automatyzacja/marka/`). Folder zaczyna się od `_`, więc
GitHub Pages go nie publikuje.

## Zasada

Każda decyzja o marce (hasło, nagłówek, kolor, font, znak rozpoznawczy) wskazuje fakt o firmie. Skrypt sprawdza,
czy wynik nie jest generyczny, zanim zobaczy go klient.

## Zawartość

- `skill/`: skill do Claude (`SKILL.md`, wywiad, skan konkurencji w Chrome, przykłady).
  - `scripts/check_brand.py`: 10 kryteriów marki (ślad dowodów, test podmiany nazwy, frazesy, fonty i kolory
    domyślne dla AI, klisze branży, kontrast WCAG, odległość od konkurencji ΔE ≥ 20, zmyślone liczby i twierdzenia,
    słowa klientów, znak rozpoznawczy). `--korpus` wykrywa, że AI daje tę samą markę różnym klientom.
  - `scripts/render_board.py`: plansza marki (każda decyzja obok faktu i wynik kontroli).
  - `scripts/render_site.py` + `scripts/check_site.py`: strona z marki i 6 kontroli strony.
- `wyniki/`: test A/B z 13.12.2026.
  - `brief-*.json`: fakty i prawdziwy skan konkurencji (e-korepetycje.net, Superprof, Booksy Wschowa, salon
    Gorynia w Lesznie). Salon „Aurora” jest fikcyjny.
  - `gen-*.json`: surowe odpowiedzi modelu (AI by Zapier, `advanced/auto`). `-baseline` = zwykłe polecenie,
    `-skill` = instrukcje skilla, `-r2` = druga runda po raporcie.
  - `mateusz-*.json`, `aurora-*.json`: brief + odpowiedź, wejście dla skryptu kontrolnego.

## Wyniki

| Firma | Zwykłe polecenie | Ze skillem |
|---|---|---|
| Mateusz Pachulski – matematyka i AI (prawdziwe fakty) | 30/100, odrzucona | 100/100 po 2 rundach |
| Studio Włosów Aurora (fikcyjne) | 90/100, odrzucona | 100/100 po 2 rundach |

Odtworzenie: `python3 _marka/skill/scripts/check_brand.py _marka/wyniki/mateusz-baseline.json --korpus _marka/wyniki`.

Ograniczenia: 2 firmy i jeden model, więc to pokaz metody, nie badanie. Skrypt wyłapuje generyczność i zmyślenia
z listy słów; nie ocenia, czy marka się podoba. W trakcie testu skrypt miał dwie dziury (nie łapał „dyplomu
inżynierskiego” ani przesady „9 wdrożonych automatyzacji”); obie są załatane i opisane w historii commitów.

## Lejek klientów

Automat `_automatyzacja/workflows/10-wywiad-fakty-marki` zamienia mail z wywiadem w fakty i kartę w Notion
(„Klienci – marka i strona (lejek)”). Księga marki i opis usługi są w Notion pod stroną „Kierunek: Mateusz
Pachulski – matematyka i AI”.
