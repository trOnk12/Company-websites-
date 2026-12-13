// Poziom: Podstawy
// Dzień przed wydarzeniem, które ma „Wizyta” w tytule, każdy gość dostaje mail z przypomnieniem
// (godzina, miejsce, opis). Właściciel kalendarza nie dostaje kopii.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";
import { z } from "zod";

const sdk = createZapierSdk();

const GMAIL_APP = "GoogleMailV2CLIAPI";
const GMAIL_CONNECTION = "gmail_main";
const OWNER_EMAIL = "m.pachulski94@gmail.com";

const EventSchema = z
  .object({
    summary: z.string().nullable().optional(),
    description: z.string().nullable().optional(),
    location: z.string().nullable().optional(),
    htmlLink: z.string().nullable().optional(),
    start: z
      .object({
        dateTime: z.string().nullable().optional(),
        timeZone: z.string().nullable().optional(),
        date_pretty: z.string().nullable().optional(),
        time_pretty: z.string().nullable().optional(),
        dateTime_pretty: z.string().nullable().optional(),
      })
      .loose()
      .nullable()
      .optional(),
    attendees: z
      .array(z.object({ email: z.string().nullable().optional(), self: z.boolean().nullable().optional() }).loose())
      .nullable()
      .optional(),
    attendee_emails: z.string().nullable().optional(),
  })
  .loose();

export default defineDurable({
  name: "przypomnienie-o-wizycie",
  inputSchema: EventSchema,
  run: async (ctx, rawInput) => {
    const ev = EventSchema.parse(rawInput ?? {});

    // Zbierz gości z obu pól, bez właściciela kalendarza i bez duplikatów.
    const fromList = (ev.attendees ?? []).filter((a) => !a.self).map((a) => a.email ?? "");
    const fromString = (ev.attendee_emails ?? "").split(",");
    const guests = [...new Set([...fromList, ...fromString].map((e) => e.trim().toLowerCase()))].filter(
      (e) => e.includes("@") && e !== OWNER_EMAIL,
    );

    if (guests.length === 0) {
      return { skipped: true, reason: "brak-gosci" };
    }

    const title = ev.summary ?? "Wizyta";
    // Polski format daty, np. „poniedziałek, 14 grudnia 2026 o 12:15”. Date musi być w kroku.
    const startIso = ev.start?.dateTime ?? "";
    const when = await ctx.step("format-start-time", async () =>
      startIso
        ? new Date(startIso).toLocaleString("pl-PL", {
            timeZone: ev.start?.timeZone ?? "Europe/Warsaw",
            weekday: "long",
            day: "numeric",
            month: "long",
            hour: "2-digit",
            minute: "2-digit",
          })
        : (ev.start?.dateTime_pretty ?? ev.start?.date_pretty ?? "jutro"),
    );
    const lines = [
      "Dzień dobry,",
      "",
      `przypominam o jutrzejszym spotkaniu: ${title}.`,
      `Termin: ${when}`,
      ev.location ? `Miejsce: ${ev.location}` : null,
      ev.description ? `\nSzczegóły:\n${ev.description}` : null,
      "",
      "Jeśli coś się zmieniło, proszę po prostu odpisać na tego maila.",
      "",
      "Do zobaczenia!",
    ].filter((l): l is string => l !== null);

    const sent = await ctx.step("send-reminder-email", async () =>
      sdk.runAction({
        appKey: GMAIL_APP,
        actionType: "write",
        actionKey: "message",
        connection: GMAIL_CONNECTION,
        inputs: {
          to: guests,
          subject: `Przypomnienie: ${title} – ${when}`,
          body: lines.join("\n"),
          body_type: "plain",
        },
      }),
    );

    return { sent: true, to: guests, messageId: (sent.data[0] as { id?: string } | undefined)?.id ?? null };
  },
});
