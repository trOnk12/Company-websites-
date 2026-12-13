#!/usr/bin/env python3
"""Sprawdza, czy strona HTML trzyma się marki (brand.json) i nie dopisuje niczego spoza faktów.

Użycie:
  python3 check_site.py brand.json strona.html
Kod wyjścia: 0 = zgodna, 2 = niezgodna.
"""
import json, re, sys, os
from html.parser import HTMLParser
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from check_brand import LISTS, find_phrases, norm, delta_e

GENERIC_FONTS = {"serif", "sans-serif", "monospace", "system-ui", "georgia", "-apple-system", "segoe ui", "ui-monospace", "inherit"}
NEUTRAL = ["#ffffff", "#fff", "#000", "#000000", "#fff3c4", "#3a2c00", "#e2cf7a"]  # biel, czerń, pasek „wersja robocza”

class Text(HTMLParser):
    def __init__(self):
        super().__init__(); self.skip = 0; self.todo = 0; self.depth = 0; self.pub = []; self.todo_txt = []; self.css = []
        self.in_style = False
    def handle_starttag(self, t, a):
        a = dict(a)
        if t in ("style", "script"):
            self.in_style = t == "style"; self.skip += 1
        if t == "div":
            self.depth += 1
            if "todo" in (a.get("class") or "").split():
                self.todo = self.depth
        for k, v in a.items():
            if k == "style" and v:
                self.css.append(v)
    def handle_endtag(self, t):
        if t in ("style", "script"):
            self.skip -= 1; self.in_style = False
        if t == "div":
            if self.todo == self.depth:
                self.todo = 0
            self.depth -= 1
    def handle_data(self, d):
        if self.skip:
            if self.in_style:
                self.css.append(d)
            return
        (self.todo_txt if self.todo else self.pub).append(d)

def main():
    if len(sys.argv) < 3:
        print(__doc__); sys.exit(2)
    b = json.load(open(sys.argv[1], encoding="utf-8"))
    page = open(sys.argv[2], encoding="utf-8").read()
    p = Text(); p.feed(page)
    text = re.sub(r"\s+", " ", " ".join(p.pub))
    css = re.sub(r"url\(data:[^)]*\)", "", " ".join(p.css))
    facts = b.get("fakty", [])
    fact_text = norm(" ".join(f.get("tresc", "") + " " + " ".join(f.get("konkrety", [])) for f in facts))
    fact_nums = set(re.findall(r"\d+(?:[.,]\d+)?", fact_text))
    R = []

    # S1 fonty
    brand_fonts = {norm(f.get("nazwa", "")) for f in b.get("fonty", [])}
    used = set()
    for decl in re.findall(r"font(?:-family)?\s*:\s*([^;}]+)", css):
        for fam in decl.split(","):
            fam = fam.strip().strip("'\"")
            fam = re.sub(r"^(?:\d+\s+)?(?:[\d.]+px(?:/[\d.]+)?\s+)?", "", fam).strip().strip("'\"")
            if fam:
                used.add(norm(fam))
    extra = sorted(f for f in used - brand_fonts - GENERIC_FONTS if not re.match(r"^[\d.]+(px|em|rem)?$", f))
    R.append(("S1", "Tylko fonty marki", not extra, f"spoza marki: {extra}" if extra else f"użyte: {sorted(used & brand_fonts)}"))

    # S2 kolory
    pal = [c.get("hex") for c in b.get("kolory", []) if c.get("hex")] + NEUTRAL
    bad = []
    for h in set(re.findall(r"#[0-9a-fA-F]{6}\b|#[0-9a-fA-F]{3}\b", css)):
        if min(delta_e(h, q) for q in pal) > 2:
            bad.append(h)
    R.append(("S2", "Tylko kolory marki", not bad, f"spoza palety: {bad}" if bad else f"{len(pal) - len(NEUTRAL)} kolorów marki"))

    # S3 nagłówki i hasło na stronie
    need = [b.get("haslo", {}).get("tekst", "")] + [n.get("tekst", "") for n in b.get("naglowki", [])] + [n["opis"] for n in b.get("naglowki", []) if n.get("opis")]
    missing = [t for t in need if t and norm(t) not in norm(text)]
    R.append(("S3", "Hasło, nagłówki i opisy z marki są na stronie", not missing, f"brakuje: {missing}" if missing else f"{len(need)} z {len(need)}"))

    # S4 frazesy
    hits = find_phrases(text, LISTS["frazesy_zakazane"])
    R.append(("S4", "Zero frazesów w treści strony", not hits, f"frazesy: {hits}" if hits else "brak"))

    # S5 liczby i twierdzenia bez pokrycia (telefon pomijamy)
    t2 = re.sub(r"\+?\d[\d ]{7,}\d", " ", text)
    nums = sorted({n for n in re.findall(r"\d+(?:[.,]\d+)?", norm(t2)) if n not in fact_nums})
    claims = [c for c in find_phrases(text, LISTS["twierdzenia_wymagajace_dowodu"]) if norm(c).strip() not in fact_text]
    R.append(("S5", "Żadnych liczb ani twierdzeń spoza faktów", not nums and not claims,
              f"liczby: {nums}, twierdzenia: {claims}" if (nums or claims) else "wszystkie liczby są w faktach"))

    # S6 dowody do zebrania nie udają gotowych
    leaked = [d["tresc"] for d in b.get("dowody_na_stronie", []) if d.get("status") != "mamy" and norm(d["tresc"])[:40] in norm(text)]
    R.append(("S6", "Brakujące dowody nie są pokazane jako gotowe", not leaked, f"na stronie: {leaked}" if leaked else
              f"{len([d for d in b.get('dowody_na_stronie', []) if d.get('status') != 'mamy'])} czeka w pasku „do zrobienia”"))

    ok = all(r[2] for r in R)
    print(f"# Kontrola strony: {b.get('firma', {}).get('nazwa')}\n\n**{'ZGODNA Z MARKĄ' if ok else 'NIEZGODNA'}**\n")
    for i, n, o, d in R:
        print(f"- {i} {n}: {'OK' if o else 'NIE'} ({d})")
    sys.exit(0 if ok else 2)

if __name__ == "__main__":
    main()
