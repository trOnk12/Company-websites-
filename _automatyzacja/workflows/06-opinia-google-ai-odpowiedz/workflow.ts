// Poziom: Średni (z AI)
// Nowa opinia w wizytówce Google → AI pisze odpowiedź w tonie firmy → właściciel dostaje maila
// z opinią i gotową odpowiedzią do wklejenia. Nic nie jest publikowane automatycznie.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";
import { z } from "zod";

const sdk = createZapierSdk();

const GMAIL_CONNECTION = "gmail_main";
const OWNER_EMAIL = "m.pachulski94@gmail.com";
const BUSINESS = "Mateusz Pachulski, nauka AI i automatyzacje dla małych firm (Wschowa i zdalnie). Ton: ciepły, konkretny, po polsku.";
const STARS: Record<string, number> = { ONE: 1, TWO: 2, THREE: 3, FOUR: 4, FIVE: 5 };

const ReviewSchema = z
  .object({
    reviewer: z.object({ displayName: z.string().nullable().optional() }).loose().nullable().optional(),
    comment: z.string().nullable().optional(),
    starRating: z.string().nullable().optional(),
    numberRating: z.string().nullable().optional(),
  })
  .loose();

export default defineDurable({
  name: "opinia-google-ai-odpowiedz",
  inputSchema: ReviewSchema,
  run: async (ctx, rawInput) => {
    const rv = ReviewSchema.parse(rawInput ?? {});
    const who = rv.reviewer?.displayName ?? "Klient";
    const stars = Number(rv.numberRating ?? "") || STARS[rv.starRating ?? ""] || 0;
    const comment = (rv.comment ?? "").trim();

    const ai = await ctx.step("write-review-reply", async () =>
      sdk.runAction({
        appKey: "AICLIAPI",
        actionType: "write",
        actionKey: "get_completion",
        inputs: {
          model_id: "standard/auto",
          authentication_id: "0",
          instructions:
            "Napisz publiczną odpowiedź firmy na opinię w Google (maks. 60 słów, po polsku). " +
            "Podziękuj z imienia. Przy 4-5 gwiazdkach odnieś się do konkretu z opinii. " +
            "Przy 1-3 gwiazdkach przeproś bez tłumaczenia się, nie podawaj szczegółów sprawy publicznie i zaproś do kontaktu prywatnie. " +
            "Nie obiecuj zniżek ani rekompensat. Podpisz się jako Mateusz. " +
            "Pole odpowiedz zawiera WYŁĄCZNIE tekst do publikacji pod opinią, bez komentarzy dla właściciela. " +
            "W polu pilne zaznacz tak, jeśli opinia wymaga osobistej reakcji właściciela.",
          inputFields: { firma: BUSINESS, autor: who, gwiazdki: String(stars || "brak"), opinia: comment || "(sama ocena, bez komentarza)" },
          includeWorkflowData: false,
          outputFields: [
            { name: "odpowiedz", type: "text", isRequired: true },
            { name: "pilne", type: "category_single", options: ["tak", "nie"], isRequired: true },
          ],
        },
      }),
    );
    const r = (ai.data[0] ?? {}) as Record<string, unknown>;
    const reply = String(r.odpowiedz ?? "");
    if (!reply) throw new Error("AI nie zwróciło odpowiedzi");
    const urgent = String(r.pilne ?? "nie") === "tak" || (stars > 0 && stars <= 3);

    await ctx.step("email-owner", async () =>
      sdk.runAction({
        appKey: "GoogleMailV2CLIAPI",
        actionType: "write",
        actionKey: "message",
        connection: GMAIL_CONNECTION,
        inputs: {
          to: [OWNER_EMAIL],
          subject: `${urgent ? "[PILNE] " : ""}Nowa opinia Google: ${stars || "?"}★ od ${who}`,
          body: [
            `Opinia (${stars || "?"}★) od ${who}:`,
            comment || "(bez komentarza)",
            "",
            "Proponowana odpowiedź (skopiuj do wizytówki Google):",
            reply,
          ].join("\n"),
          body_type: "plain",
        },
      }),
    );

    return { stars, urgent, reply };
  },
});
