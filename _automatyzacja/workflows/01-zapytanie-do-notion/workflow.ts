// Poziom: Podstawy
// Kiedy przychodzi mail z zapytaniem (zapytanie, wycena, rezerwacja, współpraca w temacie),
// w Notion powstaje karta klientki z danymi, treścią i linkiem do maila.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";
import { z } from "zod";

const sdk = createZapierSdk();

const NOTION_APP = "NotionCLIAPI";
const NOTION_CONNECTION = "notion_main";
// Strona-rodzic w Notion: „Klienci – zapytania (demo automatyzacji)”
const CLIENTS_PAGE_ID = "4355c33d-95bb-8144-b9c9-e4fdd8a04412";
const MAX_BODY = 1500;

const Person = z
  .object({ name: z.string().nullable().optional(), email: z.string().nullable().optional() })
  .loose();

const EmailSchema = z
  .object({
    subject: z.string().nullable().optional(),
    from: Person.nullable().optional(),
    date: z.string().nullable().optional(),
    body_plain: z.string().nullable().optional(),
    message_url: z.string().nullable().optional(),
  })
  .loose();

const clean = (s: string) => s.replace(/^"+|"+$/g, "").trim();

export default defineDurable({
  name: "zapytanie-do-notion",
  inputSchema: EmailSchema,
  run: async (ctx, rawInput) => {
    const email = EmailSchema.parse(rawInput ?? {});

    const senderName = clean(email.from?.name ?? "") || email.from?.email || "Nieznany nadawca";
    const senderEmail = email.from?.email ?? "brak adresu";
    const subject = email.subject ?? "(bez tematu)";
    const body = (email.body_plain ?? "").trim();
    const shortBody = body.length > MAX_BODY ? `${body.slice(0, MAX_BODY)}…` : body || "(pusta wiadomość)";

    const content = [
      "## Kontakt",
      `- **Od:** ${senderName}`,
      `- **E-mail:** ${senderEmail}`,
      `- **Data:** ${email.date ?? "nieznana"}`,
      email.message_url ? `- **Mail:** [Otwórz w Gmailu](${email.message_url})` : "",
      "",
      "## Treść zapytania",
      shortBody,
      "",
      "## Następny krok",
      "- [ ] Odpisać w ciągu 24 h",
    ]
      .filter((line) => line !== null)
      .join("\n");

    const page = await ctx.step("create-client-card", async () =>
      sdk.runAction({
        appKey: NOTION_APP,
        actionType: "write",
        actionKey: "create_page",
        connection: NOTION_CONNECTION,
        inputs: {
          parent_page: CLIENTS_PAGE_ID,
          icon: "📩",
          title: `${senderName} – ${subject}`.slice(0, 200),
          content,
        },
      }),
    );

    const created = page.data[0] as { url?: string; id?: string } | undefined;
    return { created: true, notionUrl: created?.url ?? null, sender: senderName, subject };
  },
});
