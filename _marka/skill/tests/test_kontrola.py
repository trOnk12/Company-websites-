"""Testy regresji kontroli marki i strony.

Uruchom: python3 -m unittest discover -s tests   (z katalogu skilla)
Każdy test psuje przyjętą markę w jeden sposób i sprawdza, że właściwe kryterium to łapie.
"""
import copy, json, os, subprocess, sys, tempfile, unittest

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, os.path.join(ROOT, "scripts"))
from check_brand import check  # noqa: E402

EXAMPLES = os.path.join(ROOT, "examples")


def load(name):
    with open(os.path.join(EXAMPLES, name), encoding="utf-8") as f:
        return json.load(f)


def failed(res):
    return {k["id"] for k in res["kryteria"] if not k["ok"]}


class PrzyjeteMarki(unittest.TestCase):
    def test_przyklady_przechodza(self):
        for name in ("przyklad-korepetytor.json", "przyklad-salon-fikcyjny.json"):
            with self.subTest(name=name):
                res = check(load(name))
                self.assertEqual(res["werdykt"], "PRZYJĘTA", failed(res))
                self.assertEqual(res["wynik"], 100)


class KazdaSkaza(unittest.TestCase):
    """Jedna celowa skaza = jedno kryterium, które musi ją złapać."""

    def setUp(self):
        self.b = load("przyklad-korepetytor.json")

    def assertCaught(self, brand, criterion):
        res = check(brand)
        self.assertIn(criterion, failed(res), f"{criterion} nie złapało skazy; padły: {failed(res)}")
        self.assertEqual(res["werdykt"], "ODRZUCONA")

    def color(self, b, rola):
        return next(c for c in b["kolory"] if c["rola"] == rola)

    def test_K1_decyzja_bez_dowodu(self):
        b = copy.deepcopy(self.b); self.color(b, "akcent")["dowod"] = []
        self.assertCaught(b, "K1")

    def test_K1_dowod_do_nieistniejacego_faktu(self):
        b = copy.deepcopy(self.b); b["haslo"]["dowod"] = ["F99"]
        self.assertCaught(b, "K1")

    def test_K2_haslo_pasuje_do_kazdego(self):
        b = copy.deepcopy(self.b); b["haslo"]["tekst"] = "Trudne rzeczy tłumaczone krok po kroku."
        self.assertCaught(b, "K2")

    def test_K3_frazes(self):
        b = copy.deepcopy(self.b); b["pozycjonowanie"]["tekst"] += " Indywidualne podejście do każdego ucznia."
        self.assertCaught(b, "K3")

    def test_K4_font_domyslny(self):
        b = copy.deepcopy(self.b); b["fonty"][0]["nazwa"] = "Montserrat"
        self.assertCaught(b, "K4")

    def test_K5_kolor_tailwinda(self):
        b = copy.deepcopy(self.b); self.color(b, "glowny")["hex"] = "#6366f1"
        self.assertCaught(b, "K5")

    def test_K6_nieczytelny_tekst(self):
        b = copy.deepcopy(self.b); self.color(b, "tekst")["hex"] = "#c8c8c8"
        self.assertCaught(b, "K6")

    def test_K7_kolor_jak_u_konkurencji(self):
        b = copy.deepcopy(self.b); b["konkurencja"][0]["kolory"].append(self.color(b, "glowny")["hex"])
        self.assertCaught(b, "K7")

    def test_K7_brak_skanu_konkurencji(self):
        b = copy.deepcopy(self.b); b["konkurencja"] = b["konkurencja"][:1]
        self.assertCaught(b, "K7")

    def test_K8_zmyslona_liczba(self):
        b = copy.deepcopy(self.b); b["naglowki"][0]["tekst"] = "Ponad 500 uczniów ze Wschowy zdało maturę"
        self.assertCaught(b, "K8")

    def test_K8_zmyslony_tytul(self):
        b = copy.deepcopy(self.b); b["pozycjonowanie"]["tekst"] += " Prowadzi inżynier elektroniki."
        self.assertCaught(b, "K8")

    def test_K8_dowod_mamy_bez_faktu(self):
        b = copy.deepcopy(self.b)
        b["dowody_na_stronie"].append({"typ": "opinia", "tresc": "„Najlepszy korepetytor”", "status": "mamy", "dowod": []})
        self.assertCaught(b, "K8")

    def test_korpus_wykrywa_powtorke_miedzy_klientami(self):
        a, b = load("przyklad-korepetytor.json"), load("przyklad-salon-fikcyjny.json")
        b["fonty"][0]["nazwa"] = a["fonty"][0]["nazwa"]
        res = check(b, [{"nazwa": a["firma"]["nazwa"], "b": a}])
        k4 = next(k for k in res["kryteria"] if k["id"] == "K4")
        self.assertTrue(any("AI powtarza się" in w for w in k4["ostrzezenia"]))


class KontrolaStrony(unittest.TestCase):
    def run_script(self, *args):
        return subprocess.run([sys.executable, *args], capture_output=True, text=True)

    def test_strona_z_marki_przechodzi_a_zepsuta_nie(self):
        brand = os.path.join(EXAMPLES, "przyklad-korepetytor.json")
        with tempfile.TemporaryDirectory() as d:
            page = os.path.join(d, "strona.html")
            r = self.run_script(os.path.join(ROOT, "scripts", "render_site.py"), brand, page)
            self.assertEqual(r.returncode, 0, r.stderr)
            ok = self.run_script(os.path.join(ROOT, "scripts", "check_site.py"), brand, page)
            self.assertEqual(ok.returncode, 0, ok.stdout)
            html = open(page, encoding="utf-8").read().replace(
                "<h2>Sprawdź sam</h2>",
                '<h2>Sprawdź sam</h2><p style="font-family:Montserrat;color:#6366f1">Ponad 500 zadowolonych uczniów i indywidualne podejście.</p>')
            open(page, "w", encoding="utf-8").write(html)
            bad = self.run_script(os.path.join(ROOT, "scripts", "check_site.py"), brand, page)
            self.assertEqual(bad.returncode, 2)
            for s in ("S1", "S2", "S4", "S5"):
                self.assertIn(f"- {s} ", bad.stdout)
                self.assertRegex(bad.stdout, rf"- {s} .*: NIE")


if __name__ == "__main__":
    unittest.main()
