// Poziom: Średni (z AI)
// W dni robocze o 7:30 AI składa krótki plan dnia: dzisiejsze spotkania z kalendarza
// i nieprzeczytane maile z ostatniej doby, a potem wysyła go mailem właścicielowi.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";

const sdk = createZapierSdk();

const GMAIL_APP = "GoogleMailV2CLIAPI";
const GMAIL_CONNECTION = "gmail_main";
const CAL_APP = "GoogleCalendarCLIAPI";
const CAL_CONNECTION = "calendar_main";
const AI_APP = "AICLIAPI";
const OWNER_EMAIL = "m.pachulski94@gmail.com";
const MAX_EMAILS = 15;

type Ev = { summary?: string; location?: string; start?: { dateTime_pretty?: string; date_pretty?: string } };
type Mail = { subject?: string; from?: { name?: string; email?: string } };

export default defineDurable({
  name: "poranny-brief",
  run: async (ctx) => {
    const events = await ctx.step("find-todays-events", async () =>
      sdk.runAction({
        appKey: CAL_APP,
        actionType: "search",
        actionKey: "event_v2",
        connection: CAL_CONNECTION,
        inputs: { calendarid: OWNER_EMAIL, end_time: "now", start_time: "+17 hours", ordering: "startTime" },
      }),
    );

    const mails = await ctx.step("find-unread-emails", async () =>
      sdk.runAction({
        appKey: GMAIL_APP,
        actionType: "search",
        actionKey: "message",
        connection: GMAIL_CONNECTION,
        inputs: { query: "in:inbox is:unread newer_than:1d -category:promotions -category:social" },
      }),
    );

    // Do AI trafiają tylko tytuły, godziny i nadawcy, bez treści maili.
    const eventLines = (events.data as Ev[]).map(
      (e) => `- ${e.start?.dateTime_pretty ?? e.start?.date_pretty ?? "?"}: ${e.summary ?? "(bez tytułu)"}${e.location ? ` (${e.location})` : ""}`,
    );
    const mailLines = (mails.data as Mail[])
      .slice(0, MAX_EMAILS)
      .map((m) => `- ${m.from?.name || m.from?.email || "?"}: ${m.subject ?? "(bez tematu)"}`);

    const ai = await ctx.step("write-brief", async () =>
      sdk.runAction({
        appKey: AI_APP,
        actionType: "write",
        actionKey: "get_completion",
        inputs: {
          model_id: "standard/auto",
          authentication_id: "0",
          instructions:
            "Napisz po polsku krótki plan dnia (maks. 150 słów) w trzech częściach: " +
            "1) Spotkania dziś (godzina i tytuł, w kolejności). " +
            "2) Maile, które wyglądają na prośbę od człowieka i czekają na odpowiedź; pomiń newslettery, oferty pracy, powiadomienia i alerty. " +
            "3) Jedno zdanie: od czego zacząć dzień. Opieraj się tylko na podanych listach, niczego nie dopisuj. " +
            "Nie podawaj kwot, numerów spraw ani danych finansowych z tytułów maili.",
          inputFields: {
            spotkania: eventLines.join("\n") || "brak spotkań",
            maile: mailLines.join("\n") || "brak nieprzeczytanych maili",
          },
          includeWorkflowData: false,
          outputFields: [{ name: "brief", type: "text", isRequired: true }],
        },
      }),
    );

    const brief = String((ai.data[0] as Record<string, unknown>)?.brief ?? "");
    if (!brief) throw new Error("AI nie zwróciło planu dnia");

    await ctx.step("send-brief-email", async () =>
      sdk.runAction({
        appKey: GMAIL_APP,
        actionType: "write",
        actionKey: "message",
        connection: GMAIL_CONNECTION,
        inputs: { to: [OWNER_EMAIL], subject: "Plan dnia", body: brief, body_type: "plain" },
      }),
    );

    return { sent: true, events: eventLines.length, emails: mailLines.length, brief };
  },
});
