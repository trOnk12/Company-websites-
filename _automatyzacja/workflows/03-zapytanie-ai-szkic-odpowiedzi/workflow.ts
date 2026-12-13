// Poziom: Średni (z AI)
// Kiedy przychodzi mail z zapytaniem, AI wyciąga z niego imię, usługę i termin, sprawdza,
// czego brakuje do odpowiedzi, i zapisuje w Gmailu SZKIC odpowiedzi w tym samym wątku.
// Nic nie jest wysyłane: właściciel czyta szkic i sam klika „Wyślij”.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";
import { z } from "zod";

const sdk = createZapierSdk();

const GMAIL_APP = "GoogleMailV2CLIAPI";
const GMAIL_CONNECTION = "gmail_main";
const AI_APP = "AICLIAPI";
const MAX_BODY = 4000;

// Ton i zasady firmy: to jedyne miejsce do zmiany przy wdrożeniu u klientki.
const BUSINESS = `Firma: Mateusz Pachulski, nauka AI i automatyzacje dla małych firm (Wschowa i zdalnie).
Ton: ciepły, konkretny, po polsku, na "Pani/Pan" dopóki klient nie pisze na "ty".
Nie podawaj cen ani terminów, których nie ma w wiadomości: zaproponuj krótką rozmowę.
Podpis: Mateusz`;

const EmailSchema = z
  .object({
    thread_id: z.string().nullable().optional(),
    subject: z.string().nullable().optional(),
    from: z
      .object({ name: z.string().nullable().optional(), email: z.string().nullable().optional() })
      .loose()
      .nullable()
      .optional(),
    body_plain: z.string().nullable().optional(),
  })
  .loose();

export default defineDurable({
  name: "zapytanie-ai-szkic-odpowiedzi",
  inputSchema: EmailSchema,
  run: async (ctx, rawInput) => {
    const email = EmailSchema.parse(rawInput ?? {});
    const threadId = email.thread_id ?? "";
    if (!threadId) {
      return { skipped: true, reason: "brak-watku" };
    }
    const body = (email.body_plain ?? "").slice(0, MAX_BODY);

    const ai = await ctx.step("analyze-inquiry", async () =>
      sdk.runAction({
        appKey: AI_APP,
        actionType: "write",
        actionKey: "get_completion",
        inputs: {
          model_id: "standard/auto",
          authentication_id: "0",
          instructions:
            "Przeczytaj zapytanie klienta. Wyciągnij imię, usługę i termin, jeśli są. " +
            "Wypisz, czego brakuje, żeby odpowiedzieć konkretnie. Napisz szkic odpowiedzi zgodnie z opisem firmy: " +
            "podziękuj, odnieś się do treści, dopytaj o brakujące dane i zaproponuj krótką rozmowę. " +
            "Maksymalnie 120 słów. Nie wymyślaj cen ani wolnych terminów. Nie twierdź, że cokolwiek wysłałeś.",
          inputFields: {
            opis_firmy: BUSINESS,
            nadawca: `${email.from?.name ?? ""} <${email.from?.email ?? ""}>`,
            temat: email.subject ?? "",
            tresc: body,
          },
          includeWorkflowData: false,
          outputFields: [
            { name: "imie", type: "text", isRequired: false },
            { name: "usluga", type: "text", isRequired: false },
            { name: "termin", type: "text", isRequired: false },
            { name: "brakuje", type: "text", isRequired: false },
            { name: "szkic", type: "text", isRequired: true },
          ],
        },
      }),
    );

    const r = (ai.data[0] ?? {}) as Record<string, unknown>;
    const draftText = typeof r.szkic === "string" ? r.szkic : "";
    if (!draftText) {
      throw new Error("AI nie zwróciło szkicu odpowiedzi");
    }

    await ctx.step("save-draft-reply", async () =>
      sdk.runAction({
        appKey: GMAIL_APP,
        actionType: "write",
        actionKey: "draft_v2_reply",
        connection: GMAIL_CONNECTION,
        inputs: { thread_id: threadId, body: draftText, body_type: "plain" },
      }),
    );

    return {
      draftSaved: true,
      imie: r.imie ?? null,
      usluga: r.usluga ?? null,
      termin: r.termin ?? null,
      brakuje: r.brakuje ?? null,
      szkic: draftText,
    };
  },
});
