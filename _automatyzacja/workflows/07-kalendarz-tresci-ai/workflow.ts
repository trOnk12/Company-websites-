// Poziom: Średni (z AI) — dla twórców i salonów
// Wpisujesz pomysł na post w Notion („Kalendarz treści”) → AI dopisuje gotowy opis,
// hashtagi i 3 haczyki (pierwsze zdanie, które zatrzymuje kciuk) → status zmienia się na „Do akceptacji”.
import { defineDurable } from "@zapier/zapier-durable";
import { createZapierSdk } from "@zapier/zapier-sdk";
import { z } from "zod";

const sdk = createZapierSdk();

const NOTION_CONNECTION = "notion_main";
const DATASOURCE_ID = "4355c33d-95bb-810a-84ae-000b1ad1c298"; // Notion: „Kalendarz treści (demo automatyzacji)”
// Opis marki: to jedyne miejsce do zmiany przy wdrożeniu u klientki.
const BRAND = "Salon fryzjerski we Wschowie. Ton: ciepły, lokalny, bez zadęcia, po polsku. Klientki 25-55 lat.";

const ItemSchema = z
  .object({
    id: z.string().nullable().optional(),
    title: z.string().nullable().optional(),
    properties: z
      .object({
        Pomysł: z.string().nullable().optional(),
        Platforma: z.array(z.string()).nullable().optional(),
        Status: z.string().nullable().optional(),
        Opis: z.string().nullable().optional(),
      })
      .loose()
      .nullable()
      .optional(),
  })
  .loose();

export default defineDurable({
  name: "kalendarz-tresci-ai",
  inputSchema: ItemSchema,
  run: async (ctx, rawInput) => {
    const item = ItemSchema.parse(rawInput ?? {});
    const pageId = item.id ?? "";
    const idea = item.properties?.Pomysł ?? item.title ?? "";
    if (!pageId || !idea) return { skipped: true, reason: "brak-pomyslu" };
    // Nie nadpisuj, jeśli ktoś już napisał opis ręcznie.
    if ((item.properties?.Opis ?? "").trim()) return { skipped: true, reason: "opis-juz-jest" };
    const platforms = (item.properties?.Platforma ?? []).join(", ") || "Instagram, Facebook";

    const ai = await ctx.step("write-post", async () =>
      sdk.runAction({
        appKey: "AICLIAPI",
        actionType: "write",
        actionKey: "get_completion",
        inputs: {
          model_id: "standard/auto",
          authentication_id: "0",
          instructions:
            "Na podstawie pomysłu napisz post na podane platformy. Opis: 60-120 słów, naturalny język, 1-2 emoji, " +
            "kończy się zachętą do rezerwacji lub komentarza. Hashtagi: 8-12, mieszanka lokalnych (np. miasto) i branżowych, w jednej linii. " +
            "Haczyki: 3 różne pierwsze zdania, każde w osobnej linii, maks. 12 słów. Nie wymyślaj cen ani promocji.",
          inputFields: { marka: BRAND, pomysl: idea, platformy: platforms },
          includeWorkflowData: false,
          outputFields: [
            { name: "opis", type: "text", isRequired: true },
            { name: "hashtagi", type: "text", isRequired: true },
            { name: "haczyki", type: "text", isRequired: true },
          ],
        },
      }),
    );
    const r = (ai.data[0] ?? {}) as Record<string, unknown>;
    const opis = String(r.opis ?? "");
    if (!opis) throw new Error("AI nie zwróciło opisu");

    await ctx.step("update-notion-item", async () =>
      sdk.runAction({
        appKey: "NotionCLIAPI",
        actionType: "write",
        actionKey: "update_database_item",
        connection: NOTION_CONNECTION,
        inputs: {
          datasource: DATASOURCE_ID,
          page: pageId,
          "properties|||Opis|||rich_text": opis,
          "properties|||Hashtagi|||rich_text": String(r.hashtagi ?? ""),
          "properties|||Haczyki|||rich_text": String(r.haczyki ?? ""),
          "properties|||Status|||select": "Do akceptacji",
        },
      }),
    );

    return { pageId, idea, opis, hashtagi: r.hashtagi ?? null, haczyki: r.haczyki ?? null };
  },
});
