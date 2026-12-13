// Poziom: Zaawansowany (kilka aplikacji + AI)
// Klient rezerwuje termin w Calendly →
//   1) karta klienta w Notion,
//   2) zapis do grupy w MailerLite, TYLKO jeśli klient zgodził się w formularzu (RODO),
//   3) AI pisze krótki mail „jak się przygotować” na podstawie odpowiedzi z formularza,
//   4) Gmail wysyła go klientowi.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";
import { z } from "zod";

const sdk = createZapierSdk();

const NOTION_CONNECTION = "notion_main";
const MAILERLITE_CONNECTION = "mailerlite_main";
const GMAIL_CONNECTION = "gmail_main";
const CLIENTS_PAGE_ID = "4355c33d-95bb-8144-b9c9-e4fdd8a04412"; // Notion: „Klienci – zapytania (demo automatyzacji)”
const MAILERLITE_GROUP_ID = "206737868872222097"; // MailerLite: „Klienci – demo automatyzacji”
const BUSINESS = "Mateusz Pachulski, nauka AI i automatyzacje dla małych firm (Wschowa i zdalnie). Podpis: Mateusz";

const QA = z.object({ question: z.string().nullable().optional(), answer: z.string().nullable().optional() }).loose();
const BookingSchema = z
  .object({
    name: z.string().nullable().optional(),
    email: z.string().nullable().optional(),
    scheduled_event: z
      .object({
        name: z.string().nullable().optional(),
        start_time: z.string().nullable().optional(),
        location: z.object({ join_url: z.string().nullable().optional(), location: z.string().nullable().optional() }).loose().nullable().optional(),
      })
      .loose()
      .nullable()
      .optional(),
    questions_and_answers: z.unknown(),
    timezone: z.string().nullable().optional(),
  })
  .loose();

const toQA = (v: unknown) => (Array.isArray(v) ? v.map((x) => QA.safeParse(x)).filter((r) => r.success).map((r) => r.data) : []);

export default defineDurable({
  name: "rezerwacja-calendly-system",
  inputSchema: BookingSchema,
  run: async (ctx, rawInput) => {
    const b = BookingSchema.parse(rawInput ?? {});
    const email = (b.email ?? "").trim();
    if (!email.includes("@")) return { skipped: true, reason: "brak-emaila" };

    const name = b.name ?? email;
    const service = b.scheduled_event?.name ?? "Spotkanie";
    const start = b.scheduled_event?.start_time ?? "";
    // Formatowanie daty używa Date, więc musi być w kroku (wymóg silnika workflow).
    const when = await ctx.step("format-start-time", async () =>
      start
        ? new Date(start).toLocaleString("pl-PL", { timeZone: b.timezone ?? "Europe/Warsaw", dateStyle: "full", timeStyle: "short" })
        : "termin z rezerwacji",
    );
    const place = b.scheduled_event?.location?.join_url ?? b.scheduled_event?.location?.location ?? "";
    const qa = toQA(b.questions_and_answers);
    const qaText = qa.map((q) => `- ${q.question ?? "?"}: ${q.answer ?? ""}`).join("\n");
    const newsletterOk = qa.some((q) => /newsletter|zgod/i.test(q.question ?? "") && /^\s*tak/i.test(q.answer ?? ""));

    const card = await ctx.step("create-client-card", async () =>
      sdk.runAction({
        appKey: "NotionCLIAPI",
        actionType: "write",
        actionKey: "create_page",
        connection: NOTION_CONNECTION,
        inputs: {
          parent_page: CLIENTS_PAGE_ID,
          icon: "📅",
          title: `${name} – ${service} (${when})`.slice(0, 200),
          content: [
            "## Rezerwacja",
            `- **Klient:** ${name}`,
            `- **E-mail:** ${email}`,
            `- **Termin:** ${when}`,
            place ? `- **Miejsce / link:** ${place}` : "",
            `- **Zgoda na newsletter:** ${newsletterOk ? "tak" : "nie"}`,
            "",
            "## Odpowiedzi z formularza",
            qaText || "(brak)",
          ].join("\n"),
        },
      }),
    );

    if (newsletterOk) {
      await ctx.step("add-to-mailerlite", async () =>
        sdk.runAction({
          appKey: "MailerLiteV2CLIAPI",
          actionType: "write",
          actionKey: "create_update_subscriber",
          connection: MAILERLITE_CONNECTION,
          inputs: { email, group_id: [MAILERLITE_GROUP_ID] },
        }),
      );
    }

    const ai = await ctx.step("write-prep-email", async () =>
      sdk.runAction({
        appKey: "AICLIAPI",
        actionType: "write",
        actionKey: "get_completion",
        inputs: {
          model_id: "standard/auto",
          authentication_id: "0",
          instructions:
            "Napisz po polsku krótki mail do klienta, który właśnie zarezerwował spotkanie (maks. 110 słów). " +
            "Podziękuj, potwierdź termin i miejsce dokładnie tak, jak podano, i na podstawie odpowiedzi z formularza " +
            "podaj 2-3 konkretne rzeczy, które warto przygotować. Nie wymyślaj cen ani nowych terminów.",
          inputFields: { firma: BUSINESS, klient: name, usluga: service, termin: when, miejsce: place || "podane w zaproszeniu", odpowiedzi: qaText || "brak" },
          includeWorkflowData: false,
          outputFields: [
            { name: "temat", type: "text", isRequired: true },
            { name: "tresc", type: "text", isRequired: true },
          ],
        },
      }),
    );
    const r = (ai.data[0] ?? {}) as Record<string, unknown>;
    const subject = String(r.temat ?? `Potwierdzenie: ${service}`);
    const body = String(r.tresc ?? "");
    if (!body) throw new Error("AI nie zwróciło treści maila");

    await ctx.step("send-prep-email", async () =>
      sdk.runAction({
        appKey: "GoogleMailV2CLIAPI",
        actionType: "write",
        actionKey: "message",
        connection: GMAIL_CONNECTION,
        inputs: { to: [email], subject, body, body_type: "plain" },
      }),
    );

    const page = card.data[0] as { url?: string } | undefined;
    return { notionUrl: page?.url ?? null, addedToNewsletter: newsletterOk, emailTo: email, subject, body };
  },
});
