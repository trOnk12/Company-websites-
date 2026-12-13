// Poziom: Podstawy — dla salonów, gabinetów, usług
// Gdy w kalendarzu skończy się wydarzenie z „Wizyta” w tytule, każdy gość dostaje krótkie
// podziękowanie z prośbą o opinię w Google. Właściciel kalendarza nie dostaje kopii.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";
import { z } from "zod";

const sdk = createZapierSdk();

const GMAIL_CONNECTION = "gmail_main";
const OWNER_EMAIL = "m.pachulski94@gmail.com";
const KEYWORD = "wizyta";
// Link do wystawienia opinii z wizytówki Google (Wizytówka → „Poproś o opinie”). Pusty = zdanie bez linku.
const REVIEW_LINK = "";

const EventSchema = z
  .object({
    summary: z.string().nullable().optional(),
    attendees: z
      .array(z.object({ email: z.string().nullable().optional(), self: z.boolean().nullable().optional() }).loose())
      .nullable()
      .optional(),
    attendee_emails: z.string().nullable().optional(),
  })
  .loose();

export default defineDurable({
  name: "po-wizycie-prosba-o-opinie",
  inputSchema: EventSchema,
  run: async (ctx, rawInput) => {
    const ev = EventSchema.parse(rawInput ?? {});
    const title = ev.summary ?? "";
    if (!title.toLowerCase().includes(KEYWORD)) return { skipped: true, reason: "to-nie-wizyta" };

    const fromList = (ev.attendees ?? []).filter((a) => !a.self).map((a) => a.email ?? "");
    const fromString = (ev.attendee_emails ?? "").split(",");
    const guests = [...new Set([...fromList, ...fromString].map((e) => e.trim().toLowerCase()))].filter(
      (e) => e.includes("@") && e !== OWNER_EMAIL,
    );
    if (guests.length === 0) return { skipped: true, reason: "brak-gosci" };

    const body = [
      "Dzień dobry,",
      "",
      "dziękuję za dzisiejszą wizytę!",
      REVIEW_LINK
        ? `Jeśli ma Pani/Pan minutę, będę bardzo wdzięczny za krótką opinię w Google: ${REVIEW_LINK}`
        : "Jeśli ma Pani/Pan minutę, będę bardzo wdzięczny za krótką opinię w Google. To bardzo pomaga małej firmie.",
      "",
      "Pozdrawiam serdecznie,",
      "Mateusz",
    ].join("\n");

    await ctx.step("send-thank-you", async () =>
      sdk.runAction({
        appKey: "GoogleMailV2CLIAPI",
        actionType: "write",
        actionKey: "message",
        connection: GMAIL_CONNECTION,
        inputs: { to: guests, subject: "Dziękuję za wizytę", body, body_type: "plain" },
      }),
    );

    return { sent: true, to: guests };
  },
});
