// Poziom: Zaawansowany – system dowodów do case studies
// Co poniedziałek rano mierzy ostatnie 7 dni i zapisuje jeden wiersz w Notion „Pomiary efektu”:
// zapytania od firm, maile o korepetycjach, mediana czasu pierwszej odpowiedzi, wątki bez odpowiedzi,
// opinie i średnia w wizytówce Google, wizyty i lekcje w kalendarzu.
// Liczy kod, nie AI. Błąd jednego źródła nie zatrzymuje pomiaru: trafia do kolumny „Uwagi”.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";

const sdk = createZapierSdk();

const OWNER = "m.pachulski94";
const MEASUREMENTS = "4355c33d-95bb-814f-8b7e-000b3ae08e9f"; // Notion: „Pomiary efektu (klient zero)”
const GBP_LOCATION = "220776098037269839";
const NOT_PROMO = "-category:promotions -category:social -category:forums";
const BUSINESS_Q = `in:inbox -from:me newer_than:7d ${NOT_PROMO} (subject:zapytanie OR subject:wycena OR subject:rezerwacja OR subject:współpraca OR to:m.pachulski94+wywiad@gmail.com)`;
const TUTORING_Q = `in:inbox -from:me newer_than:7d ${NOT_PROMO} (korepetycje OR korepetycji OR korepetytor OR "lekcja próbna")`;
const EVENT_RE = /wizyt|lekcj|korepetycj/i;
const MAX_THREADS = 25;

type Header = { name?: string; value?: string };
type Msg = { internalDate?: string; payload?: { headers?: Header[] } };

async function getJson(url: string, connection: string): Promise<{ ok: boolean; status: number; body: any }> {
  const res = await sdk.fetch(url, { connection, method: "GET" });
  let body: any = null;
  try {
    body = await res.json();
  } catch {
    body = null;
  }
  return { ok: res.ok, status: res.status, body };
}

const gmailUrl = (path: string, params: Record<string, string>) =>
  `https://gmail.googleapis.com/gmail/v1/users/me/${path}?${new URLSearchParams(params).toString()}`;

export default defineDurable({
  name: "pomiar-efektu",
  run: async (ctx) => {
    const now = await ctx.step("capture-week", async () => {
      const d = new Date();
      // Tydzień ISO, np. 2026-W51
      const t = new Date(Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate()));
      const day = t.getUTCDay() || 7;
      t.setUTCDate(t.getUTCDate() + 4 - day);
      const yearStart = new Date(Date.UTC(t.getUTCFullYear(), 0, 1));
      const week = Math.ceil(((t.getTime() - yearStart.getTime()) / 86400000 + 1) / 7);
      return {
        label: `${t.getUTCFullYear()}-W${String(week).padStart(2, "0")}`,
        date: d.toISOString().slice(0, 10),
        from: new Date(d.getTime() - 7 * 86400000).toISOString(),
        to: d.toISOString(),
      };
    });

    const inbox = await ctx.step("measure-inbox", async () => {
      try {
        const tutoring = await getJson(gmailUrl("threads", { q: TUTORING_Q, maxResults: "100" }), "gmail_main");
        const business = await getJson(gmailUrl("threads", { q: BUSINESS_Q, maxResults: String(MAX_THREADS) }), "gmail_main");
        if (!business.ok || !tutoring.ok) return { error: `Gmail HTTP ${business.status}/${tutoring.status}` };
        const threads: { id: string }[] = business.body?.threads ?? [];
        const delays: number[] = [];
        let unanswered = 0;
        for (const th of threads) {
          const t = await getJson(gmailUrl(`threads/${th.id}`, { format: "metadata", metadataHeaders: "From" }), "gmail_main");
          const msgs: Msg[] = (t.body?.messages ?? []).slice().sort((a: Msg, b: Msg) => Number(a.internalDate) - Number(b.internalDate));
          const from = (m: Msg) => (m.payload?.headers ?? []).find((h) => h.name?.toLowerCase() === "from")?.value ?? "";
          const firstIn = msgs.find((m) => !from(m).includes(OWNER));
          if (!firstIn) continue;
          const reply = msgs.find((m) => from(m).includes(OWNER) && Number(m.internalDate) > Number(firstIn.internalDate));
          if (reply) delays.push((Number(reply.internalDate) - Number(firstIn.internalDate)) / 3600000);
          else unanswered += 1;
        }
        delays.sort((a, b) => a - b);
        const median = delays.length
          ? delays.length % 2 ? delays[(delays.length - 1) / 2] : (delays[delays.length / 2 - 1] + delays[delays.length / 2]) / 2
          : null;
        return {
          business: threads.length,
          tutoring: (tutoring.body?.threads ?? []).length,
          medianHours: median === null ? null : Math.round(median * 10) / 10,
          answered: delays.length,
          unanswered,
        };
      } catch (e) {
        return { error: `Gmail: ${(e as Error).message}` };
      }
    });

    const reviews = await ctx.step("measure-google-reviews", async () => {
      try {
        const r = await getJson(`https://mybusiness.googleapis.com/v4/accounts/-/locations/${GBP_LOCATION}/reviews`, "gbp_main");
        if (!r.ok) return { error: `Wizytówka HTTP ${r.status}` };
        return { count: Number(r.body?.totalReviewCount ?? 0), average: r.body?.averageRating ?? null };
      } catch (e) {
        return { error: `Wizytówka: ${(e as Error).message}` };
      }
    });

    const visits = await ctx.step("measure-calendar", async () => {
      try {
        const q = new URLSearchParams({ timeMin: now.from, timeMax: now.to, singleEvents: "true", maxResults: "250" });
        const r = await getJson(`https://www.googleapis.com/calendar/v3/calendars/primary/events?${q.toString()}`, "calendar_main");
        if (!r.ok) return { error: `Kalendarz HTTP ${r.status}` };
        const items: { summary?: string; status?: string }[] = r.body?.items ?? [];
        return { count: items.filter((e) => e.status !== "cancelled" && EVENT_RE.test(e.summary ?? "")).length };
      } catch (e) {
        return { error: `Kalendarz: ${(e as Error).message}` };
      }
    });

    const notes = [
      "error" in inbox ? inbox.error : `odpowiedziane ${inbox.answered}`,
      "error" in reviews ? reviews.error : "",
      "error" in visits ? visits.error : "",
      `okno: ${now.from.slice(0, 10)} – ${now.to.slice(0, 10)}`,
    ].filter(Boolean).join("; ");
    const num = (v: unknown) => (typeof v === "number" && Number.isFinite(v) ? String(v) : undefined);
    const inputs: Record<string, unknown> = {
      datasource: MEASUREMENTS,
      template_mode: "none",
      use_zapier_datetime_fields: "false",
      "properties|||Tydzień|||title": now.label,
      "properties|||Data pomiaru|||date__start": now.date,
      "properties|||Uwagi|||rich_text": notes,
    };
    const set = (key: string, v: unknown) => {
      const s = num(v);
      if (s !== undefined) inputs[`properties|||${key}|||number`] = s;
    };
    if (!("error" in inbox)) {
      set("Zapytania firm", inbox.business);
      set("Maile o korepetycjach", inbox.tutoring);
      set("Mediana 1. odpowiedzi (h)", inbox.medianHours);
      set("Bez odpowiedzi", inbox.unanswered);
    }
    if (!("error" in reviews)) {
      set("Opinie Google", reviews.count);
      set("Średnia ocena", reviews.average);
    }
    if (!("error" in visits)) set("Wizyty i lekcje", visits.count);

    const row = await ctx.step("save-measurement", async () =>
      sdk.runAction({
        appKey: "NotionCLIAPI",
        actionType: "write",
        actionKey: "create_database_item",
        connection: "notion_main",
        inputs,
      }),
    );
    return { week: now.label, inbox, reviews, visits, notionUrl: ((row.data[0] ?? {}) as { url?: string }).url ?? null };
  },
});
