// Poziom: Zaawansowany — raport z kilku aplikacji
// W poniedziałek o 8:00: spotkania z kalendarza (zeszły i ten tydzień), stan kalendarza treści w Notion
// i liczba zapisanych w MailerLite → AI pisze krótki raport z 3 wnioskami → mail do właściciela.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";

const sdk = createZapierSdk();

const OWNER_EMAIL = "m.pachulski94@gmail.com";
const DATASOURCE_ID = "4355c33d-95bb-810a-84ae-000b1ad1c298"; // Notion: „Kalendarz treści (demo automatyzacji)”
const MAILERLITE_GROUP = "Klienci – demo automatyzacji";

type Ev = { summary?: string; start?: { dateTime_pretty?: string; date_pretty?: string } };
// Zapytanie do Notion zwraca surowy format API: Status to obiekt { select: { name } }.
type Item = { properties?: { Status?: string | { select?: { name?: string } | null } } };
type Group = { active_count?: number; name?: string };

export default defineDurable({
  name: "raport-tygodniowy",
  run: async (ctx) => {
    const lastWeek = await ctx.step("find-last-week-events", async () =>
      sdk.runAction({
        appKey: "GoogleCalendarCLIAPI",
        actionType: "search",
        actionKey: "event_v2",
        connection: "calendar_main",
        inputs: { calendarid: OWNER_EMAIL, end_time: "-7 days", start_time: "now", ordering: "startTime" },
      }),
    );
    const thisWeek = await ctx.step("find-this-week-events", async () =>
      sdk.runAction({
        appKey: "GoogleCalendarCLIAPI",
        actionType: "search",
        actionKey: "event_v2",
        connection: "calendar_main",
        inputs: { calendarid: OWNER_EMAIL, end_time: "now", start_time: "+7 days", ordering: "startTime" },
      }),
    );
    const content = await ctx.step("query-content-calendar", async () =>
      sdk.runAction({
        appKey: "NotionCLIAPI",
        actionType: "search",
        actionKey: "query_database_advanced",
        connection: "notion_main",
        inputs: { datasource: DATASOURCE_ID },
      }),
    );
    const group = await ctx.step("find-mailerlite-group", async () =>
      sdk.runAction({
        appKey: "MailerLiteV2CLIAPI",
        actionType: "search",
        actionKey: "find_group",
        connection: "mailerlite_main",
        inputs: { name: MAILERLITE_GROUP },
      }),
    );

    // Liczenie i listy: bez AI, żeby liczby były dokładne.
    const fmt = (e: Ev) => `- ${e.start?.dateTime_pretty ?? e.start?.date_pretty ?? "?"}: ${e.summary ?? "(bez tytułu)"}`;
    const last = (lastWeek.data as Ev[]).map(fmt);
    const next = (thisWeek.data as Ev[]).map(fmt);
    const byStatus: Record<string, number> = {};
    for (const it of content.data as Item[]) {
      const raw = it.properties?.Status;
      const s = (typeof raw === "string" ? raw : raw?.select?.name) ?? "bez statusu";
      byStatus[s] = (byStatus[s] ?? 0) + 1;
    }
    const g = (group.data[0] ?? {}) as Group;
    const subscribers = g.active_count ?? 0;
    const facts = [
      `Spotkania w zeszłym tygodniu: ${last.length}`,
      `Spotkania w tym tygodniu: ${next.length}`,
      `Kalendarz treści: ${Object.entries(byStatus).map(([k, v]) => `${k} ${v}`).join(", ") || "pusty"}`,
      `Zapisani w MailerLite (${MAILERLITE_GROUP}): ${subscribers}`,
    ].join("\n");

    const ai = await ctx.step("write-weekly-summary", async () =>
      sdk.runAction({
        appKey: "AICLIAPI",
        actionType: "write",
        actionKey: "get_completion",
        inputs: {
          model_id: "standard/auto",
          authentication_id: "0",
          instructions:
            "Na podstawie liczb i list napisz po polsku 3 krótkie wnioski na ten tydzień (każdy 1 zdanie, konkretny). " +
            "Nie zmieniaj liczb i nie dodawaj nowych. Pomiń wydarzenia prywatne w komentarzu, mów tylko o pracy i treściach.",
          inputFields: { liczby: facts, ten_tydzien: next.join("\n") || "brak" },
          includeWorkflowData: false,
          outputFields: [{ name: "wnioski", type: "text", isRequired: true }],
        },
      }),
    );
    const insights = String((ai.data[0] as Record<string, unknown>)?.wnioski ?? "");

    const body = ["Raport tygodniowy", "", facts, "", "Ten tydzień:", next.join("\n") || "brak spotkań", "", "Wnioski:", insights].join("\n");
    await ctx.step("send-report", async () =>
      sdk.runAction({
        appKey: "GoogleMailV2CLIAPI",
        actionType: "write",
        actionKey: "message",
        connection: "gmail_main",
        inputs: { to: [OWNER_EMAIL], subject: "Raport tygodniowy", body, body_type: "plain" },
      }),
    );

    return { lastWeek: last.length, thisWeek: next.length, byStatus, subscribers, insights };
  },
});
