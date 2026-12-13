// Poziom: Zaawansowany (AI + Notion) – krok 1 skilla „marka-z-dowodami”
// Mail na m.pachulski94+wywiad@gmail.com (odpowiedzi klienta na 12 pytań albo notatki z rozmowy)
// → AI zamienia go na FAKTY w formacie skilla (ID, treść, źródło, konkrety), słowa klienta i konkurencję,
//   bez dopisywania czegokolwiek spoza maila, i wypisuje pytania o brakujące informacje
// → karta w Notion „Klienci – marka i strona (lejek)” z pełnym briefem JSON w treści
// → mail do właściciela z podsumowaniem i gotowymi pytaniami do wysłania klientowi.
// Nic nie idzie do klienta automatycznie.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";
import { z } from "zod";

const sdk = createZapierSdk();

const AI_APP = "AICLIAPI";
const NOTION_APP = "NotionCLIAPI";
const NOTION_CONNECTION = "notion_main";
const GMAIL_APP = "GoogleMailV2CLIAPI";
const GMAIL_CONNECTION = "gmail_main";
const OWNER_EMAIL = "m.pachulski94@gmail.com";
// Notion: „Klienci – marka i strona (lejek)”
const PIPELINE_DATASOURCE = "4355c33d-95bb-8151-9e0a-000b0a4f5dc1";
const MIN_FACTS = 8;
const MAX_BODY = 12000;

const QUESTIONS = `1. Od kiedy to robisz i jak zaczęłaś/zacząłeś?
2. Gdzie dokładnie pracujesz? Opisz miejsce: ściany, meble, widok, zapach.
3. Kto jest najczęstszym klientem? Wiek, skąd dojeżdża, z czym przychodzi.
4. Co klienci mówią po wizycie? 3 prawdziwe opinie lub wiadomości.
5. Z czym klienci przychodzą zdenerwowani? Co rozwiązujesz w pierwsze 10 minut?
6. Czego nie robisz, choć konkurencja robi?
7. Usługa, z której jesteś najbardziej dumna/dumny, i dlaczego.
8. Ile kosztuje i ile trwa najczęstsza usługa?
9. Liczby: ilu klientów, ile lat, ilu wraca, ocena w Google/Booksy.
10. Zdjęcia przed/po, certyfikaty, szkolenia: jakie dokładnie?
11. Z kim klienci cię porównują (konkurencja)?
12. Jaka strona lub marka ci się podoba, a której nie znosisz? Dlaczego?`;

const Person = z.object({ name: z.string().nullable().optional(), email: z.string().nullable().optional() }).loose();
const EmailSchema = z
  .object({
    subject: z.string().nullable().optional(),
    from: Person.nullable().optional(),
    date: z.string().nullable().optional(),
    body_plain: z.string().nullable().optional(),
    message_url: z.string().nullable().optional(),
  })
  .loose();

type Fact = { id: string; tresc: string; zrodlo: string; konkrety: string[] };

const parseJson = (s: unknown): unknown => {
  if (typeof s !== "string") return null;
  const t = s.trim().replace(/^```(?:json)?/i, "").replace(/```$/, "").trim();
  try {
    return JSON.parse(t);
  } catch {
    return null;
  }
};
const asStrings = (v: unknown): string[] =>
  Array.isArray(v) ? v.filter((x): x is string => typeof x === "string" && x.trim() !== "").map((x) => x.trim()) : [];

export default defineDurable({
  name: "wywiad-fakty-marki",
  inputSchema: EmailSchema,
  run: async (ctx, rawInput) => {
    const email = EmailSchema.parse(rawInput ?? {});
    const body = (email.body_plain ?? "").trim().slice(0, MAX_BODY);
    const subject = email.subject ?? "";
    if (body.length < 40) {
      return { skipped: true, reason: "za-krotki-mail" };
    }
    const isTest = /\bTEST\b/.test(subject) || /\bTEST\b/.test(body.slice(0, 300));

    const ai = await ctx.step("extract-brand-facts", async () =>
      sdk.runAction({
        appKey: AI_APP,
        actionType: "write",
        actionKey: "get_completion",
        inputs: {
          model_id: "advanced/auto",
          authentication_id: "0",
          includeWorkflowData: false,
          instructions:
            "Zamieniasz odpowiedzi z wywiadu z właścicielem małej firmy na FAKTY do budowy marki strony www. " +
            "Zasada: fakt to tylko to, co jest w tekście. Nie dopisuj, nie uogólniaj, nie upiększaj, nie zaokrąglaj liczb. " +
            "Każdy fakt: jedno konkretne stwierdzenie (miejsce, liczba, przedmiot, cena, cytat klienta, czego firma nie robi). " +
            "Opinie klientów przepisz dosłownie w cudzysłowie „…”. Pomiń ogólniki typu 'dbam o klienta', 'profesjonalnie'. " +
            "konkrety: nazwy własne, liczby, przedmioty i miejsca z danego faktu (słowa z tekstu). " +
            "slowa_klienta: zwroty, których używają klienci (z opinii lub wiadomości), dosłownie. " +
            "konkurencja: firmy lub strony, z którymi klient jest porównywany, jeśli padły. " +
            "brakuje: pytania z listy (pole pytania), na które w tekście nie ma odpowiedzi albo odpowiedź jest ogólnikowa; " +
            "przeredaguj je krótko na 'Ty', gotowe do wysłania klientowi. Jeśli czegoś nie wiesz (np. miasta), zostaw pusty tekst.",
          inputFields: { tekst_wywiadu: body, temat_maila: subject, pytania: QUESTIONS },
          outputFields: [
            { name: "firma_nazwa", type: "text", isRequired: false, description: "Nazwa firmy, jeśli padła" },
            { name: "branza", type: "text", isRequired: false },
            { name: "miasto", type: "text", isRequired: false },
            { name: "kontakt", type: "text", isRequired: false, description: "Imię, telefon lub e-mail właściciela, jeśli padły" },
            {
              name: "fakty_json",
              type: "text",
              isRequired: true,
              description: 'JSON: tablica [{"tresc":"...","zrodlo":"wywiad","konkrety":["..."]}]',
            },
            { name: "slowa_klienta_json", type: "text", isRequired: false, description: "JSON: tablica stringów" },
            { name: "konkurencja_json", type: "text", isRequired: false, description: "JSON: tablica nazw" },
            { name: "brakuje_json", type: "text", isRequired: false, description: "JSON: tablica pytań do klienta" },
          ],
        },
      }),
    );

    const r = (ai.data[0] ?? {}) as Record<string, unknown>;
    const rawFacts = parseJson(r.fakty_json);
    const facts: Fact[] = (Array.isArray(rawFacts) ? rawFacts : [])
      .map((f) => f as Record<string, unknown>)
      .filter((f) => typeof f.tresc === "string" && (f.tresc as string).trim() !== "")
      .map((f, i) => ({
        id: `F${i + 1}`,
        tresc: (f.tresc as string).trim(),
        zrodlo: typeof f.zrodlo === "string" && f.zrodlo ? f.zrodlo : "wywiad",
        konkrety: asStrings(f.konkrety),
      }));
    if (facts.length === 0) {
      throw new Error("AI nie zwróciło żadnych faktów – sprawdź treść maila");
    }
    const words = asStrings(parseJson(r.slowa_klienta_json));
    const competitors = asStrings(parseJson(r.konkurencja_json));
    const missing = asStrings(parseJson(r.brakuje_json));

    const str = (v: unknown) => (typeof v === "string" ? v.trim() : "");
    const firma = str(r.firma_nazwa) || str(email.from?.name) || "Nowy klient";
    const brief = {
      firma: { nazwa: firma, branza: str(r.branza), miasto: str(r.miasto) },
      fakty: facts,
      slowa_klienta: words,
      konkurencja: competitors.map((nazwa) => ({ nazwa, kolory: [], fonty: [], hasla: [] })),
    };
    const briefJson = JSON.stringify(brief, null, 1);
    // Notion: blok kodu mieści maks. 2000 znaków, więc dłuższy brief idzie w kilku blokach (do sklejenia po kolei).
    const compact = JSON.stringify(brief);
    const chunks: string[] = [];
    for (let i = 0; i < compact.length; i += 1800) chunks.push(compact.slice(i, i + 1800));
    const ready = facts.length >= MIN_FACTS && words.length >= 3 && competitors.length >= 2;
    const stage = isTest ? "Test" : ready ? "Fakty gotowe" : "Brakuje faktów";
    const nextStep = ready
      ? "Skan konkurencji w Chrome (kolory, fonty), potem marka: check_brand.py"
      : `Wyślij klientowi ${missing.length} pytań (są w mailu), potem dopisz odpowiedzi tym samym adresem`;

    const content = [
      "## Fakty z wywiadu",
      ...facts.map((f) => `- **${f.id}** ${f.tresc}`),
      "",
      "## Słowa klientów",
      words.length ? words.map((w) => `- „${w}”`).join("\n") : "- (brak: zapytaj o 3 prawdziwe opinie)",
      "",
      "## Konkurencja do zeskanowania",
      competitors.length ? competitors.map((c) => `- ${c}`).join("\n") : "- (brak: zapytaj, z kim klienci porównują)",
      "",
      "## Pytania do klienta",
      missing.length ? missing.map((q) => `- ${q}`).join("\n") : "- (komplet)",
      "",
      "## Brief dla skilla marka-z-dowodami (brief.json)",
      chunks.length > 1
        ? `Brief ma ${chunks.length} części: skopiuj bloki po kolei i sklej bez odstępów (pełny brief jest też w mailu).`
        : "Skopiuj blok jako brief.json:",
      ...chunks.flatMap((c) => ["```json", c, "```"]),
      "",
      "## Kolejne kroki",
      "- [ ] Uzupełnić brakujące fakty",
      "- [ ] Skan konkurencji (references/skan-konkurencji.md)",
      "- [ ] Marka: check_brand.py ≥ 80 i bez twardych błędów",
      "- [ ] Plansza marki dla klienta (render_board.py)",
      "- [ ] Strona: render_site.py + check_site.py",
      "",
      email.message_url ? `[Mail źródłowy w Gmailu](${email.message_url})` : "",
    ].join("\n");

    const card = await ctx.step("create-pipeline-card", async () =>
      sdk.runAction({
        appKey: NOTION_APP,
        actionType: "write",
        actionKey: "create_database_item",
        connection: NOTION_CONNECTION,
        inputs: {
          datasource: PIPELINE_DATASOURCE,
          template_mode: "none",
          content_format: "markdown",
          content,
          "properties|||Firma|||title": firma.slice(0, 200),
          "properties|||Etap|||select": stage,
          "properties|||Branża|||rich_text": brief.firma.branza,
          "properties|||Miasto|||rich_text": brief.firma.miasto,
          "properties|||Kontakt|||rich_text": str(r.kontakt) || str(email.from?.email),
          "properties|||Liczba faktów|||number": String(facts.length),
          "properties|||Brakuje|||rich_text": missing.join("\n").slice(0, 1900),
          "properties|||Fakty JSON|||rich_text": JSON.stringify(facts).slice(0, 1900),
          "properties|||Źródło|||select": "mail",
          "properties|||Następny krok|||rich_text": nextStep,
        },
      }),
    );
    const cardUrl = ((card.data[0] ?? {}) as { url?: string }).url ?? "";

    const summary = [
      `Wywiad: ${firma}${brief.firma.miasto ? ` (${brief.firma.miasto})` : ""}`,
      `Etap: ${stage} · faktów: ${facts.length} (min. ${MIN_FACTS}) · słów klienta: ${words.length} · konkurencja: ${competitors.length}`,
      cardUrl ? `Karta w Notion: ${cardUrl}` : "",
      "",
      "FAKTY",
      ...facts.map((f) => `${f.id} ${f.tresc}`),
      "",
      missing.length ? "PYTANIA DO WYSŁANIA KLIENTOWI (skopiuj):" : "Komplet odpowiedzi.",
      ...missing.map((q, i) => `${i + 1}. ${q}`),
      "",
      `Następny krok: ${nextStep}`,
      "",
      "BRIEF.JSON (dla skilla marka-z-dowodami):",
      briefJson,
    ].join("\n");

    await ctx.step("email-owner-summary", async () =>
      sdk.runAction({
        appKey: GMAIL_APP,
        actionType: "write",
        actionKey: "message",
        connection: GMAIL_CONNECTION,
        inputs: {
          to: [OWNER_EMAIL],
          subject: `${isTest ? "[TEST] " : ""}Wywiad: ${firma} – ${facts.length} faktów, ${missing.length} pytań`,
          body: summary,
          body_type: "plain",
        },
      }),
    );

    return { firma, stage, facts: facts.length, missing: missing.length, words: words.length, competitors: competitors.length, cardUrl };
  },
});
