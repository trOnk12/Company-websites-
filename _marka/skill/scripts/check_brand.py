#!/usr/bin/env python3
"""Sprawdza markę (brand.json) pod kątem generyczności. Bez zależności.

Użycie:
  python3 check_brand.py brand.json [--korpus katalog_z_innymi_brand.json] [--json]

Wynik: raport z kryteriami K1-K10, wynik 0-100 i werdykt:
  PRZYJĘTA      - żadne twarde kryterium nie padło, wynik >= 80
  DO POPRAWY    - żadne twarde nie padło, ale wynik < 80
  ODRZUCONA     - padło przynajmniej jedno twarde kryterium
Kod wyjścia: 0 = PRZYJĘTA, 1 = DO POPRAWY, 2 = ODRZUCONA.
"""
import json, math, re, sys, os, glob, unicodedata

HERE = os.path.dirname(os.path.abspath(__file__))
LISTS = json.load(open(os.path.join(HERE, "generic_lists.json"), encoding="utf-8"))

# ---------- kolory ----------
def hex_rgb(h):
    h = h.strip().lstrip("#")
    if len(h) == 3:
        h = "".join(c * 2 for c in h)
    return tuple(int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))

def _lin(c):
    return c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4

def luminance(h):
    r, g, b = (_lin(c) for c in hex_rgb(h))
    return 0.2126 * r + 0.7152 * g + 0.0722 * b

def contrast(a, b):
    la, lb = sorted((luminance(a), luminance(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)

def lab(h):
    r, g, b = (_lin(c) for c in hex_rgb(h))
    x = (r * 0.4124 + g * 0.3576 + b * 0.1805) / 0.95047
    y = (r * 0.2126 + g * 0.7152 + b * 0.0722)
    z = (r * 0.0193 + g * 0.1192 + b * 0.9505) / 1.08883
    f = lambda t: t ** (1 / 3) if t > 0.008856 else 7.787 * t + 16 / 116
    fx, fy, fz = f(x), f(y), f(z)
    return 116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz)

def delta_e(a, b):
    return math.dist(lab(a), lab(b))

def hsl(h):
    r, g, b = hex_rgb(h)
    mx, mn = max(r, g, b), min(r, g, b)
    l = (mx + mn) / 2
    if mx == mn:
        return 0, 0, l
    d = mx - mn
    s = d / (2 - mx - mn) if l > 0.5 else d / (mx + mn)
    if mx == r:
        hh = (g - b) / d + (6 if g < b else 0)
    elif mx == g:
        hh = (b - r) / d + 2
    else:
        hh = (r - g) / d + 4
    return hh * 60, s, l

# ---------- tekst ----------
def norm(s):
    return unicodedata.normalize("NFC", (s or "").lower())

def stem(w):
    w = norm(w)
    return w[:max(4, min(len(w), 5))] if len(w) > 5 else w

def find_phrases(text, phrases):
    t = norm(text)
    hits = []
    for p in phrases:
        if re.search(r"(?<![\wąćęłńóśźż])" + re.escape(norm(p)), t):
            hits.append(p)
    return hits

def has_concrete(text, concrete_stems):
    t = norm(text)
    if re.search(r"\d", t):
        return "liczba"
    for c in concrete_stems:
        if c and re.search(r"(?<![\wąćęłńóśźż])" + re.escape(c), t):
            return c
    return None

# ---------- główna logika ----------
def collect_texts(b):
    out = []
    for key in ("pozycjonowanie", "haslo"):
        if isinstance(b.get(key), dict):
            out.append((key, b[key].get("tekst", "")))
    for i, n in enumerate(b.get("naglowki", [])):
        out.append((f"naglowki[{i}]", n.get("tekst", "")))
        if n.get("opis"):
            out.append((f"naglowki[{i}].opis", n["opis"]))
    for k in ("jest", "nie_jest"):
        for i, w in enumerate(b.get("ton", {}).get(k, [])):
            if k == "jest":
                out.append((f"ton.jest[{i}]", w))
    for i, c in enumerate(b.get("kolory", [])):
        out.append((f"kolory[{i}].dlaczego", c.get("dlaczego", "")))
    for i, f in enumerate(b.get("fonty", [])):
        out.append((f"fonty[{i}].dlaczego", f.get("dlaczego", "")))
    if isinstance(b.get("motyw"), dict):
        out.append(("motyw", b["motyw"].get("opis", "")))
    for i, d in enumerate(b.get("dowody_na_stronie", [])):
        out.append((f"dowody_na_stronie[{i}]", d.get("tresc", "")))
    return out

def decisions(b):
    """Wszystkie decyzje, które muszą wskazywać fakty."""
    out = []
    for key in ("pozycjonowanie", "haslo", "ton", "motyw", "zdjecia"):
        if isinstance(b.get(key), dict):
            out.append((key, b[key]))
    for i, n in enumerate(b.get("naglowki", [])):
        out.append((f"naglowki[{i}]", n))
    for i, c in enumerate(b.get("kolory", [])):
        out.append((f"kolory[{i}] {c.get('rola')}", c))
    for i, f in enumerate(b.get("fonty", [])):
        out.append((f"fonty[{i}] {f.get('rola')}", f))
    return out

def check(b, korpus=()):
    R = []  # (id, nazwa, waga, twarde, ok(bool), szczegoly[list], ostrzezenia[list])
    facts = {f["id"]: f for f in b.get("fakty", [])}
    concrete = set()
    for f in facts.values():
        for c in f.get("konkrety", []):
            for w in re.findall(r"[\wąćęłńóśźż]+", c, re.I):
                if len(w) >= 3:
                    concrete.add(stem(w))
    firm = b.get("firma", {})
    branza = norm(firm.get("branza", ""))
    generic_stems = {stem(w) for w in re.findall(r"[\wąćęłńóśźż]+", branza) if len(w) >= 3}
    generic_stems |= {stem(w) for w in ("krok", "kroku", "online", "lekcja", "salon", "klient", "firma")}
    concrete -= generic_stems
    fact_text = norm(" ".join(f.get("tresc", "") + " " + " ".join(f.get("konkrety", [])) for f in facts.values()))
    fact_numbers = set(re.findall(r"\d+(?:[.,]\d+)?", fact_text))

    # K1 ślad dowodów
    bad, used = [], set()
    for name, d in decisions(b):
        ids = d.get("dowod") or []
        missing = [i for i in ids if i not in facts]
        if not ids:
            bad.append(f"{name}: brak dowodu")
        elif missing:
            bad.append(f"{name}: nieistniejące fakty {missing}")
        used.update(i for i in ids if i in facts)
    unused = sorted(set(facts) - used)
    det = bad or [f"{len(decisions(b))} decyzji, każda wskazuje fakt"]
    warn = [f"fakty niewykorzystane: {', '.join(unused)}"] if unused else []
    if len(facts) < 6:
        bad.append(f"za mało faktów: {len(facts)} (minimum 6)")
        det = bad
    R.append(("K1", "Każda decyzja ma dowód (fakt o firmie)", 10, True, not bad, det, warn))

    # K2 test podmiany: konkret w kluczowych tekstach
    det, fails = [], 0
    key_texts = []
    if isinstance(b.get("haslo"), dict):
        key_texts.append(("hasło", b["haslo"].get("tekst", ""), True))
    if isinstance(b.get("pozycjonowanie"), dict):
        key_texts.append(("pozycjonowanie", b["pozycjonowanie"].get("tekst", ""), True))
    heads = b.get("naglowki", [])
    head_ok = 0
    for i, n in enumerate(heads):
        c = has_concrete(n.get("tekst", ""), concrete)
        head_ok += bool(c)
        det.append(f"nagłówek {i+1}: {'konkret: ' + c if c else 'PASUJE DO KAŻDEJ FIRMY'} - „{n.get('tekst','')}”")
    for name, t, must in key_texts:
        c = has_concrete(t, concrete)
        if not c:
            fails += 1
        det.insert(0, f"{name}: {'konkret: ' + c if c else 'PASUJE DO KAŻDEJ FIRMY'} - „{t}”")
    need = max(2, math.ceil(len(heads) * 2 / 3)) if heads else 3
    if head_ok < need:
        fails += 1
        det.append(f"nagłówki z konkretem: {head_ok}/{len(heads)} (wymagane {need})")
    R.append(("K2", "Test podmiany nazwy: teksty zawierają konkret tej firmy", 15, True, fails == 0, det, []))

    # K3 frazesy
    hits, susp = [], []
    for where, t in collect_texts(b):
        for p in find_phrases(t, LISTS["frazesy_zakazane"]):
            hits.append(f"{where}: „{p}”")
        for p in find_phrases(t, LISTS["frazesy_podejrzane"]):
            susp.append(f"{where}: „{p}” (dopuszczalne tylko z liczbą lub dowodem obok)")
    R.append(("K3", "Zero frazesów", 15, True, not hits, hits or ["brak zakazanych frazesów"], susp))

    # K4 fonty
    fonts = {f.get("rola"): f.get("nazwa", "") for f in b.get("fonty", [])}
    disp = fonts.get("naglowki") or ""
    body = fonts.get("tekst") or ""
    det, warn, ok = [f"nagłówki: {disp or '-'}, tekst: {body or '-'}"], [], True
    dl = [norm(x) for x in LISTS["fonty_domyslne"]]
    sl = [norm(x) for x in LISTS["fonty_klisze_ai"]]
    if not disp:
        ok = False; det.append("brak fontu nagłówków")
    elif norm(disp) in dl:
        ok = False; det.append(f"font nagłówków „{disp}” to domyślny font AI/szablonów")
    elif norm(disp) in sl:
        warn.append(f"„{disp}” to modny wybór AI w 2025-26 - zostaw tylko, jeśli dowód jest mocny")
    if norm(body) in dl:
        warn.append(f"font tekstu „{body}” jest domyślny (dopuszczalne dla czytelności, ale nie wyróżnia)")
    for k in korpus:
        kd = {f.get("rola"): f.get("nazwa", "") for f in k["b"].get("fonty", [])}.get("naglowki")
        if kd and norm(kd) == norm(disp):
            warn.append(f"ten sam font nagłówków co marka „{k['nazwa']}” - AI powtarza się między klientami")
    R.append(("K4", "Typografia nie jest domyślna", 10, True, ok, det, warn))

    # K5 paleta
    cols = {c.get("rola"): c.get("hex") for c in b.get("kolory", []) if c.get("hex")}
    det, warn, ok = [], [], True
    tw = LISTS["kolory_domyslne"]
    for rola in ("glowny", "akcent"):
        h = cols.get(rola)
        if not h:
            if rola == "glowny":
                ok = False; det.append("brak koloru głównego")
            continue
        near = min(((delta_e(h, v), n) for n, v in tw.items()), default=(99, ""))
        if near[0] < 6:
            ok = False; det.append(f"{rola} {h} ≈ {near[1]} (ΔE {near[0]:.1f}) - domyślny kolor frameworka")
        else:
            det.append(f"{rola} {h}: najbliższy domyślny {near[1]} ΔE {near[0]:.1f}")
        hh, s, l = hsl(h)
        if 235 <= hh <= 290 and s > 0.45 and 0.35 < l < 0.75:
            warn.append(f"{rola} {h} to fiolet/indygo - najczęstszy kolor stron generowanych przez AI")
        for bkey, cl in LISTS["klisze_branzowe"].items():
            if bkey in branza:
                for n, v in cl.items():
                    if delta_e(h, v) < 12:
                        warn.append(f"{rola} {h} ≈ klisza branży „{bkey}”: {n} {v}")
    for c in b.get("kolory", []):
        if c.get("rola") in ("glowny", "akcent"):
            why = c.get("dlaczego", "")
            if find_phrases(why, LISTS["psychologia_kolorow"]) and not has_concrete(why, concrete):
                warn.append(f"{c.get('rola')}: uzasadnienie to psychologia kolorów („{find_phrases(why, LISTS['psychologia_kolorow'])[0]}”), a nie prawdziwa rzecz z firmy")
    R.append(("K5", "Paleta nie jest domyślna", 10, True, ok, det, warn))

    # K6 kontrast
    det, ok = [], True
    bg, tx = cols.get("tlo"), cols.get("tekst")
    if bg and tx:
        c = contrast(tx, bg)
        det.append(f"tekst na tle: {c:.2f}:1 (wymagane 4.5)")
        ok = c >= 4.5
        for rola in ("glowny", "akcent"):
            if cols.get(rola):
                c2 = contrast(cols[rola], bg)
                det.append(f"{rola} na tle: {c2:.2f}:1 (przyciski/duże litery: 3.0)")
                if c2 < 3:
                    ok = False
    else:
        ok = False; det.append("brak koloru tła lub tekstu")
    R.append(("K6", "Czytelność (kontrast WCAG)", 10, True, ok, det, []))

    # K7 odległość od konkurencji
    comp = b.get("konkurencja", [])
    det, ok, warn = [], True, []
    if len(comp) < 2:
        ok = False; det.append(f"skan konkurencji: {len(comp)} firm (minimum 2)")
    g = cols.get("glowny")
    for c in comp:
        for v in c.get("kolory", []):
            if g:
                d = delta_e(g, v)
                if d < 20:
                    ok = False; det.append(f"główny {g} za blisko {c.get('nazwa')} {v} (ΔE {d:.1f} < 20)")
        cf = [norm(x) for x in c.get("fonty", [])]
        if disp and norm(disp) in cf:
            ok = False; det.append(f"ten sam font nagłówków co {c.get('nazwa')}")
        for h in c.get("hasla", []):
            for where, t in collect_texts(b):
                if norm(h) and norm(h)[:25] in norm(t):
                    ok = False; det.append(f"{where} powtarza hasło konkurencji {c.get('nazwa')}")
    if ok and comp:
        det.append(f"odróżnia się od {len(comp)} firm (kolor ΔE ≥ 20, inne fonty i hasła)")
    for k in korpus:
        kg = {c.get("rola"): c.get("hex") for c in k["b"].get("kolory", [])}.get("glowny")
        if kg and g and delta_e(g, kg) < 10:
            warn.append(f"główny kolor prawie jak w marce „{k['nazwa']}” (ΔE {delta_e(g, kg):.1f})")
    R.append(("K7", "Odróżnia się od lokalnej konkurencji", 10, True, ok, det, warn))

    # K8 dowody na stronie, bez zmyśleń
    items = b.get("dowody_na_stronie", [])
    det, ok = [], True
    if len(items) < 3:
        ok = False; det.append(f"dowodów na stronie: {len(items)} (minimum 3)")
    for i, d in enumerate(items):
        st = d.get("status")
        if st == "mamy" and not [x for x in d.get("dowod", []) if x in facts]:
            ok = False; det.append(f"dowód {i+1} „{d.get('tresc','')[:50]}” oznaczony jako „mamy”, ale bez faktu - zmyślony?")
        if d.get("typ") == "opinia" and st == "mamy" and not re.search(r"[„\"]", d.get("tresc", "")):
            det.append(f"opinia {i+1} bez dosłownego cytatu klienta")
    public = [(w, t) for w, t in collect_texts(b) if not w.startswith(("kolory", "fonty"))]
    public += [(f"zdjecia[{i}]", z) for i, z in enumerate(b.get("zdjecia", {}).get("zasady", []))]
    for where, t in public:
        for p in find_phrases(t, LISTS["twierdzenia_wymagajace_dowodu"]):
            if norm(p).strip() not in fact_text:
                ok = False; det.append(f"{where}: „{p}” - twierdzenie, którego nie ma w faktach (zmyślone?)")
    for where, t in public:
        for n in re.findall(r"\d+(?:[.,]\d+)?", norm(t)):
            if n not in fact_numbers:
                ok = False; det.append(f"{where}: liczba „{n}” nie występuje w faktach (zmyślona lub zawyżona?)")
    if ok:
        det.append(f"{len(items)} dowodów: {sum(d.get('status')=='mamy' for d in items)} mamy, "
                   f"{sum(d.get('status')=='do_zebrania' for d in items)} do zebrania")
    R.append(("K8", "Dowody na stronie (liczby, opinie, zdjęcia), nic zmyślonego", 10, True, ok, det, []))

    # K9 słowa klientów
    phr = b.get("slowa_klienta", [])
    det, warn = [], []
    alltxt = " ".join(t for _, t in collect_texts(b))
    used_p = [p for p in phr if any(stem(w) in norm(alltxt) for w in re.findall(r"[\wąćęłńóśźż]{5,}", p))]
    ok = len(phr) >= 3
    det.append(f"słowa klientów: {len(phr)}, użyte w tekstach: {len(used_p)}")
    if not used_p:
        warn.append("żadne słowo klienta nie trafiło do haseł - marka mówi językiem firmy, nie klienta")
    R.append(("K9", "Mówi językiem klientów", 5, False, ok, det, warn))

    # K10 znak rozpoznawczy
    m = b.get("motyw", {}) if isinstance(b.get("motyw"), dict) else {}
    opis = m.get("opis", "")
    ok = bool(opis) and bool(m.get("dowod")) and not find_phrases(opis, LISTS["motywy_klisze"])
    det = [f"motyw: {opis or '-'}"]
    if find_phrases(opis, LISTS["motywy_klisze"]):
        det.append("motyw z listy klisz: " + ", ".join(find_phrases(opis, LISTS["motywy_klisze"])))
    R.append(("K10", "Własny znak rozpoznawczy z prawdziwej rzeczy", 5, False, ok, det, []))

    score = sum(w for _, _, w, _, ok, _, _ in R if ok)
    hard_fail = [r[0] for r in R if r[3] and not r[4]]
    verdict = "ODRZUCONA" if hard_fail else ("PRZYJĘTA" if score >= 80 else "DO POPRAWY")
    return {"marka": firm.get("nazwa", "?"), "wynik": score, "werdykt": verdict,
            "padly_twarde": hard_fail,
            "kryteria": [{"id": i, "nazwa": n, "waga": w, "twarde": t, "ok": ok, "szczegoly": d, "ostrzezenia": wr}
                         for i, n, w, t, ok, d, wr in R]}

def report_md(res):
    L = [f"# Kontrola marki: {res['marka']}", "",
         f"**Wynik: {res['wynik']}/100 · {res['werdykt']}**"
         + (f" (padły: {', '.join(res['padly_twarde'])})" if res['padly_twarde'] else ""), ""]
    for k in res["kryteria"]:
        mark = "OK" if k["ok"] else ("NIE (twarde)" if k["twarde"] else "NIE")
        L.append(f"## {k['id']} {k['nazwa']} - {mark} ({k['waga']} pkt)")
        L += [f"- {d}" for d in k["szczegoly"]]
        L += [f"- uwaga: {w}" for w in k["ostrzezenia"]]
        L.append("")
    return "\n".join(L)

def main():
    args = sys.argv[1:]
    if not args:
        print(__doc__); sys.exit(2)
    path = args[0]
    korpus = []
    if "--korpus" in args:
        d = args[args.index("--korpus") + 1]
        for p in glob.glob(os.path.join(d, "*.json")):
            if os.path.abspath(p) != os.path.abspath(path):
                kb = json.load(open(p, encoding="utf-8"))
                if kb.get("firma", {}).get("nazwa") == json.load(open(path, encoding="utf-8")).get("firma", {}).get("nazwa"):
                    continue  # inna wersja tej samej firmy
                korpus.append({"nazwa": kb.get("firma", {}).get("nazwa", os.path.basename(p)), "b": kb})
    b = json.load(open(path, encoding="utf-8"))
    res = check(b, korpus)
    print(json.dumps(res, ensure_ascii=False, indent=1) if "--json" in args else report_md(res))
    sys.exit({"PRZYJĘTA": 0, "DO POPRAWY": 1}.get(res["werdykt"], 2))

if __name__ == "__main__":
    main()
