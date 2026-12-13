#!/usr/bin/env python3
"""Strona www (jedna strona, wersja robocza) z zaakceptowanego brand.json.

Użycie:
  python3 render_site.py brand.json strona.html [--kontakt kontakt.json]

Zasady, których pilnuje sam generator:
- tylko kolory i fonty z marki,
- treść sekcji = nagłówki z marki + ich opisy (naglowki[].opis, sprawdzane przez check_brand); bez opisu: same fakty,
- dowody „do_zebrania” NIE trafiają na stronę; trafiają do paska „do zrobienia przed publikacją”,
- znak rozpoznawczy rysowany wzorem CSS dobranym do opisu motywu (kratka, kafle, cegła, schemat).
kontakt.json (opcjonalnie): {"telefon": "...", "email": "...", "adres": "...", "cta": "Umów lekcję"}
"""
import json, sys, os, html, re
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from render_board import embed_fonts, font_links
from check_brand import contrast

E = lambda s: html.escape(str(s or ""))

def motif_css(opis, pr, ac, bg):
    o = (opis or "").lower()
    if re.search(r"kafl|płytk", o):
        return (f"background-color:{pr};background-image:linear-gradient(rgba(255,255,255,.18) 2px,transparent 2px),"
                f"linear-gradient(90deg,rgba(255,255,255,.18) 2px,transparent 2px);background-size:46px 23px", "kafle")
    if re.search(r"cegł", o):
        return (f"background-color:{ac};background-image:linear-gradient(rgba(0,0,0,.22) 2px,transparent 2px),"
                f"linear-gradient(90deg,rgba(0,0,0,.22) 2px,transparent 2px),linear-gradient(90deg,rgba(0,0,0,.22) 2px,transparent 2px);"
                f"background-size:60px 24px,60px 48px,60px 48px;background-position:0 0,0 0,30px 24px", "cegła")
    if re.search(r"kratk|zeszyt|kratow", o):
        return (f"background-color:{bg};background-image:linear-gradient({pr}22 1px,transparent 1px),"
                f"linear-gradient(90deg,{pr}22 1px,transparent 1px);background-size:20px 20px", "kratka")
    if re.search(r"schemat|diagram|obw|ścież|płytk|linie połącz", o):
        return (f"background-color:{pr};background-image:radial-gradient(circle at 10px 10px,{ac} 3px,transparent 4px),"
                f"linear-gradient(90deg,transparent 9px,{ac}66 9px,{ac}66 11px,transparent 11px),"
                f"linear-gradient(transparent 9px,{ac}66 9px,{ac}66 11px,transparent 11px);background-size:80px 80px,80px 80px,160px 80px", "schemat")
    return (f"background-color:{pr}", "brak")

def build(b, kontakt):
    facts = {f["id"]: f for f in b.get("fakty", [])}
    cols = {c.get("rola"): c.get("hex") for c in b.get("kolory", [])}
    fonts = {f.get("rola"): f.get("nazwa") for f in b.get("fonty", [])}
    bg, tx, pr = cols.get("tlo", "#ffffff"), cols.get("tekst", "#111111"), cols.get("glowny", "#333333")
    ac = cols.get("akcent", pr)
    on_pr = "#ffffff" if contrast("#ffffff", pr) >= contrast(tx, pr) else tx
    hf, bf = fonts.get("naglowki", "serif"), fonts.get("tekst", "sans-serif")
    name = b.get("firma", {}).get("nazwa", "")
    m_css, m_kind = motif_css(b.get("motyw", {}).get("opis"), pr, ac, bg)
    cta = kontakt.get("cta", "Napisz albo zadzwoń")
    proofs = [d for d in b.get("dowody_na_stronie", []) if d.get("status") == "mamy"]
    todo = [d for d in b.get("dowody_na_stronie", []) if d.get("status") != "mamy"]
    font_css = embed_fonts({hf, bf})
    P = []
    P.append(f"""<!DOCTYPE html><html lang="pl"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>{E(name)}</title><meta name="claude:search" content="Robocza strona www jednej małej firmy wygenerowana z marki opartej na faktach: hasło, sekcje z konkretami, dowody i kontakt, w kolorach i fontach marki. Landing page, wizytówka firmy, one-page.">
<style>{font_css}</style>{'' if font_css else font_links({hf, bf})}
<style>
:root{{color-scheme:light;--bg:{bg};--tx:{tx};--pr:{pr};--ac:{ac};--on:{on_pr}}}
*{{box-sizing:border-box;min-width:0}}body{{margin:0;background:var(--bg);color:var(--tx);font:17px/1.6 '{E(bf)}',system-ui,sans-serif;overflow-x:clip}}
h1,h2,h3{{font-family:'{E(hf)}',Georgia,serif;line-height:1.08;margin:0 0 .4em}}a{{color:inherit}}
.wrap{{max-width:1180px;margin:0 auto;padding:0 20px}}
.todo{{background:#fff3c4;color:#3a2c00;font:14px/1.45 system-ui;padding:10px 0;border-bottom:1px solid #e2cf7a}}.todo b{{font-weight:700}}.todo ul{{margin:4px 0 0;padding-left:20px}}
nav{{display:flex;justify-content:space-between;align-items:center;gap:12px;padding:18px 0;flex-wrap:wrap}}nav .logo{{font:700 19px '{E(hf)}',serif}}
nav .links{{display:flex;gap:18px;flex-wrap:wrap}}nav .links a{{text-decoration:none;font-size:15px}}
.btn{{display:inline-block;background:var(--pr);color:var(--on);padding:13px 22px;border-radius:6px;font-weight:700;text-decoration:none;margin:0 10px 10px 0;min-height:44px}}
.btn.alt{{background:transparent;color:var(--ac);border:2px solid var(--ac)}}
@media (prefers-reduced-motion:reduce){{*,*::before,*::after{{animation:none!important;transition:none!important}}}}
</style></head><body>""")
    if b.get("uwaga"):
        P.append(f'<div class="todo"><div class="wrap"><b>Uwaga:</b> {E(b["uwaga"])}</div></div>')
    if todo:
        P.append('<div class="todo"><div class="wrap"><b>Wersja robocza.</b> Przed publikacją zbierz:<ul>'
                 + "".join(f"<li>{E(d.get('tresc'))}</li>" for d in todo) + "</ul></div></div>")
    # hero
    P.append(f"""<style>.hero{{display:grid;grid-template-columns:minmax(0,1.15fr) minmax(0,.85fr);gap:36px;align-items:stretch;padding:28px 0 56px}}
.hero h1{{font-size:clamp(34px,5.2vw,58px)}}.hero p{{font-size:19px;max-width:60ch;margin:0 0 24px}}
.art{{{m_css};border-radius:14px;min-height:320px;position:relative;overflow:hidden}}
.art .card{{position:absolute;left:20px;right:20px;bottom:20px;background:var(--bg);color:var(--tx);border-radius:10px;padding:16px 18px}}
.art .card b{{display:block;font:700 30px '{E(hf)}',serif;color:var(--pr)}}
@media(max-width:820px){{.hero{{grid-template-columns:1fr}}.art{{min-height:220px}}}}</style>""")
    first_proof = proofs[0] if proofs else None
    P.append(f'<div class="wrap"><nav><span class="logo">{E(name)}</span><span class="links"><a href="#oferta">Oferta</a><a href="#dowody">Opinie</a><a href="#kontakt">Kontakt</a></span></nav>')
    P.append(f'<section class="hero"><div><h1>{E(b.get("haslo", {}).get("tekst"))}</h1><p>{E(b.get("pozycjonowanie", {}).get("tekst"))}</p>'
             f'<a class="btn" href="#kontakt">{E(cta)}</a><a class="btn alt" href="#oferta">Zobacz ofertę</a></div>'
             f'<div class="art" aria-hidden="true">'
             + (f'<div class="card"><b>{E(first_proof.get("tresc"))}</b></div>' if first_proof else "")
             + "</div></section></div>")
    # sekcje z nagłówków
    P.append("""<style>.sec{padding:56px 0;border-top:1px solid color-mix(in srgb,var(--tx) 12%,transparent)}
.rows{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,320px),1fr));gap:28px}
.row h2{font-size:clamp(24px,2.6vw,32px)}.row p{margin:0 0 8px;max-width:62ch}.row .src{font:13px system-ui;opacity:.65}</style>""")
    P.append('<section class="sec" id="oferta"><div class="wrap rows">')
    for n in b.get("naglowki", []):
        body = n.get("opis") or " ".join(facts[i]["tresc"] for i in n.get("dowod", []) if i in facts)
        P.append(f'<div class="row"><h2>{E(n.get("tekst"))}</h2><p>{E(body)}</p></div>')
    P.append("</div></section>")
    # dowody
    P.append(f"""<style>.proof{{background:var(--pr);color:var(--on);padding:56px 0}}.proof h2{{font-size:clamp(26px,3vw,36px)}}
.plist{{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,260px),1fr));gap:18px;margin-top:18px}}
.plist div{{border-top:3px solid var(--ac);padding-top:12px;font-size:18px}}</style>""")
    if proofs:
        P.append('<section class="proof" id="dowody"><div class="wrap"><h2>Sprawdź sam</h2><div class="plist">'
                 + "".join(f"<div>{E(d.get('tresc'))}</div>" for d in proofs) + "</div></div></section>")
    # kontakt
    rows = []
    if kontakt.get("telefon"):
        t = re.sub(r"[^\d+]", "", kontakt["telefon"])
        rows.append(f'<a class="btn" href="tel:{E(t)}">Zadzwoń: {E(kontakt["telefon"])}</a><a class="btn alt" href="sms:{E(t)}">SMS</a>')
    if kontakt.get("email"):
        rows.append(f'<p>E-mail: <a href="mailto:{E(kontakt["email"])}">{E(kontakt["email"])}</a></p>')
    if kontakt.get("adres"):
        rows.append(f"<p>{E(kontakt['adres'])}</p>")
    P.append(f"""<style>.contact{{padding:56px 0 72px}}.contact h2{{font-size:clamp(26px,3vw,36px)}}footer{{font:13px system-ui;opacity:.7;padding:20px 0 40px}}</style>
<section class="contact" id="kontakt"><div class="wrap"><h2>{E(cta)}</h2>{''.join(rows) or '<p>(uzupełnij kontakt)</p>'}</div></section>
<footer class="wrap">{E(name)} · strona wygenerowana z marki opartej na faktach (wersja robocza)</footer></body></html>""")
    return "\n".join(P), m_kind

def main():
    a = sys.argv[1:]
    if len(a) < 2:
        print(__doc__); sys.exit(2)
    kontakt = {}
    if "--kontakt" in a:
        i = a.index("--kontakt"); kontakt = json.load(open(a[i + 1], encoding="utf-8")); del a[i:i + 2]
    b = json.load(open(a[0], encoding="utf-8"))
    doc, kind = build(b, kontakt)
    open(a[1], "w", encoding="utf-8").write(doc)
    print(f"{a[1]} (motyw: {kind})")

if __name__ == "__main__":
    main()
