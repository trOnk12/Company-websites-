#!/usr/bin/env python3
"""Plansza marki z dowodami (HTML). Każda decyzja pokazana razem z faktem, z którego wynika, i wynik kontroli.

Użycie:
  python3 render_board.py plansza.html brand.json [brand2.json ...] [--tytul "Tytuł"]
Kilka plików = kilka plansz na jednej stronie (np. porównanie: zwykły prompt vs skill).
"""
import json, sys, os, html, re
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from check_brand import check, contrast

E = lambda s: html.escape(str(s or ""))

def slug(font):
    return re.sub(r"[^a-z0-9]+", "-", font.lower()).strip("-")

def embed_fonts(fonts):
    """Osadza fonty (latin-ext + latin, 400/700) z pakietów @fontsource pobranych przez npm. Zwraca CSS albo ''."""
    import subprocess, base64, tempfile, glob, tarfile
    cache = os.path.join(tempfile.gettempdir(), "fontsource-cache")
    os.makedirs(cache, exist_ok=True)
    css = []
    for f in fonts:
        s = slug(f)
        d = os.path.join(cache, s)
        if not os.path.isdir(d):
            try:
                r = subprocess.run(["npm", "pack", f"@fontsource/{s}", "--silent"], cwd=cache, capture_output=True, text=True, timeout=60)
                tgz = os.path.join(cache, r.stdout.strip().splitlines()[-1])
                os.makedirs(d); tarfile.open(tgz).extractall(d); os.remove(tgz)
            except Exception:
                continue
        for w in (400, 700):
            for sub, rng in (("latin-ext", "U+0100-02BA,U+02BD-02C5,U+02C7-02CC,U+02CE-02D7,U+02DD-02FF,U+0304,U+0308,U+0329,U+1D00-1DBF,U+1E00-1E9F,U+1EF2-1EFF,U+2020,U+20A0-20AB,U+20AD-20C0,U+2113,U+2C60-2C7F,U+A720-A7FF"),
                             ("latin", "U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD")):
                m = glob.glob(os.path.join(d, "package", "files", f"{s}-{sub}-{w}-normal.woff2"))
                if m:
                    b64 = base64.b64encode(open(m[0], "rb").read()).decode()
                    css.append(f"@font-face{{font-family:'{f}';font-weight:{w};font-display:swap;src:url(data:font/woff2;base64,{b64}) format('woff2');unicode-range:{rng}}}")
    return "\n".join(css)

def font_links(fonts):
    out = []
    for f in sorted(fonts):
        out.append(f'<link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/@fontsource/{slug(f)}/latin-ext.css">')
        out.append(f'<link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/@fontsource/{slug(f)}/latin-ext-700.css">')
    return "\n".join(out)

def ev(ids, facts):
    if not ids:
        return '<span class="ev bad">brak dowodu</span>'
    parts = []
    for i in ids:
        f = facts.get(i)
        parts.append(f'<span class="ev" title="{E(f["tresc"]) if f else "nie ma takiego faktu"}">{E(i)}</span>'
                     if f else f'<span class="ev bad">{E(i)}?</span>')
    return " ".join(parts)

def board(b, label, korpus):
    res = check(b, korpus)
    facts = {f["id"]: f for f in b.get("fakty", [])}
    cols = {c.get("rola"): c for c in b.get("kolory", [])}
    fonts = {f.get("rola"): f for f in b.get("fonty", [])}
    hf = fonts.get("naglowki", {}).get("nazwa", "serif")
    bf = fonts.get("tekst", {}).get("nazwa", "sans-serif")
    bg = cols.get("tlo", {}).get("hex", "#fff"); tx = cols.get("tekst", {}).get("hex", "#111")
    pr = cols.get("glowny", {}).get("hex", "#333"); ac = cols.get("akcent", {}).get("hex", pr)
    vcls = {"PRZYJĘTA": "ok", "DO POPRAWY": "mid"}.get(res["werdykt"], "bad")
    H = []
    H.append(f'<section class="board" style="--bg:{bg};--tx:{tx};--pr:{pr};--ac:{ac};--hf:\'{E(hf)}\';--bf:\'{E(bf)}\'">')
    H.append(f'<div class="meta"><span class="label">{E(label)}</span><span class="verdict {vcls}">{res["wynik"]}/100 · {E(res["werdykt"])}</span></div>')
    # hero
    heads = b.get("naglowki", [])
    H.append('<div class="hero">')
    H.append(f'<p class="kicker">{E(b.get("firma", {}).get("nazwa"))}</p>')
    H.append(f'<h2 class="slogan">{E(b.get("haslo", {}).get("tekst"))}</h2>')
    H.append(f'<p class="pos">{E(b.get("pozycjonowanie", {}).get("tekst"))}</p>')
    H.append(f'<span class="btn">Umów się</span><span class="btn ghost">Zobacz cennik</span>')
    H.append(f'<p class="evline">hasło {ev(b.get("haslo", {}).get("dowod"), facts)} · pozycjonowanie {ev(b.get("pozycjonowanie", {}).get("dowod"), facts)}</p>')
    H.append('</div>')
    # nagłówki
    H.append('<h3>Nagłówki sekcji</h3><ol class="heads">')
    for n in heads:
        H.append(f'<li><span class="h">{E(n.get("tekst"))}</span> {ev(n.get("dowod"), facts)}</li>')
    H.append('</ol>')
    # kolory
    H.append('<h3>Kolory i skąd się wzięły</h3><div class="sw">')
    for c in b.get("kolory", []):
        h = c.get("hex", "#000")
        cr = contrast(h, bg)
        H.append(f'<div class="s"><div class="chip" style="background:{E(h)}"></div><b>{E(c.get("rola"))}</b> <code>{E(h)}</code>'
                 f'<small>kontrast z tłem {cr:.1f}:1</small><p>{E(c.get("dlaczego"))}</p>{ev(c.get("dowod"), facts)}</div>')
    H.append('</div>')
    # fonty
    H.append('<h3>Typografia</h3><div class="fonts">')
    for f in b.get("fonty", []):
        fam = E(f.get("nazwa"))
        H.append(f'<div class="f"><div class="spec" style="font-family:\'{fam}\',serif">Ąę Łódź 280 zł</div><b>{E(f.get("rola"))}: {fam}</b>'
                 f'<p>{E(f.get("dlaczego"))}</p>{ev(f.get("dowod"), facts)}</div>')
    H.append('</div>')
    # motyw, ton, zdjęcia
    m = b.get("motyw", {}); t = b.get("ton", {}); z = b.get("zdjecia", {})
    H.append('<div class="grid3">')
    H.append(f'<div><h3>Znak rozpoznawczy</h3><p>{E(m.get("opis"))}</p>{ev(m.get("dowod"), facts)}</div>')
    H.append(f'<div><h3>Ton</h3><p><b>jest:</b> {E(", ".join(t.get("jest", [])))}</p><p><b>nie jest:</b> {E(", ".join(t.get("nie_jest", [])))}</p>{ev(t.get("dowod"), facts)}</div>')
    H.append('<div><h3>Zdjęcia</h3><ul>' + "".join(f"<li>{E(x)}</li>" for x in z.get("zasady", [])) + f'</ul>{ev(z.get("dowod"), facts)}</div>')
    H.append('</div>')
    # dowody
    H.append('<h3>Dowody na stronie</h3><ul class="proof">')
    for d in b.get("dowody_na_stronie", []):
        st = d.get("status")
        H.append(f'<li class="{E(st)}"><span class="tag">{"mamy" if st == "mamy" else "do zebrania"}</span> {E(d.get("tresc"))} {ev(d.get("dowod"), facts)}</li>')
    H.append('</ul>')
    # kontrola
    H.append('<details class="check" open><summary>Wynik kontroli (skrypt check_brand.py)</summary><table>')
    for k in res["kryteria"]:
        det = "; ".join(k["szczegoly"][:3])
        warn = "".join(f'<div class="w">uwaga: {E(w)}</div>' for w in k["ostrzezenia"][:3])
        H.append(f'<tr class="{"ok" if k["ok"] else "bad"}"><td>{k["id"]}</td><td>{E(k["nazwa"])}{" <i>(twarde)</i>" if k["twarde"] else ""}</td>'
                 f'<td>{"OK" if k["ok"] else "NIE"}</td><td>{E(det)}{warn}</td></tr>')
    H.append('</table></details>')
    # fakty
    H.append('<details class="facts"><summary>Fakty, z których powstała marka</summary><ul>')
    for f in b.get("fakty", []):
        H.append(f'<li><b>{E(f["id"])}</b> {E(f["tresc"])} <small>źródło: {E(f.get("zrodlo"))}</small></li>')
    H.append('</ul></details></section>')
    return "\n".join(H), {hf, bf}

CSS = """
*{box-sizing:border-box}body{margin:0;font:15px/1.55 system-ui,-apple-system,"Segoe UI",sans-serif;background:#ecebe7;color:#1b1b1b}
header.top{max-width:1180px;margin:0 auto;padding:32px 20px 8px}header.top h1{font-size:26px;margin:0 0 6px}header.top p{margin:4px 0;max-width:780px;color:#444}
.pair{max-width:1180px;margin:0 auto;padding:12px 20px 40px;display:grid;grid-template-columns:repeat(auto-fit,minmax(340px,1fr));gap:20px}
.pairtitle{max-width:1180px;margin:20px auto 0;padding:0 20px;font-size:18px}
.board{background:var(--bg);color:var(--tx);border-radius:14px;padding:22px;font-family:var(--bf),system-ui,sans-serif;box-shadow:0 1px 3px rgba(0,0,0,.12)}
.meta{display:flex;justify-content:space-between;align-items:center;font:600 12px system-ui;margin-bottom:14px;gap:8px}
.label{text-transform:uppercase;letter-spacing:.06em;opacity:.7}.verdict{padding:4px 10px;border-radius:99px;color:#fff}
.verdict.ok{background:#1f7a3a}.verdict.mid{background:#a66a00}.verdict.bad{background:#b3261e}
.hero{border-bottom:2px solid var(--pr);padding-bottom:16px;margin-bottom:8px}.kicker{font-weight:700;color:var(--pr);margin:0}
.slogan{font-family:var(--hf),serif;font-size:30px;line-height:1.15;margin:6px 0 10px;color:var(--tx)}.pos{margin:0 0 12px}
.btn{display:inline-block;background:var(--pr);color:#fff;padding:9px 16px;border-radius:6px;font-weight:600;margin:0 8px 8px 0}
.btn.ghost{background:transparent;color:var(--ac);border:2px solid var(--ac)}
h3{font-family:var(--hf),serif;font-size:17px;margin:18px 0 8px;color:var(--pr)}
.heads{padding-left:20px;margin:0}.heads li{margin:6px 0}.heads .h{font-family:var(--hf),serif;font-size:17px}
.sw{display:grid;grid-template-columns:repeat(2,1fr);gap:10px}.s{font-size:13px}.chip{height:46px;border-radius:8px;border:1px solid rgba(0,0,0,.12);margin-bottom:6px}
.s small{display:block;opacity:.7}.s p{margin:4px 0}
.fonts{display:grid;grid-template-columns:1fr 1fr;gap:12px}.spec{font-size:28px;line-height:1.1;margin-bottom:4px}.f p{font-size:13px;margin:4px 0}
.grid3{display:grid;grid-template-columns:1fr;gap:4px;font-size:14px}.grid3 p,.grid3 ul{margin:4px 0}
.proof{list-style:none;padding:0;margin:0;font-size:14px}.proof li{margin:6px 0}.tag{font:600 11px system-ui;padding:2px 7px;border-radius:99px;background:#1f7a3a;color:#fff}
.proof li.do_zebrania .tag{background:#777}
.ev{display:inline-block;font:600 11px/1.6 ui-monospace,monospace;background:rgba(0,0,0,.08);padding:0 6px;border-radius:4px;margin:1px;cursor:help}.ev.bad{background:#b3261e;color:#fff}
.evline{font-size:12px;margin:6px 0 0}
details{margin-top:14px;font:13px/1.45 system-ui;background:rgba(255,255,255,.6);color:#1b1b1b;border-radius:8px;padding:8px 10px}summary{font-weight:700;cursor:pointer}
table{border-collapse:collapse;width:100%;margin-top:6px}td{padding:5px 6px;border-top:1px solid #ddd;vertical-align:top}tr.bad td:nth-child(3){color:#b3261e;font-weight:700}tr.ok td:nth-child(3){color:#1f7a3a;font-weight:700}
.w{color:#8a5a00;font-size:12px}.facts small{opacity:.6}
.notes{max-width:1180px;margin:0 auto 40px;padding:0 20px;color:#333}
"""

def main():
    a = sys.argv[1:]
    if len(a) < 2:
        print(__doc__); sys.exit(2)
    title = "Plansza marki"
    if "--tytul" in a:
        i = a.index("--tytul"); title = a[i + 1]; del a[i:i + 2]
    intro = ""
    if "--wstep" in a:
        i = a.index("--wstep"); intro = open(a[i + 1], encoding="utf-8").read(); del a[i:i + 2]
    out, files = a[0], a[1:]
    brands = [json.load(open(p, encoding="utf-8")) for p in files]
    groups, order, fonts = {}, [], set()
    for p, b in zip(files, brands):
        name = b.get("firma", {}).get("nazwa", "?")
        if name not in groups:
            groups[name] = []; order.append(name)
        label = b.get("_etykieta") or os.path.splitext(os.path.basename(p))[0]
        korpus = [{"nazwa": o.get("firma", {}).get("nazwa"), "b": o} for o in brands if o.get("firma", {}).get("nazwa") != name]
        h, f = board(b, label, korpus); fonts |= f
        groups[name].append(h)
    body = [f'<header class="top"><h1>{E(title)}</h1>{intro}</header>']
    for n in order:
        body.append(f'<h2 class="pairtitle">{E(n)}</h2><div class="pair">' + "\n".join(groups[n]) + "</div>")
    doc = f"""<!DOCTYPE html><html lang="pl"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{E(title)}</title><meta name="claude:search" content="Plansza marki strony www: hasło, nagłówki, kolory, fonty, znak rozpoznawczy i dowody, każda decyzja z oznaczeniem faktu o firmie, z którego wynika, oraz wynikiem automatycznej kontroli generyczności (10 kryteriów). Może pokazywać kilka wersji obok siebie do porównania. Brand board, style guide, identyfikacja wizualna."><style>{embed_fonts(fonts) or ""}</style>{"" if embed_fonts(fonts) else font_links(fonts)}<style>{CSS}</style></head><body>{"".join(body)}</body></html>"""
    open(out, "w", encoding="utf-8").write(doc)
    print(out)

if __name__ == "__main__":
    main()
