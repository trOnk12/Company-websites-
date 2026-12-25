---
title: One tap, two trips and three passing tests
date: 2026-12-21
status: budding
review: F75
blocks: [sysdesign/retry-without-charging-twice]
tags: [mobile, AI tools, Playwright]
summary: An AI agent read my Playwright traces. It spotted the changed retry key. The harder bug was hiding behind a key that stayed exactly the same.
---

## The gap

You finish a 7 km drive, tap **Save** once and put your phone away. At the end of the month, your mileage report includes 14 km for that drive. Where would you look first?

Here is the puzzle I gave an AI coding agent. A client sends the trip to a server. A gateway, the machine waiting for the server to answer, reports a timeout. The client tries again. This time it sees “saved”.

```text
First attempt    POST /trips   504   trip-7
Second attempt   POST /trips   200   trip-7
```

Both requests carry the same distance. The last column is a label the client sends to say “these attempts belong to the same action”. The HTTP header for that label in this example is `Idempotency-Key`.

**Predict before scrolling.** How many trips did the server keep? Would you approve a release if every test showed this sequence and passed?

## The click

I ran the same server with two different database rules. Both produced the two lines above. One saved a single trip. The other saved two. You could read those lines perfectly and still have no way to choose the right number.

A `504` tells us the gateway did not get a reply in time. By then the server may already have saved the trip. The label helps only if the server uses it to prevent a second write.

### Follow the first tap

1. The server saves a row for `trip-7`. That write is complete.
2. The test deliberately returns `504` instead of delivering the success message.
3. The second request also says `trip-7`. One server accepts another row. The other has a database rule that allows that key only once.
4. Both servers answer `200 saved`. The phone looks fine in both runs.

The two requests alone do not prove a duplicate. The two stored rows do.

## How I checked it

I used Playwright Test 1.62.1 to send real HTTP requests to a local Node server. Each run started with an empty SQLite database. A third case changed the key on the second attempt. The original test checked the timeout, the successful retry, its response text and the number of requests. **All three tests passed.**

| Run | Keys sent | Server rule | Trips saved |
| --- | --- | --- | --- |
| Lake | 7 then 7 | Accept both | 2 |
| Hill | 7 then 8 | One row per key | 2 |
| Port | 7 then 7 | One row per key | 1 |

The table shortens `trip-7` to `7`. Compare Lake with Port. The client sends exactly the same keys. Only Port has this extra database rule.

```sql
CREATE UNIQUE INDEX one_per_key ON trips(op);
```

Here, `trips` is the table of saved journeys and `op` holds the key. A unique index prevents two rows from sharing a key. The server uses SQLite’s `INSERT OR IGNORE` in every run. Without the index in Lake, the second insert breaks no rule, so SQLite saves another 7 km. With the index in Port, SQLite skips that insert.

Now compare Hill with Port. The database rule stays in place. Hill changes the key, so the database sees two different operations. This time the fix belongs in the client.

### What the AI agent could actually see

Playwright records network events in a file called a trace. Its command-line tool can open that file and inspect individual requests. In the experiment directory, after running the script, try these commands.

```sh
npx playwright trace open weak/trips-hill/trace.zip
npx playwright trace requests --method POST
npx playwright trace request 1
npx playwright trace request 2
npx playwright trace close
```

Compare the two key headers. If you ask for failed requests only, the second request disappears. I tried that filter on Hill. It hid the very request that changed the key.

Two fresh AI sessions got the same three trace files and a question about the statuses, the keys and the final count. One could also read the three database files. I asked both to write `?` whenever they lacked evidence.

- **Trace only.** The agent identified Hill as the only changed key. It returned `?` for all three counts. For Lake it explained, “Both used trip-7. The trace shows no stored count or proof of deduplication.”
- **Trace and read-only SQL.** The other agent returned `2, 2, 1`. For Lake it found two separate 7 km rows with the same key.

The first answer was good debugging. A guess of “one” for a stable key would have been right in Port and wrong in Lake. The extra evidence settled a question the client could not answer.

### Turn the finding into a failing test

After both requests, the script closes the server and opens the same file through a new read-only database connection. Add one assertion to the existing test.

```js
expect(trips).toHaveLength(1);
```

Now Lake and Hill fail. Port passes. This count works because there is one driver, one tap and an empty database. In a shared test system, check the exact driver, operation, distance and returned receipt. A single row belonging to somebody else could pass a count check.

### Where I would put the key in KMP

Imagine the Android and iOS apps share a Kotlin Multiplatform queue. When the driver taps Save, write a pending trip to durable storage with its key. A background worker can load that record again after the app is killed.

```kotlin
data class PendingTrip(val key: String, val km: Int)

// Run on the original tap.
val trip = PendingTrip(newKey(), 7)
queue.save(trip)

// Run on every delivery attempt.
val pending = queue.loadNext()
api.send(pending.key, pending.km)
```

This is a design sketch. Move `newKey()` inside the worker and the next attempt can look like Hill. A genuinely new trip needs a new key even if the distance is also 7 km.

On the server, tie the key to the authenticated account and record it together with the change in one transaction. Reuse the saved result when the same action returns. Reject a different payload under the old key. The toy server exercises only the one-account, fixed-payload case. Ktor can decide when to retry. The client and server still have to agree on what counts as the same action.

### Can the total be right while a trip is missing?

[Inspect a 14 km report](https://pachulski.dev/labs/missing-trip/). A second SQLite experiment adds a real drive home. The report passes both checks, two trips and 14 km. Open the saved rows and change one letter in the retry sequence to recover the drive home in a fresh run.

### Run it yourself

In a fresh folder, copy the three `.cjs` files from the [experiment directory](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/mobile-retry). With Node 24, run the following.

```sh
npm init -y
npm install --save-exact playwright@1.62.1
node replay.cjs
```

No browser or AI key is required to reproduce the HTTP and database results. The script runs both test suites, expects two deliberate failures in the second and writes `observed.json`. In a copy, change the Lake entry in `trips.spec.cjs` to `['lake', false, true]`. The strict test for Lake should now pass. The replay script will complain because its expected failure no longer exists.

**Limits.** This simulated the timeout after a committed write. No native app, radio, real gateway or KMP runtime was involved. The first AI check used two short text summaries. The follow-up used two new sessions with tools. These four observations illustrate an evidence gap. They cannot rank models or estimate how often a bug occurs. The [prompts and replies](https://github.com/trOnk12/Company-websites-/blob/main/_learning/experiments/mobile-retry/reviews.md) are separate from the repeatable software tests.

## Check yourself

- Both attempts used the same key. Which run proves that this is insufficient?::Lake. The server accepted a second row under the same key.
- Why would filtering the trace to failed requests hide a client bug?::Hill changed its key on the successful retry. The failed request alone shows only the original key.
- A driver takes two real trips of 7 km each. Should the app reuse the key?::No. The key belongs to one intended save. Each new tap for a new trip needs a separate identity.
- Which extra observation could replace direct SQL in a black-box test?::Read the authoritative trip history for the test account and verify the actual entries. Allow for any documented delay before treating a missing entry as final.

## Sources

- [Playwright release notes for the trace CLI](https://playwright.dev/docs/release-notes#version-159)
- [The Playwright feature request for LLM-assisted trace debugging](https://github.com/microsoft/playwright/issues/38936)
- [SQLite conflict handling for INSERT OR IGNORE](https://www.sqlite.org/lang_conflict.html)
- [HTTP 504 and gateway timeouts](https://www.rfc-editor.org/rfc/rfc9110.html#section-15.6.5)
- [Ktor client retry configuration](https://ktor.io/docs/client-request-retry.html)
- [Android guidance on queued writes](https://developer.android.com/topic/architecture/data-layer/offline-first)
- [One production example of idempotency keys and parameter checks](https://docs.stripe.com/api/idempotent_requests)
- [Recorded test evidence and versions](https://github.com/trOnk12/Company-websites-/blob/main/_learning/experiments/mobile-retry/observed.json)
