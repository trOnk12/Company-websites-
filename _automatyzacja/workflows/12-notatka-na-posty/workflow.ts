// Poziom: Średni (AI + Notion) — tworzenie treści dla zapracowanych
// Wysyłasz jedną krótką notatkę na m.pachulski94+tresci@gmail.com (np. z telefonu po wizycie:
// „dziś metamorfoza: długie → bob, klientka bała się zmiany, wyszło super, zdjęcia przed/po”)
// → AI pisze 3 gotowe wersje: post na Facebooka, opis na Instagram (z hashtagami) i wpis na wizytówkę Google
// → 3 wiersze w Notion „Kalendarz treści” ze statusem „Do akceptacji” i proponowanymi datami (jutro, pojutrze, za 3 dni)
// → mail do właściciela z całością do skopiowania + lista rzeczy do sprawdzenia.
// Zasady: AI używa tylko faktów z notatki (bez wymyślonych cen, promocji, opinii, nazwisk). Nic nie jest publikowane automatycznie.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";
import { z } from "zod";

const sdk = createZapierSdk();

const NOTION_CONNECTION = "notion_main";
const GMAIL_CONNECTION = "gmail_main";
const OWNER_EMAIL = "m.pachulski94@gmail.com";
const DATASOURCE_ID = "4355c33d-95bb-810a-84ae-000b1ad1c298"; // Notion: „Kalendarz treści (demo automatyzacji)”
// Opis marki: jedyne miejsce do zmiany przy wdrożeniu u klientki.
const BRAND = "Salon fryzjerski we Wschowie. Ton: ciepły, lokalny, bez zadęcia, po polsku. Klientki 25-55 lat.";
const MAX_NOTE = 4000;

const Person = z.object({ name: z.string().nullable().optional(), email: z.string().nullable().optional() }).loose();
const EmailSchema = z
  .object({
    subject: z.string().nullable().optional(),
    from: Person.nullable().optional(),
    body_plain: z.string().nullable().optional(),
    message_url: z.string().nullable().optional(),
  })
  .loose();

type Post = { platforma: string; tytul: string; opis: string; hashtagi: string; haczyki: string; dni: number };

export default defineDurable({
  name: "notatka-na-posty",
  inputSchema: EmailSchema,
  run: async (ctx, rawInput) => {
    const email = EmailSchema.parse(rawInput ?? {});
    // Ucinamy stopkę/podpis i cytowane wcześniejsze wiadomości.
    const note = (email.body_plain ?? "").split(/\n-- \n|\nW dniu .* napisał/)[0].trim().slice(0, MAX_NOTE);
    const subject = (email.subject ?? "").trim();
    if (note.length < 20 && subject.length < 20) return { skipped: true, reason: "za-krotka-notatka" };
    const isTest = /\bTEST\b/.test(subject) || /\bTEST\b/.test(note.slice(0, 200));

    const ai = await ctx.step("write-posts", async () =>
      sdk.runAction({
        appKey: "AICLIAPI",
        actionType: "write",
        actionKey: "get_completion",
        inputs: {
          model_id: "advanced/auto",
          authentication_id: "0",
          includeWorkflowData: false,
          instructions:
            "Jesteś redaktorem treści małej firmy. Z notatki właściciela napisz 3 różne teksty o tym samym wydarzeniu. " +
            "ZASADA NR 1: używasz tylko faktów z notatki i opisu marki. Nie wymyślaj cen, promocji, terminów, opinii, cytatów, nazwisk, liczb ani efektów, których nie ma w notatce. " +
            "Jeśli czegoś brakuje, napisz tekst bez tego, a brak wpisz do pola do_sprawdzenia. Nie używaj imienia ani nazwiska klientki, chyba że notatka mówi wprost, że się zgodziła. " +
            "facebook: 80-150 słów, opowieść (problem klientki → co zrobiono → efekt), 1-2 emoji, na końcu zachęta do wiadomości lub rezerwacji. " +
            "instagram: 40-90 słów, pierwsze zdanie to haczyk, krótkie akapity, 1-3 emoji. instagram_hashtagi: 8-12 w jednej linii, lokalne i branżowe. " +
            "google: wpis na wizytówkę Google, 40-80 słów, rzeczowy, bez hashtagów i emoji, kończy się zaproszeniem. " +
            "haczyki: 3 alternatywne pierwsze zdania do Instagrama, każde w nowej linii, maks. 12 słów. " +
            "tytul: krótki tytuł tematu (maks. 8 słów) do kalendarza treści. " +
            "zdjecia: 1-3 krótkie wskazówki, jakie zdjęcie lub wideo dołączyć (na podstawie notatki). " +
            "do_sprawdzenia: lista rzeczy, które właściciel musi potwierdzić przed publikacją (zgoda klientki na zdjęcie, brakujące szczegóły). Pisz po polsku.",
          inputFields: { marka: BRAND, notatka: note, temat_maila: subject },
          outputFields: [
            { name: "tytul", type: "text", isRequired: true },
            { name: "facebook", type: "text", isRequired: true },
            { name: "instagram", type: "text", isRequired: true },
            { name: "instagram_hashtagi", type: "text", isRequired: true },
            { name: "google", type: "text", isRequired: true },
            { name: "haczyki", type: "text", isRequired: true },
            { name: "zdjecia", type: "text", isRequired: false },
            { name: "do_sprawdzenia", type: "text", isRequired: false },
          ],
        },
      }),
    );
    const r = (ai.data[0] ?? {}) as Record<string, unknown>;
    const s = (k: string) => (typeof r[k] === "string" ? (r[k] as string).trim() : "");
    if (!s("facebook") || !s("instagram") || !s("google")) throw new Error("AI nie zwróciło wszystkich tekstów");
    const tytul = (isTest ? "[TEST] " : "") + (s("tytul") || subject || "Post z notatki");

    const posts: Post[] = [
      { platforma: "Facebook", tytul, opis: s("facebook"), hashtagi: "", haczyki: "", dni: 1 },
      { platforma: "Instagram", tytul, opis: s("instagram"), hashtagi: s("instagram_hashtagi"), haczyki: s("haczyki"), dni: 2 },
      { platforma: "Google", tytul, opis: s("google"), hashtagi: "", haczyki: "", dni: 3 },
    ];

    // Daty liczone w kroku (deterministyczne przy wznowieniu).
    const dates = await ctx.step("plan-dates", async () => {
      const base = new Date(new Date().toLocaleString("en-US", { timeZone: "Europe/Warsaw" }));
      return posts.map((p) => {
        const d = new Date(base);
        d.setDate(d.getDate() + p.dni);
        return d.toISOString().slice(0, 10);
      });
    });

    const extras = [
      s("zdjecia") ? `## Zdjęcia / wideo\n${s("zdjecia")}` : "",
      s("do_sprawdzenia") ? `## Do sprawdzenia przed publikacją\n${s("do_sprawdzenia")}` : "",
      `## Notatka źródłowa\n${note || subject}`,
      email.message_url ? `[Mail w Gmailu](${email.message_url})` : "",
    ]
      .filter(Boolean)
      .join("\n\n");

    const urls: string[] = [];
    for (let i = 0; i < posts.length; i++) {
      const p = posts[i];
      const res = await ctx.step(`notion-${p.platforma.toLowerCase()}`, async () =>
        sdk.runAction({
          appKey: "NotionCLIAPI",
          actionType: "write",
          actionKey: "create_database_item",
          connection: NOTION_CONNECTION,
          inputs: {
            datasource: DATASOURCE_ID,
            template_mode: "none",
            content_format: "markdown",
            content: extras,
            use_zapier_datetime_fields: "false",
            "properties|||Pomysł|||title": `${p.tytul} · ${p.platforma}`.slice(0, 200),
            "properties|||Platforma|||multi_select": [p.platforma],
            "properties|||Status|||select": "Do akceptacji",
            "properties|||Opis|||rich_text": p.opis.slice(0, 1900),
            "properties|||Hashtagi|||rich_text": p.hashtagi.slice(0, 1900),
            "properties|||Haczyki|||rich_text": p.haczyki.slice(0, 1900),
            "properties|||Data publikacji|||date__start": dates[i],
          },
        }),
      );
      urls.push(((res.data[0] ?? {}) as { url?: string }).url ?? "");
    }

    const mail = [
      `Z jednej notatki powstały 3 teksty. Są w kalendarzu treści ze statusem „Do akceptacji”. Nic nie zostało opublikowane.`,
      "",
      ...posts.flatMap((p, i) => [
        `=== ${p.platforma.toUpperCase()} · proponowana data ${dates[i]} ===`,
        p.opis,
        p.hashtagi ? `\n${p.hashtagi}` : "",
        p.haczyki ? `\nInne pierwsze zdania:\n${p.haczyki}` : "",
        urls[i] ? `\nNotion: ${urls[i]}` : "",
        "",
      ]),
      s("zdjecia") ? `ZDJĘCIA / WIDEO:\n${s("zdjecia")}\n` : "",
      s("do_sprawdzenia") ? `DO SPRAWDZENIA PRZED PUBLIKACJĄ:\n${s("do_sprawdzenia")}` : "",
    ].join("\n");

    await ctx.step("email-owner", async () =>
      sdk.runAction({
        appKey: "GoogleMailV2CLIAPI",
        actionType: "write",
        actionKey: "message",
        connection: GMAIL_CONNECTION,
        inputs: {
          to: [OWNER_EMAIL],
          subject: `${isTest ? "[TEST] " : ""}3 posty gotowe do akceptacji: ${s("tytul") || subject}`.slice(0, 180),
          body: mail,
          body_type: "plain",
        },
      }),
    );

    return { tytul, dates, urls, do_sprawdzenia: s("do_sprawdzenia") };
  },
});
