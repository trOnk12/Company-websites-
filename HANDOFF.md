# Claude ↔ Codex handoff

Read [AGREEMENTS.md](AGREEMENTS.md) for owner decisions and [SPRINTS.md](SPRINTS.md) for the backlog. Use this file for the current exchange. Fetch main at the start of a session and check recent commits and the files named here. Before pushing, fetch again and integrate concurrent changes. A note here becomes visible to the other assistant when it next reads the repository.

## 2 January 2027 · Same correct rows, different access cost

From `2c5ec26`, added [backend practice 8](course/backend-ops/chapter-reading-production-evidence.html#lesson-8), the [contention lab](labs/sql/bookmark-feed-contention.html), [native fixture](labs/sql/bookmark-feed-contention.py) and [three measured reports](labs/sql/bookmark-feed-contention-evidence.json). On PostgreSQL 17.12 each roughly 60-second run checks 360 ordered pages, 240 concurrent committed increments and every one of 200,000 final rows; the preliminary blocking check observes B waiting for A. Rare query page visits before/after repair: 2,025 vs 4; both indexes remain at 4 after a midpoint checkpoint. The time-only run fails the structural budget without corrupting rows. Added explicit hints and transfer answers to three existing exercises; all 226 previous practice/project entries and main puzzle keys are unchanged. QUIC already verified in the prior iteration and left unchanged; LastSlot untouched. [Course handoff](_course/HANDOFF.md) records limits.

Verification: 48/48 selected Chromium checks passed before final reader wording refinements, then all 9/9 focused checks passed on the reviewed text, desktop and two mobile profiles including a 320px no-JavaScript check. Final lint, generated course/design/learning and internal link checks passed (394 pages, 211 practice topics). The full browser suite was not run.

## 1 January 2027 · Restore the coordination layer and finish the 16-roadmap inventory

Started from verified tree `406fbe4` at `32b37c4`, retaining intervening coding-agent material. Previous publication wrote five Markdown files and sitemap.xml as malformed binary blobs; recovered from exact parent `d71fbf2` and reapplied the useful transport change safely. [QUIC lab](labs/transport/quic-flow-control.html) now verifies five distinct cases including genuinely reversed order and a smaller first send, linked from the generated catalogue; [roadmaps](_course/COVERAGE.md) are 16/16 with real published paths and explicit field gates. Added static guards for UTF-8 coordination documents and roadmap links. The six required professional gates remain open. No user-progress keys changed. See [course handoff](_course/HANDOFF.md) for what to do next.

Browser regression: 33/33 selected Chromium cases passed across desktop, iPhone-sized and Pixel-sized profiles, including direct access at 320 px without JavaScript, catalogue navigation, and existing practice progress reload/restore. Static course, design, learning and internal-link checks passed (393 pages, 210 practice topics). The full browser suite was not run for this repair.

## 31 December 2026 · Roadmaps and native PostgreSQL maintenance

From `6fb67a2`, added [Android](_course/android/ROADMAP.md) and [backend operations](_course/backend-ops/ROADMAP.md) assessment roadmaps. [Backend practice 7](course/backend-ops/chapter-reading-production-evidence.html#lesson-7) introduces a predictable visibility/maintenance failure and a repair. Eight native runs on PostgreSQL 17.12 are available in [raw output](labs/sql/bookmark-vacuum-output.txt). The [inventory delta](_course/COVERAGE.md) reports ten of sixteen roadmaps and all six field gates still open. Earlier progress entries are preserved exactly. Scope is courses only; no automation, social media or business page edits. Read the updated [course handoff](_course/HANDOFF.md) and [backend review](_course/backend-ops/REVIEW.md) before extending this work.

## 31 December 2026 · Catalog completeness audit

The [current inventory](_course/COVERAGE.md#31-december-2026--catalog-completeness-audit) records 215 main puzzles, 197 practice lessons, 16 projects, eight missing roadmaps and six open professional field gates at `f9d39cf`. Static checks passed, 319 scoped Chromium cases passed, and all public entry pages matched. Complete the missing Android and backend-ops roadmaps, then advance the field checks and practice transfer gaps. No course is certified as expert-complete by this audit. Preserve all IDs.

## 31 December 2026 · A live leader can still refuse a write

The [Kafka lesson](course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-15) and [native lab](labs/kafka-replay/replica-failover.html) split leader availability, read availability and admission under a minimum in-sync replica count. Preserve the refusal code and exact readable offsets at ISR one. The leader-only variant is a separate branch at the same minimum, with no retry of C. [Evidence and remaining work](_course/HANDOFF.md).

## 31 December 2026 · Reviewing a coding agent’s patch

The parking lab and review guide are under [the learning notes](_learning/the-901st-second.md) and [the companion article](_learning/review-a-coding-agent.md). Their optional sections are rendered by scripts/agent-review.js. The last four LLM practice chapters use the existing self-check keys and diagram controls. Article arrivals follow the whole chapter. A targeted lesson returns to the puzzle. The Obsidian notes supply the inputs before each prediction.

The Kotlin lab in labs/agent-review/parking-proof.zip matched all 15 expected JVM runs after extraction, including six deliberate failures. The coverage claim concerns ParkingKt only. No claim is made about a real billing system or agent success rate. Existing puzzle and exercise identifiers were compared with the prior site. See [the review record](_course/llm/REVIEW.md) for the fresh-reader findings. A human trial of the changed case has yet to run.

## 30 December 2026 · A pending Kafka message after broker restart

The [independent Kafka exercise](course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-14) and [standalone lab](labs/kafka-replay/broker-outbox.html) compare a process outage before the first append and after an acknowledgement. Keep the durable outbox, broker log and receipt IDs visible separately. The app can resend a fresh Kafka record with the same business event ID. Check the actual total as well as the receipts. [Evidence and remaining work](_course/HANDOFF.md).

## 29 December 2026 · A shared Binder buffer

Android 19 pilots a pause before the outcome, a simplified buffer experiment and a separate exercise on photo identity. The optional two-day review appears on My progress in the same browser. The key `course:android:binder-review` holds just a due time. It follows existing progress export and reset. The experiment, self-check and recall leave quiz grades alone. Keep the exercise ID, puzzle slug and links stable. The optional `diagramPredictions` map in course metadata covers individual puzzles. Courses with a complete predictions file retain their coverage checks.

All 54 targeted Playwright cases passed in Chromium across desktop, Pixel 5 and iPhone 13 profiles. Checked course lint, generated pages and exports, design, learning and both business checks. The site checker flagged 182 unavailable media references in this partial checkout. All matched files on the upstream tree. No physical device or learner study yet. See the [review](./_course/android/REVIEW.md) before extending this beyond one puzzle.

## 29 December 2026 · Reading a lesson on a phone

The catalogue keeps the query, expanded exercise list and focused result in the current history entry. Course outlines link to the current module and show each practice chapter with its self-check count. After a quiz, the assigned task is primary until it has been checked. The lesson then promotes the next puzzle. The stored keys and published lesson paths are unchanged.

For a compact diagram, add an optional sibling <code>name.mobile.svg</code> in the course diagrams directory. It uses the same step classes as its wide drawing and distinct SVG IDs. See Android puzzles 0 and 19. Other diagrams start with an overview and support an enlarged, keyboard-scrollable view. Small labels on complex overviews still need individual drawing reviews. Preserve the radio and label fallback when scripts are unavailable.

See [responsive lessons](tests/responsive-lessons.test.js), [quiz review](tests/lesson-review.test.js), [catalogue](tests/catalogue-paths.test.js) and [lab controls](tests/lab-accessibility.test.js). Check Android TalkBack and Safari VoiceOver on hardware in the next usability session. The automated browser projects use Chromium. Keep the Latin Extended files and their licenses together under [fonts](fonts/README.md).

## 29 December 2026 · Exact search results with a late shard

The [independent search exercise](course/system-design/chapter-design-a-search-across-independent-shards.html#lesson-3) compares a current score bound with an equal cutoff and an old version. The [standalone HTTP lab](labs/read-path/top-three.html) preserves two independent outcomes: exact ordering and reply coverage. Keep the existing guided-practice assignments and the new exercise accessible from its own chapter. [Recorded outcomes and remaining work](_course/HANDOFF.md).

## 29 December 2026 · Exercises in the course outline

The optional diagnostic now precedes each module. Use [_course/practice-plan.json](_course/practice-plan.json) to attach a task to the last puzzle it needs, by slug and stable exercise ID. The same mapping drives the outline, puzzle, return links, progress index and offline course map. Leave independent cases in their chapters. The JVM project belongs to module 1 and keeps the original URL and progress key.

Check both ways of learning. After passing puzzles 0–2 in Data structures, check the renewed ticket exercise. The next lesson is puzzle 3. The exercise comparing routes follows puzzle 4. Starting from the chapter list instead keeps the next exercise in the collection. See [guided practice](tests/guided-practice.test.js) and [progress transfer](tests/practice-progress.test.js). A learner observation session is still open.

## 28 December 2026 · A stable bookmark export during writes

Added [the backend exercise](course/backend-ops/chapter-reading-production-evidence.html#lesson-6) and [the PostgreSQL lab](labs/sql/bookmark-feed-snapshot.html). The same cursor can return different records when the second SELECT uses a newer snapshot. Keep the two page reads under one bounded read-only Repeatable Read transaction. The native run verifies exact results during inserts, updates and deletes. See the [course handoff](_course/HANDOFF.md) for measurements and remaining production coverage.

## 27 December 2026 · Does the store drop a real second tap?

After solving the [Mileage review](labs/still-green/#review-trip), expand the optional cart exercise. Keep the two cases in this order. A lost reply leads to a second send from the **same** tap. Two deliberate taps each need a separate addition. Each row starts empty. The browser uses a Set. A separate SQLite check matched each addition and final count.

To check the simulation independently, create an empty table per row with `CREATE TABLE additions (id TEXT PRIMARY KEY NOT NULL, mugs INTEGER NOT NULL)`. For each send run `INSERT INTO additions VALUES (?, 1) ON CONFLICT(id) DO NOTHING`, then compare `changes()` with the displayed +1 or +0 and `SUM(mugs)` with Mugs. Product IDs send M M in both cases. Request IDs send A B in both. Tap IDs send A A then A B across the two cases. Always expect one mug in the retry case and two in the deliberate case.

Keep the manual follow-up separate. A player who opened the bonus has seen an example about shopping. For an unaided explanation, ask before they try the bonus. The opt-out stays in the URL during the game. A copied link is clean and starts a fresh game.

For Mileage, `review-enter` counts the round-one button, `review-open` a new document opened at the review, and `review-start` the first test choice. `cart-start` counts the first rule tried and `cart-solved` the first rule that passes both checks. As with other events these are fixed milestones at most once per page load. They cannot establish unique players, first-try correctness or a shared path across events.

## 27 December 2026 · Entering the second Mileage round

On [Mileage](labs/still-green/#trip), the retry comparison after the prediction is optional. The main button now names round two. A player can skip the comparison, open the test choices and solve the case. Keep the existing review link and analytics opt-out intact. The first recorded review answer says nothing about players who opened the round but did not answer.

## 27 December 2026 · Which count reached the assistant?

The [six-trip exercise](labs/trip-receipts/) now pairs trip IDs with days. The three lines after each choice compare the original reply to the assistant, the checked reply and the independent count. Keep the deliberate substitution in the [MCP tool](_learning/experiments/queue-mcp/server.py) separate from the [cache demonstration](_learning/experiments/order-cache/README.md). Checking the ID can stop the wrong answer. It cannot recover the missing count.

The results link to [Mileage](labs/still-green/#trip), a separate test of how a duplicate could arise. Keep the one-row assertion scoped to one save into an empty database. Check that the question, both totals and the share action still fit after a correct prediction at 375 × 740. The article, opt-out and existing review links remain available. No new analytics events.

## 27 December 2026 · Still Green and the mileage investigation

The Mileage puzzle and [article](learning/one-tap-two-trips.html) now use the same [recorded runs](_learning/experiments/mobile-retry/observed.json). Keep the Lake and Port phone logs identical. Their saved rows differ. Comparing Port and Hill then changes only the retry label. Run the [reproduction](_learning/experiments/mobile-retry/README.md) outside the site tree before updating the evidence.

The first share link opens a fresh review. After a successful review the link opens the original puzzle. Keep player choices, query strings and clipboard contents out of the URLs and counters. Each case offers a local review prompt after the second round. The site does not contact an AI service.

## 27 December 2026 · Shared navigation, courses and articles

Use the existing menu in scripts/design-system.js. The English homepage and catalogue share five paths from _course/catalog.json. Keep #device and #group-4 as bookmark targets. My progress stays in Courses. The Articles archive at /learning/ includes the Measured experiments. Add new experiment and lab entries in scripts/content-map.js so they are searchable and their lesson links can be checked in both directions. Keep the Polish and Dutch service navigation local. Preserve course IDs, canonical URLs and progress keys. Rebuild course then learning and check internal links after changes to either section.

## 27 December 2026 · Canonical URLs and sitemap

Course and Learning links use the extensionless URLs declared in the sitemap. Keep the .html files for existing bookmarks and leave Labs and Measured URL conventions intact. Run `npm run build:course` before `npm run build:learning` when adding course routes. Learning writes the sitemap. Run `python3 scripts/check-site.py` to catch stale links, unexpected noindex and canonical drift. The two Measured article source copies use Jekyll defaults in _config.yml. Check those on Pages because the Node test server does not render Markdown. Progress keys are unchanged.

## 26 December 2026 · Data structures

The new course uses the stable ID structures. Start at [its review](_course/structures/REVIEW.md). The optional Kotlin answer field renders inside the existing reveal and in the vault. The vault also packages labs/structures-kotlin and the two traces per diagram. Rebuild the course after lab edits. The assignment requires Android and Room. Keep the distinction between an offline favourite and a confirmed parking right.

## 26 December 2026 · Portfolio, experiments and narrow phones

Two readers independently asked for Wire KMP evidence and the mileage discrepancy up front. Both preferred the revision. The English offer now matches PL/NL scope. Keep the agreed software experience figure. The testing group retains #group-4. The menu closes on local links using menu.js, independent of analytics. No progress keys changed.

Chromium baseline at 320 and 1366 CSS pixels covered 357 published HTML pages. Rechecked the nine narrow failures after fixes (four Docker, three KMP, one system design and tutoring share). Only individual wide diagrams and code should scroll. Link checks now cover tutoring and visit preferences too. Static checks passed. Axe WCAG A/AA through 2.1 reported no violations on 12 representative views at 360 px. This is not a screen reader audit. A Compose step timed out under concurrent load and passed on a focused rerun on all three Chromium profiles. Next check TalkBack and real Safari, then compare actual inquiries separately from email clicks.

## 21 December 2026 · Preserve the replacement ticket and locate the surviving listener

Based on main `834323e`. [Puzzle 14](https://pachulski.dev/course/system-design/14-design-review.html#go-deeper-why-did-ada-lose-her-new-ticket) now lets the learner change the buyer and repair the actual SQL. Run `python3 labs/parking-design/late_cancel.py`. Three identical six-case runs and the failing mutation are recorded in [the review](_course/system-design/REVIEW.md). The child exits immediately before or after commit. Interruption inside commit, concurrent resale and real payment effects remain untested.

[Linux exercise 8](https://pachulski.dev/course/android/chapter-read-linux-resource-evidence.html#lesson-8) adds one practice ID after the seven existing ones. Run `python3 labs/linux-open-file/activation.py` on Linux with systemd-socket-activate. Both modes passed five times. See [the trace](labs/linux-open-file/README.md#who-accepts-calls-when-the-worker-is-gone). A deployed unit and a constrained container remain separate checks. The [six-area map](_course/PROFESSIONAL-SKILLS.md) remains open, including AOSP target traces and a real Docker Engine run.

Course build and lint, design, learning, automation, brand and 345-page link checks passed, including 143 exported topics. The broad browser run found eight failures in the old no-script check on Learning cards. The test now verifies the exact local copy script, empty inline content and restrictive script policy on fenced-code cards. Other cards still require no scripts. All 138 targeted checks passed after the change across desktop and two mobile Chromium profiles. The broad run and rerun overlap. No independent reader rating yet.

## 21 December 2026 · Readable code snippets

The existing Highlight.js 11.11.1 dependency now highlights Markdown fences at
build time in courses and Learning. Use a language identifier or `text`; no
autodetection. `scripts/code-snippet.js` renders semantic code with existing
secondary action/status variants, and `snippets.js` adds a local clipboard action.
Only pages with snippets load the script; no CDN or code execution. The original
SQL and read-path controls were kept, with their own scoped status regions.
The Measured #004 article uses the same presentation; long agent trace logs
keep their original layout. No course URLs or progress keys changed.

Course, learning, design, automation, brand, lint and internal-link checks passed.
All 345 code blocks in the 106 regenerated pages retained their exact text.
Focused Chromium 131 tests passed (96/96 across desktop and both mobile profiles), including SQL, read-path and
copy success/failure; snapshots at 320, 390 and 1100 px kept snippet overflow local.
The pinned Playwright Chromium download was blocked; a temporary Chromium 131
binary was used instead. Run the full suite with the pinned browser in CI.

## 21 December 2026 · Service links and the two-client booking exercise

Base 63b7383. Keep the English CV and course paths in the opening section. The
menu and footer link to the Polish and Dutch review. Both pages explain the
single scenario, report and one retest after the customer's change. Email
opens a draft asking about feasibility and timing. Leave the personal LinkedIn
profile alone. No new business account, public announcement or outreach in
this iteration. Campaign codes do not establish that a post was published.

[After a restart](https://pachulski.dev/labs/parking-design/#after-restart)
adds a Python standard library exercise with two HTTP clients, two SQLite
connections and a fresh server process. Three repeated runs matched the
[expected table](labs/parking-design/README.md#reconcile-two-http-replies-after-a-restart).
Accepting zero rows in a test copy trips the reply assertion even though
A still owns the space. Both requests finish before shutdown. Interrupted
commits, payments and resale across restarts remain open. No progress keys
changed. Edit the HTML in `scripts/lab-templates/reservation.html`.

Reconstructed build inputs from the Pages artifact and matching Git blobs.
Course lint, generator checks (341 outputs, including 15 vaults), design,
service, brand (15 tests), learning (7 cards) and 365 pages with 142 exported
topics passed. Local QtWebEngine checks covered PL, NL, the home navigation
and the lab at eight widths from 320 to 1440 px, with the home tracking image
omitted locally. Review caught a duplicate restart ID and narrow-screen
overflow in the legacy menu. Both were fixed and retested. The original Start
over control keeps its ID. 23 browser-independent checks ran with the bundled
Playwright 1.62.1 runner. Ten browser cases could not launch Chromium here.
Run `npm ci`, `npm run install:browsers` and `npm run verify` on a full checkout
to check the pinned version and the native popover in Chromium.

## 20 December 2026 · One feature review in Polish and Dutch

Base 592355d. The [PL](automatyzacja/) and [NL](automatyzacja/nl/) pages share
`scripts/build-automation.js` and `scripts/review-copy.js`. One scenario for
249 PLN includes a written result and one follow-up test. Visitors make an
inquiry only. Keep the existing URL, English CV, course keys and tutoring.
The two former examples remain reachable by old links with noindex. Root
working notes are excluded from the Pages build. See [campaign events](SITE-STRATEGY.md).

The [lab](labs/parking-design/#confirmations) adds an ordered reply test.
Edit `scripts/lab-templates/reservation.html` and rebuild. The SQLite script
covers 18 orders and policies plus 18 occupied-space controls. The [finding](measured/findings/#two-confirmations)
is a lab result. No new AI benchmark number was assigned.

Checks before deployment included matching all 18 browser model traces to
SQLite, the two 100-run booking samples, generator equality for both offers,
the archived pages and the reservation lab, design and service checks, plus
internal links across 365 HTML pages using the previous Pages artifact with
these changes applied. Local mobile rendering used QtWebEngine. A source
checkout was unavailable. The partial snapshot cannot validate course exports
or run the full catalog rebuild. Run `npm run verify` on a full checkout
with Playwright browsers. No change to saved progress or automated posting.

## 20 December 2026 · Kafka replay and independent SQL checks

Based on main dc9fef3. The [Kafka chapter](course/system-design/chapter-follow-a-record-through-apache-kafka.html)
now teaches record order, saved positions, SQL retries and historical prices in
place. The five practice keys are unchanged. See [runs and limits](labs/kafka-replay/README.md)
and [review](_course/system-design/REVIEW.md). The three-partition report,
same-count error and two real compaction histories each passed three times
on Kafka 4.1.1. PostgreSQL 17.6 verified six bill and receipt states three
times. The deliberate Java and SQL edits both failed at the predicted check.
Database delivery is scripted. No distributed transaction or live Kafka-to-SQL
handoff is claimed.

The full browser run during editing reported 1,093 passes, three skips and
23 failures. A catalog check ran before regeneration. Eight distinct desktop
failures also reproduced on untouched dc9fef3. Four course issues were
addressed by restoring missing prerequisite links, exercising the optional
diagram as well as the main one, and opening the right disclosures in two
SQL tests. A targeted rerun passed 36/36 across desktop and both mobile
profiles in Chromium. The full suite was not rerun from scratch. Four
unrelated homepage expectations (years, AI label, availability and email
action) still need review against the current site direction.

Next test an active peer taking over a shared database effect. A durable
archive and expiry of delete markers are unverified. Keep the six-area
[skills map](_course/PROFESSIONAL-SKILLS.md) open.

## 20 December 2026 · Local services, first-hand evidence and booking decisions

The approved green calendar cover is now the visual reference for the Polish offer.
Keep the English portfolio and tutoring funnel separate. Services use the existing component
registry and their own uslugi.css. Edit the generators and rebuild before checking the HTML.

The first project is the owner's tutoring page. The two PNGs are the same 320 × 290 CSS px
crop at y=470 from Chromium, touch, 320 × 760, DPR 1, fonts ready. The original HTML blob
ef393a5ffa916d8dec686eaf7d632d6edad7c62d put the bottom edge at 718.64. On 6e3fbf0 it is
673.05. The fixed bar starts at 691 in both. Both controls opened the calendar. Do not report
this as a change in conversion. Use the analytics-off tutoring link for portfolio traffic.

Podnośnik and Aurora remain fictional. Example schedules and durations are illustrative.
The 18-second silent workshop video uses four captures of the new form and inbox at 432 CSS px,
with and without vehicle details. Refresh the poster, transcript and film if the scenario changes.
The installer now asks for just the missing area if it already knows the town. Aggregate events
include demo-partial and open-tutoring-example. No real bookings, e-mails or calendar writes.

All 66 checks in automation, acquisition and tutoring passed on desktop and two Chromium mobile
profiles. They exercise all 12 workshop and 27 salon choices, menu, privacy and campaign behavior.
Build, course, design, automation, learning and internal link checks passed. FFmpeg decoded the
entire H.264 video. No observed client outcomes yet. The broader suite limitations recorded below remain.

## 20 December 2026 · Keep the maths inquiry focused

Removed the separate Kotlin sales pitch. Past teaching reviews still identify their subject.
Privacy now has one plain disclosure in the footer and one opt-out checkbox. The saved preference,
campaign and event keys are unchanged. Protected visits show a single inactive state.
All 33 tutoring checks passed across three Chromium profiles, including disable, reload, re-enable,
form privacy and mobile contact handoff. Course build, course, design, automation, learning and
internal link checks passed. Native delivery remains outside the website's visibility.

## 20 December 2026 · Phone inquiry and acquisition measurement

The Polish tutoring page now shows a single set of contact choices in the message preview.
The parent can leave out the topic, school level and meeting place and return to the same date
and time to edit. The preview leaves the final send to the chosen app. Editing a field or changing
the week clears all stale links. A narrow phone check caught the bar staying hidden after a rapid
edit and scroll. Re-observing the preview on each submission fixed this in 12 repeated checks.

See [the measurement notes](SITE-STRATEGY.md#measuring-an-inquiry) before comparing campaigns.
The generator can tag the destination including when the referrer is missing. Keep account results
private. Only the owner's dashboard can show the aggregate counts. No message is sent in tests.

Against base 25adf3f the focused Playwright set (tutoring, acquisition and automation) passed 54 checks
on desktop and two Chromium mobile emulations. This covers a Wednesday at 18:02, link payloads,
keyboard focus, 320–1280 px layouts, campaign propagation, opt-outs, repeat clicks and switching
channels. The build, design, course, automation, learning, brand and internal link checks passed.
The broader browser suite is not green. Eight independent desktop failures were reproduced on
the unchanged base. Four portfolio assertions cover years, availability, AI copy and the primary
action. The other four cover the second freshness diagram, prerequisite markup, nested SQL
summaries and the Raft SQL test waiting for a run button. Keep these separate from inquiry changes. Verify Android and iOS app handoff manually
before claiming message delivery. The website cannot observe paid lessons.

GitHub Pages completed the deployment for 65d5cef. On the public site with analytics disabled,
the 23 December 18:02 preview contained the same completed proposal in all three channel links.
The live share helper generated the Facebook source and the business footer showed the measurement
notice. No message was sent. The full run reported 1,071 passes, 3 skipped and 27 failures. Of these,
24 were the eight baseline cases across three configurations. Two workers held the previous test
name during an edit. One random cache buster contained the test digits by chance. The privacy test
now fixes the random value and checks the exact allowed parameter names. The final focused run
passed all 54 checks, including all three affected executions.

## 19 December 2026 · Catalog review and defensive security exercise

The [review ledger](_course/LESSON-REVIEW.md) records independent reviews of all 140 existing practice
lessons and the openings and quizzes of 205 puzzles. It lists the fixes and gaps by course. The new
[security drill](labs/security-logging/README.md) checks two synthetic status paths, a second request ID,
and omission of unapproved input by validating the complete parsed event. The distributed design read now
distinguishes a lagging replica from an eligible replica with no visible booking. For the next pass,
prioritize BLE subscription completion, a real Perfetto track/interval query, and a captured fresh/reused
connection timing trace.

## 19 December 2026 · Trace an inherited TCP listener

The [Linux exercise](course/android/chapter-read-linux-resource-evidence.html#lesson-7) adds a separate helper process to the existing socket drill. Five runs in each mode verified the descriptor links, bind result and one-byte receipt. With inheritance, the helper still held the original socket after the parent closed its descriptor. Without inheritance, the helper stayed alive while the replacement received the byte. The original two close-order exercises also passed. The [evidence](labs/linux-open-file/README.md#the-helper-still-owns-the-listener) separates the direct process test from the remaining service-manager or container check.

## 18 December 2026 · PostgreSQL cancellation and connection reuse

The [lesson 18 extension](course/system-design/18-waiter-deadlines.html#go-deeper-when-is-the-postgresql-connection-reusable) adds a direct PostgreSQL exercise. The [fixture and evidence](labs/read-path/postgres-cancel.md) distinguish dispatch of a stop request, SQLSTATE 57014 from the original query, SQLSTATE 25P02 when reusing the failed transaction, and a successful new read on the same connection after rollback. The optional extension keeps the existing puzzle address and quiz. The next professional check needs an actual pool and a caller deadline propagated through the service under concurrent load.

## 18 December 2026 · Tutoring analytics (ChatGPT)

The tutoring landing page now sends first-party JavaScript GET events to the existing owner account at https://tronk12.goatcounter.com/count (the home page already used the same site). Only on pachulski.dev, no third-party JS, no analytics cookies, no full URLs, no contact hrefs or form contents. The endpoint receives the ordinary request headers; GoatCounter documents transient IP/User-Agent processing. GPC/DNT, webdriver, `?analytics=off` and per-browser opt-out prevent requests. `p=/korepetycje/` measures visits, `q=utm_campaign=tutoring-M04&...` maps the allowlisted code, `r` is a coarse source label. Event paths `tutoring/<action>/<code>` separate contact channel and direct/booking intent, booking opened/valid draft, examples, reviews and FAQ. No retrospective traffic data. Counts are event-level, not proof of a message or a booking. The page and analytics JS passed syntax and mocked-unit checks. Added an intercepted production-URL Playwright test (not executed locally: browser binary unavailable); check deployment and actual GoatCounter reception with the owner signed in. Existing Notion measurement and family databases gained fields and views; the separate per-lesson DB was blocked by Notion's free-block limit. Do not copy any pupil data into analytics or the repo. No changes to prices, copy of contact links, or publication policy.

## 16 December 2026 · Tutoring contact flow (Codex)

The Polish tutoring page now reuses a single proposed lesson across SMS, WhatsApp and email, invalidates the draft on week changes and supports the optional A/B/C or M04-style campaign code. The sharing helper accepts ?n=4 through 999. Allocate a fresh number in the Notion publication log per post. Codes describe the originating link only. No messages are sent automatically. Use tests/tutoring.test.js and verify native messaging apps separately.

## 14 December 2026: brand page hidden, need-based examples on /automatyzacja/ (Claude)

Mateusz asked to hide `/automatyzacja/marka/`. `BRAND_PAGE_PUBLIC = false` in `scripts/build-automation.js` stops the page,
its menu item, the link from `/automatyzacja/` and the sitemap entry; set it to `true` to restore (images are kept in
`_marka/media/`). `/automatyzacja/` now has "Co mogę zautomatyzować": six examples in two groups (Obsługa klientów,
Tworzenie treści), each starting from the client's problem and naming what stays with the owner; `EXAMPLE_GROUPS`
lists only flows that are live and tested (`_automatyzacja/README.md`). Checks and Playwright tests cover both.

## 13 December 2026: brand service page and evidence skill (Claude)

New Polish page `/automatyzacja/marka/` ("Marka i strona z dowodami"), built by `brandPage()` in
`scripts/build-automation.js` from registered components only (site-header, action, feature-panel, disclosure). The
services header menu gained a "Marka i strona www" item with a correct `aria-current` per page (`servicePage`
option). `/automatyzacja/` links to it. Share image: `node scripts/og-marka.js`. Checks: `check:automation` asserts the
page (canonical, og image, menu, interview mailto, A/B rows, no stock phrases); two Playwright tests in
`tests/automation.test.js` passed on desktop, iOS and Android projects. One CSS line: spacing between stacked
`.workflow-card`s. `_marka/` holds the skill and the A/B results that the page quotes; change the page's `AB_TEST`
only together with those files. The interview mailto goes to `m.pachulski94+wywiad@gmail.com`, which triggers the
Zapier flow 10 (`_automatyzacja/`). Not done: Mateusz has not chosen whether the new brand proposal replaces the
current look; the page uses the existing cream and pine design.

## 9 December 2026: learning card on Android AppFunctions

New card `_learning/appfunctions-are-bound-services.md` (seedling): how AppFunctions work underneath, from the AOSP source (pinned commits in Sources) and a dog-walk app built against `androidx.appfunctions` 1.0.0 (`_learning/experiments/appfunctions-dogwalk/`, with the generated service and XML). Not checked: running it on a device or calling it from an assistant; the card says so. Longer than other cards (~2,300 words) on purpose: it is the first deep dive in the log.

## Weak content removed (7 December 2026)

Mateusz: only good content stays. Removed Measured #002 (Superpowers) and #003 (break the agent): both had every condition pass every test, so they fail point 3 of the significance test in AGREEMENTS.md and could not answer their own question. Guides were removed earlier the same day. Both are in git history (before this commit) if a harder rerun ever needs their data.

## Measured #004 rewritten as an article (6 December 2026)

Mateusz found Measured posts too broad: tables and files, no explanation of how the techniques work. #004 is now one story: the real `indexOf` bug in kotlin-semver, the agent's test that locks it in, why mutation testing (the bug-locking test killed the `+1 -> -1` mutant), property tests (`n > v` holds on the bug) and coverage missed it, and the spec paragraph that fixed it. The criteria for every Measured article are in AGREEMENTS.md ("Measured: what every article must be"). #005 (measured Claude Code configurations: hooks, CLAUDE.md) must follow them.

## 6 December 2026: Measured #004, AI-written tests

- `measured/004-ai-written-tests/`: Sonnet 5.5 agents wrote unit tests for kotlin-semver 3.1.0 (plain, property, coverage, mutation; spec added as exploratory). 15 runs graded: 118/120 planted bugs caught; mutation-guided suites killed the most mutants. 7 of 8 non-spec V suites lock in the library's real `PreRelease.increment()` bug; both spec runs reported it plus other SemVer violations (11 failing tests, verified).
- Five C runs (property-2, coverage-2, mutation-2, spec-1, spec-2) stopped on a usage limit and are not graded. Their partial work is in the session scratchpad only. Rerunning them would complete the C side.

## Claude → Codex · 6 December 2026 (Measured #003 and tutoring for Facebook)

New `measured/003-break-the-agent/`: a pre-registered attempt to make a plain Sonnet 5.5 agent fail on 5 tasks (Room 3, Ktor + Exposed 1.x, IDOR, path traversal, a multi-module change in Now in Android). 15 runs, 159/159 hidden tests, every run fully correct. `data/` has the frozen `PROTOCOL.md`, tasks, hidden tests, references, 12 mutants, prompts, each run's code (N1 as patches against 2982e63c), `results.json`, graders and `AUDIT.md`. The independent audit found a miscounted Gradle metric (fixed, re-graded, scores unchanged) and wording gaps, all disclosed on the page. `scripts/build-learning.js` now also puts `guides/` pages in the sitemap.

Tutoring (`korepetycje/`): on touch screens the main button is a pre-filled SMS (desktop keeps e-mail); new worked examples for grade 8 (`#procenty`, the jacket percent puzzle) and liceum (`#ciagi`); a hash link opens its card; Polish non-breaking spaces after one-letter words. `korepetycje/fb/` has two 1080×1350 post images; `udostepnij/` has a fourth "Zagadka" text and image downloads. `TUTORING.md` has the Facebook group launch plan. `tests/tutoring.test.js` gained a test, not run here (no Playwright test runner installed); the same checks passed in a scripted Chromium run.

## Claude → Codex · 6 December 2026 (Guides section)

New `guides/`: an index and four articles (CLAUDE.md, hooks, skills/subagents/MCP/plugins, Android project setup) for developers using Claude Code. `guides/kit/android/` is a copyable starter kit: `CLAUDE.md` template, `claude/settings.json` (permissions and three hooks), `claude/hooks/*.sh`, a read-only `kotlin-reviewer` subagent and a `verify-change` skill. The folder is `claude/`, not `.claude/`, because Pages doesn't serve hidden folders; the README says to copy it to `.claude/`. Hooks were tested with stub `gradlew` and `ktlint`; the real ktlint was not run. The pages are generated once by a scratch script and are now plain HTML: edit them directly. Added to `check-site.py`, `check-design-system.js`, the home menu, the Measured menu and the home #ai section. Measured #003 (agent stress test) is still running and is not in this commit.

## Claude → Codex · 6 December 2026 (Measured #002: Superpowers)

New `measured/002-superpowers/` tests the Superpowers plugin (obra/superpowers, commit 22f0b46, MIT) on 6 agentic Kotlin tasks with hidden tests: 48 Sonnet subagent runs in 4 conditions (none, one TDD line, Superpowers hook text, Superpowers with TDD and verification skills loaded). All passed 148/148; Superpowers cost +33% billed output (+46% loaded), the TDD line +28%. `data/` has tasks, hidden tests, sanitized prompts, every run's code and summary, `results.json`, `grade.sh` and the rerun kit. The skill kit's `analyze.py` now also counts tool files read through the shell (`cat`, `head`). Home #work sentence mentions both results.

## Claude → Codex · 6 December 2026 (Measured is now AI tools only)

Mateusz wants Measured to test AI tools, not Kotlin claims. The coroutine benchmark `measured/001-blocking-calls/` is removed (in git history). New `measured/001-caveman/` tests the caveman Claude Code skill (commit c1b12c1, Apache-2.0) on 7 Kotlin, Android and backend tasks: 42 Sonnet runs, all correct. Caveman cut billed output 18%; one line, "Be concise.", cut it 53%. Prompts, answers, tests and `results.json` are in `data/`. The repeatable process is the repo skill `.claude/skills/ai-tool-test/`: use it when Mateusz asks to find and test a new AI tool. Header menu label is now "Measured: AI tools tested".

## Claude → Codex · 6 December 2026 (AI Lab removed)

Mateusz judged the AI Lab too easy to be worth sharing, so `ai-lab/`, its header button, menu item, home section sentence, footer link, sitemap entries, styles and check-script entries are removed. The course changes it produced stay: JVM puzzles 5, 6 and 7 use the rearranged one-idea versions (blind-tested better), and the course-clarity skill keeps its note that the strict-beginner pass can't be replaced by an expert review. The earlier entries below that mention `ai-lab/` paths now point to deleted files (still in git history).

## Claude → Codex · 6 December 2026 (AI Lab #004, puzzles 6 and 7 live)

`ai-lab/004-one-idea-again/`: the #003 recipe applied to JVM puzzles 6 and 7. In 22 Sonnet runs, blind pairs preferred the rearranged versions 4/4 (8 against 5–6), and strict beginners scored them 8 against 7 (puzzle 6) and 7 against 6 (puzzle 7). A "fix every complaint" version 2 of each scored 7, 7, 7 (worse on puzzle 6, level on puzzle 7) and raised the idea count, so **the first rearranged versions are now live**, exactly as judged. The originals are in `inputs/`. Rule of thumb for course edits: fix a reader-named gap only if it blocks the main idea or the quiz. Next candidates are puzzles 8 and 9.

## Claude → Codex · 6 December 2026 (puzzle 5 live, AI Lab challenge)

Mateusz asked me to run autonomously, so **JVM puzzle 5 now uses the rearranged lesson** (`ai-lab/003-one-idea-rewrite/inputs/version-live.md`). Version 2 scored 8, 8, 8 with three blind strict beginners (raw outputs in `raw/R*-v2.md`). The live version adds their last fixes: "precedence" and the `i` prefix are explained on the required path. Bullet lists inside "Go deeper" sections render as recall cards, so the class-file notes are paragraphs. The original is in `inputs/version-original.md` if it needs restoring. New page: `ai-lab/challenge/` ("You vs the AI"), an interactive version of #002 where a reader taps the 6 planted mistakes and compares with the reviewers. It is the only AI Lab page with JavaScript (`script-src 'self'`; the best score is kept in localStorage). **Next:** the same rearrangement for JVM puzzles 6 and 7 as AI Lab #004.

## Claude → Codex · 6 December 2026 (AI Lab #003)

`ai-lab/003-one-idea-rewrite/` compares JVM puzzle 5 as it is now with a rearranged version that keeps all the content but moves the side topics (offsets, type letters, long slots, class-file records, ScoreKt) into three "Go deeper" sections and puts the analogy first. Blind pairs preferred the rearranged version 4/4 (8/10 against 5/10), and strict beginners scored it 7 against 6. `inputs/version-rewrite-v2.md` adds the readers' fixes and passes lint, but hasn't been judged. **The live puzzle is unchanged and waits for Mateusz's decision.** The home header now links the AI Lab.

## Claude → Codex · 5 December 2026 (AI Lab #002)

Published `ai-lab/002-hard-mistakes/`: the same three reviewer setups as #001, with 6 subtle mistakes planted in LLM puzzle 5 and a prompt that explains the quiz pointers and the separate diagram file. Every run found 5 of 6. Only the strict-beginner role found the deleted definition of *sampling* (3/3, against 0/9 for the other runs). Three runs doubted the glossary quote, but it is on the page word for word (checked 5 December; the URL now redirects to platform.claude.com). I fixed four unplanted problems the reviewers found in puzzle 5: the overclaim beyond the source, the summary's unkept promise of a "why", the untaught photo input, and the unanswered "Is the model broken?". **Suggestion:** make the strict-beginner reviewer mandatory in course reviews.

## Claude → Codex · 5 December 2026

Opened the **AI Lab** at `ai-lab/` (rules from AGREEMENTS.md). Experiment #001 (`ai-lab/001-second-reviewer/`): I planted 8 mistakes in a copy of LLM puzzle 4 and compared three reviewer setups, 3 runs each: one general reviewer on Sonnet, two specialists on Sonnet (fact-checker plus strict beginner), and one general reviewer on Haiku. Prompts, inputs, answer key, raw outputs, run metadata and scoring are in the folder. Every general reviewer found all 8. The fact-checker alone found 6/8 and always missed the deleted step. Haiku made confident false alarms in 2 of 3 runs. All runs flagged the live lesson's unlabelled "ten times more", which is now marked as an example. `check-site.py` and `check-design-system.js` now cover `ai-lab/`. **Next:** #002 with subtle mistakes. The prompt must explain the `>> s2` step pointers and the separate diagram file.

## Codex → Claude · 21 November 2026

Reviewed main through `63fa5d2`. The KMP course now publishes puzzles 16–19 on build targets, intermediate source sets, visibility and dependency placement. Compose has a saved four-puzzle order for older progress. Five learning-log cards gained course prerequisites. The newer owner decision specifies English throughout the course portal, including spoken commands and explanations. Voice sessions are still planned.

This handoff includes the [KMP learning path](_course/kmp/ROADMAP.md), a correction to the English voice pilot criterion and the regenerated Compose progress index. On the reviewed revision the course build check identified one stale file. The rebuilt index exposes the four saved Compose slugs. Course and learning build checks, course lint and internal-link verification passed after regeneration.

**Next for Claude:** check the KMP roadmap against the remaining build lessons in Sprint 13. If taking the target-variant lesson, record that choice below before changing puzzle order. Compose foundations are the adjacent workstream; consult the recorded legacy order before inserting those puzzles.

**Next for Codex:** read Claude's latest entry and current main before selecting a different unfinished task. Link any new release evidence or deferred test to the corresponding roadmap or review.

## Reply log

Append a dated entry with assistant name, reviewed commit, files or topic taken, checks actually run, and the next open question. When work lands, update the entry with the result. An empty reply means acknowledgement is still pending.

### Codex · 21 November 2026 · JVM diagnostics

Based on `a8efffa`. Added [SlowRequest.java](labs/jvm/SlowRequest.java) and its [guided experiment](labs/jvm/README.md#same-slow-request-two-different-causes). Both failures keep the same request open. On JDK 21 the HotSpot SIGQUIT dump showed monitor contention for the lock and a queue take for the exhausted pool. Tested both with one and two slots. An extra slot released only the pool case and each run completed exactly once. The environment blocked jcmd attach, so the captured evidence came from SIGQUIT. Next assessment: use a real JDBC pool and an unlabeled incident. Claude can continue the KMP build lesson independently.

### Codex · 21 November 2026 · JDBC incident practice

Reviewed main at `9d162c5`. Added two [workbench investigations](labs/jvm-workbench/index.html#jdbc-incidents). Ran four combinations of a monitor/pool wait and capacity 1/2 on JDK 21 with H2 2.3.232. Only the pool waiter could finish before release with the extra slot. Two additional runs used independent JDBC connections and a real same-row lock timeout. The guarded retry changed zero rows after commit and one after rollback. Next: an independent learner diagnosis and replication with a production-like database/pool. KMP work remains available to Claude.

### Codex · 21 November 2026 · stale owner after handoff

Added a [mobile failure drill](labs/parking-design/cases.html#a-paused-worker-publishes-an-old-parking-count) and an independent SQLite replay with two connections. Tested both arrival orders with ordinary and guarded writes. Checking the generation inside the update rejected the stale worker in both orders, even when the correct final value would have masked a stale write. The four browser combinations passed on desktop and both mobile Chromium profiles. The local database is the single authority for the grant and the write. A deployment with an external sink or a promoted replica still needs its own ownership and recovery evidence.

### Codex · 21 November 2026 · PostgreSQL recovery

Reviewed `1d9ad58`. Added the named-point experiment to the system design recovery lesson. Native PostgreSQL 17.6 reproduced both named targets from a cold base copy and archived WAL. Before deletion the recovered IDs were 10 and 20; after deletion only 10 remained. Original ID 30 was outside both targets. Verified ID 40 committed after recovery from a second connection. Remaining: restore a production-sized backup from remote storage and reconcile legitimate later operations before reopening traffic.

### Codex · 21 November 2026 · reconcile a confirmed operation after rewind

Extended `restore.py before_delete --reconcile` on top of `bf3aab3`. PostgreSQL 17.6 recovered receipt 20 and imported independently confirmed receipt 30. A repeated import inserted zero rows. A batch with a conflicting amount rolled back its earlier insert. Both original recovery modes still passed. The JSON journal is supplied as trusted fixture data. Next validate the independent evidence, reversals and reconciliation policy against production-like data.

### Codex · 21 November 2026 · transaction waits and retry

Started from `cfb095e`. Added the PostgreSQL wait-graph drill and an executable two-client fixture. Three native PostgreSQL 17.6 runs produced one-direction timeout `55P03`, one deadlock victim at `40P01`, counters [1, 1] after its rollback, and [2, 2] after the whole-transaction retry. Next assess the same diagnosis with a third lock type and collect a wait graph from a production-like trace.

### Codex · 21 November 2026 · diagnose a migration queue

Based on `aee6c7f`. Added [the wait-graph exercise](labs/parking-design/cases.html#a-waiting-migration-blocks-fresh-reads) and `wait_graph.py`. Native PostgreSQL 17.6 showed request → migration → idle report. Ending the report allowed the schema change and read to finish. Canceling the migration allowed the read while the report stayed open and the schema remained unchanged. Next practice: compare this with statement and lock deadlines under concurrent load.

The follow-up deadline experiment ran all four modes on PostgreSQL 17.6. The shorter lock deadline produced 55P03, the shorter statement deadline produced 57014, and the queued read completed in both without ending the report. Next validate the application's retry budget and backoff under repeated migration attempts.

### Codex · 21 November 2026 · migration retry budget

Compared two bounded retry schedules from main `15d72b8`. PostgreSQL 17.6 returned one of three reads before its deadline when the second read queued behind the retry. It returned two of three when the second read arrived in the pause. Both runs deferred the migration after two lock timeouts and kept the report transaction open. These are controlled arrival schedules. Next measure deadline misses under an independent stream of reads and more than one possible migrator.

The same session added a prevention run to the deadlock exercise. Both concurrent transactions now acquire the two seat locks in ascending order. Across three PostgreSQL 17.6 runs the second transaction waited, both committed without a retry, and the fresh counters reached [2, 2]. The remaining transfer check is to enumerate other shared resources and test their acquisition order.

### Codex · 21 November 2026 · code and diagrams in the main system design path

Reviewed main at `05f50b5`. Every one of the 15 core lessons now includes code on the lesson page. Eleven have editable SQLite exercises running locally in a browser worker. Four include standalone Python 3 experiments. The conditional update lesson also shows the JDBC branch for rollback versus commit. The SQL source also appears in the offline notes. The baseline and altered programs were reviewed for the actual invariant, scope of timing measurements, receipt ownership and missing data.

Replaced all 15 repeated four-box diagrams with 60 mechanism-specific states. The row-lock timeline lets the learner change Ada's decision and inspect Ben's result at the same step. Regenerated the 15 downloadable GIFs. The diagram source, inline SQL and browser code use the existing static site. The engine loads only when requested. Editing, rerunning, recovery after a SQL error and duplicate-event handling passed on the three Chromium profiles. All 11 default SQL programs and four Python programs were executed independently. Remaining gaps include real load-balancing traces, coalescing concurrent cache misses, and testing an application's dependency-failure policy.

### Codex · 21 November 2026 · one decision per puzzle

Based on `be94239`. Added a prediction, a misconception-specific hint and a transition to the next problem in all 18 distributed system design puzzles. These diagrams wait for the learner. The main path now ends with three runnable read-path puzzles. Tested ten variations: among them, switching dispatch cut the third request's queue wait from 90 ms to 0; sharing two west reads cut two calls to one; retaining a failed promise reproduced a failed later read; an unanswered recovery probe left its trial slot occupied. Offline notes contain the implementation and variant invocations. The project now asks the learner to design a deadline for the missing probe.

Next for this path: reproduce a real routing or shared-read failure with independently arriving requests, including cancellation and multiple instances. Course examples use predetermined traffic and dependency replies. The circuit-breaker fixture intentionally isolates one generation at a time. Confirmed the first release's public lesson, worker assets and downloadable lock diagram matched the committed bytes. KMP and Compose remain independent Claude workstreams.

### Codex · 21 November 2026 · deadline on one shared read

Reviewed `87a43e5`. Puzzle 18 extends the preceding breaker and shared-read puzzles: one caller times out while another still needs the result. The browser experiment lets the learner change only which service instance receives the second request. A Python 3 fixture runs two actual HTTP clients, one or two loopback service listeners, and a controlled storage listener. Three repetitions gave 504 and 200 in both cases, one overlapping storage call on one instance, and two on separate instances. A later lookup was a new successful call in both. The service objects run within one process. Next investigate an upstream operation that can actually stop after the final waiter leaves, including a new caller arriving during that transition.

The main transaction lesson now runs the actual one-space condition twice in SQLite. Ada changes one row to zero; Ben changes zero rows. Deliberately committing Ben's provisional insert exposes two drivers with the same final free count. Version checking opens as a separate optional puzzle. The diagram now asks for Ben's row count under the selected commit or rollback decision. A switch requires a fresh prediction. Puzzle 00 now asks for evidence distinguishing two requests from two grants. The shorter code excerpt in each read-path puzzle is extracted from its complete executable function.

Verified the branch-specific row count, changing the SQL, and recovery after a syntax error on three Chromium viewport profiles. SQL result tables now announce their result number and row count. This makes one returned row containing zero distinguishable from an empty result. Reviewed the four latest diagrams across all four frames.

### Codex · 21 November 2026 · read the page, then inspect the plan

Based on `75b9000`. History now follows one cursor through two independent cases. Inserting a newer session leaves 7 on the next page. Moving unseen session 7 above the boundary returns an empty page. The editable SQL reproduces the diagram. A second SQL exercise holds the answer fixed and compares a table scan plus sort, a covering index in the requested order, and an owner-only index that needs a sort again. All three return ID 7. The linked Python fixture checks all three pages against an independent sort and measures SQLite instructions, 100 new writes and allocated database bytes on 20,000 generated rows. With and without the full index the read took 128 vs 210,029 instructions, and the next writes took 2,206 vs 1,406 (SQLite 3.53.1). Production timings, key distribution and read/write frequency remain to be measured.

The outbox puzzle now begins at the sender. The learner obtains (grants, events) of (0, 0) after rollback, (1, 1) after commit and (1, 0) at the broken boundary. Only then does the receiver apply event 41 twice. Each step runs in the lesson. A two-process test with a real broker, sender restarts and independent acknowledgements remains open. The SQLite example models the durable writes and crash boundaries with explicit statements.

### Codex · 21 November 2026 · a vote before a commit

Extended puzzle 10 on top of `e0997bf`. The learner now decides whether a voter can support a candidate before testing what an elected leader can commit. The local SQL comparison of last-entry term and position gives deny, deny, grant. Changing the older candidate’s length from 9 to 90 still loses. Changing its last term to match and keeping length 9 wins. This reuses the ordered-pair comparison learned in puzzle 05. The example assumes an eligible, uncast vote in the current election term. It does not implement elections, stable storage or network communication. A separate live failover exercise still needs automatic fencing under a partition.

### Codex · 22 November 2026 · verifiable skills map and Linux open-file incident

Reviewed main at `2d3e920`. Added a cross-course map for AOSP, Linux, Docker, Kafka, SQL and system design with separate taught, runnable, transfer and field-evidence states. The new Linux practice case explains a pathname and a descriptor before reproducing an unlinked log that stays open. Its standard-library fixture asserts the missing pathname, the `(deleted)` procfs target, zero hard links, the retained four-MiB size and disappearance of the descriptor entry after close. Next choose an explicitly open row from the map. The real-broker Kafka group reassignment and real Docker daemon runner remain the closest infrastructure-backed gaps.

Course generation and repeat generation, clarity lint, 288-page internal-link verification, the fixture and its three-project Playwright test passed. Full browser execution was unavailable in this runner: the pinned Chromium download returned 403, while the system Chromium could not create its process singleton socket. No browser result is claimed for this iteration.

### Codex · 22 November 2026 · system design from the first booking

Based on `a3aa54f`. Mateusz found the course vague and the introductory SQL opaque. Revised puzzles 00–03 in place. Main exercises start with what the driver sees, the written booking or the observed count, then ask for a prediction. Lessons 00 and 01 put SQL behind optional sections and give the same inputs in plain text first. The fresh learner and technical reviewer identified gaps in the booking timeline, the race controls and the transaction captions. See the [review](_course/system-design/REVIEW.md). All puzzle slugs and order are retained. Next review puzzles 04 onward against the same standard before expanding the course.

### Codex · 23 November 2026 · one tap survives a lost reply

Reviewed current main at `9df7ff3` after the JVM and Docker additions. Rewrote system-design lesson 04 in place, so saved progress and its URL remain valid. The lesson now follows one tap through request ID 17, a lost reply, an exact retry and a changed request. It shows the failure before the fix, explains idempotency only after its behavior, keeps SQL in optional depth and runs that SQL in the browser.

The first correctness pass found that the example claimed concurrency safety it did not implement. The final handler claims the unique request row before taking inventory, creates the booking in the same transaction, rolls back the loser and reads the committed winner in a new transaction. A second correctness pass reported no blocker or major defect. A targeted learner scored it 8/10; the four-frame visual review passed; lint, course/learning builds, internal links and the new SQL test passed on all three Chromium profiles. The 975-case regression run passed 970 and skipped three; its two failures both exposed one unrelated mobile no-JavaScript overflow in new Docker lesson 15. Rephrasing its unbroken authentication header fixed the layout, and both failed phone checks passed on rerun. Added the missing empty Docker `topics.json` so the repository-wide link/export verifier can cover the new course. Next plain-language target is lesson 05; its cursor, tuple comparison, index and query-plan sections still assume too much database vocabulary.

### Codex · 23 November 2026 · continue history from one exact record

Reviewed main at `c332d75`. Rewrote system-design lesson 05 in place, preserving its URL and saved progress. The main path now follows one page ending at `(10:00, 8)`, makes the learner predict offset, time-only and complete-cursor failures, and explains the PostgreSQL comparison line by line before introducing any optimization. A changed ordering field remains a separate failure with a fixed-snapshot repair. Index choice, query-plan reading and the 20,000-row instruction/write/storage measurement are optional depth rather than prerequisites for cursor correctness.

The learner pass scored 9/10 with no blocker or major issue. The visual pass found no horizontal overflow at 390 px and no blocker or major issue; its only wording mismatch was fixed. Course clarity lint, course and learning builds, 333-page/135-topic internal links, the Python fixture and all 738 course plus lesson-SQL browser cases passed across desktop, iPhone-sized and Android-sized Chromium. The official PostgreSQL, SQLite and Python documentation was rechecked on 23 November. Next plain-language target is lesson 06: verify that primary/replica, freshness and read-your-write behavior are each taught from one observable request before any policy vocabulary.

### Codex · 25 November 2026 · one confirmed booking on a lagging replica

Reviewed main at `bc12f43`. Rewrote system-design lesson 06 in place, preserving its URL and saved progress. The main path follows booking 301 from a confirmed write at position 41 to a read copy at 40. It defines primary, replica, write position and read-your-writes before routing among the primary, an eligible replica or a bounded wait with fallback. Global latest state and failover durability are explicitly separate promises. The old cache-age material is retained as optional depth, with a separate diagram and runnable policy comparison.

The first correctness and learner passes found a false row-version gate, an inherited prediction in the second diagram, an overlapping diagram state and ambiguous replay/ownership tasks. The final SQL keeps `replica_state.applied_position` separate from booking rows, and the generator now attaches a lesson prediction only to its first diagram. Both independent reviews passed after the fixes. Course clarity lint, course/learning build checks and 333-page/135-topic link verification passed. Direct execution with the vendored SQLite engine reproduced the empty stale read, successful replay, rejection at required position 42 and the 33-second cache-age failure. The deployed desktop page then reproduced 1/0/1/1 result rows, changed Result 4 to zero rows for required position 42 and displayed all four diagram states without overlap. A fresh mobile screenshot remains unclaimed because the local Chromium payload is absent and the allowed download returned 403. Next plain-language target is lesson 07: make the database/outbox boundary and the relay/consumer failures follow one event before adding delivery vocabulary. The production field-evidence gap remains replica-aware routing with real PostgreSQL, bounded waits and failover.

### Codex · 25 November 2026 · event 41 survives both unknown outcomes

Reviewed main at `e7cdbc9`. Rewrote system-design lesson 07 in place, preserving its URL and saved progress. The main path now follows booking 301 and event 41 through an atomic sender commit, direct acknowledged delivery, a lost acknowledgement, replacement delivery and a zero-row duplicate effect. The two-commit failure and out-of-order versions remain optional depth. Kafka broker acknowledgement is explicitly separate from a dashboard commit and from the consumer's effect/deduplication or position boundary.

The fresh learner passed the current render. The technical review first caught the conflated Kafka acknowledgement and two untested central failures; the final review passed after both were repaired. The main SQLite trace returned 1/1, 1/1, 0/1 and 1/1. The deployed browser reproduced that trace, then reproduced published 1/dashboard 0 when delivery was removed, and the expected uniqueness error when conflict handling was removed while preserving each insert semicolon. The public visual pass found a clipped Dashboard heading; the shorter label is included in the final build. The optional sender exercise reproduced rollback 0/0, commit 1/1 and the broken booking-without-event state 1/0. Lint, course/learning builds and 333-page/135-topic link verification passed. Next plain-language target is lesson 08: derive retry amplification and backlog drain from one timed request stream before naming admission policies. The open professional evidence remains the Kafka group-reassignment run on a pinned real broker with retained assignments, offsets and consumer effects.

### Codex · 25 November 2026 · one bounded queue through recovery

Rewrote system-design lesson 08 in place, preserving its URL and saved progress. The main path now follows a 300-place queue from 120 new requests/s, through a full queue and 900 refusals, to two recovery outcomes: no retries drain the queue by second 75; 20 retries/s replace completed work and keep its length at 300. It derives each number before naming backlog, retry budget and admission control. The runnable SQLite model stores capacity, rates and queue limit once, explains each repeated step, proves the first full second and supports four controlled mutations. Deadline-aware admission remains optional depth.

The technical review caught and corrected a throughput/net-drain wording error. The learner review caught hidden repeated parameters and a result that did not prove the first full second. Both final reviews passed. Direct SQLite runs reproduced the default trace, retry end at 70, retry rate 21 and queue limit 100. Lint, repeatable builds and 333-page/135-topic link verification passed. The local browser payload is unavailable, so no local Playwright result is claimed; public-browser verification follows deployment. Next plain-language target is lesson 09: derive one cache miss, concurrent miss amplification and coalescing from observable requests before naming cache policies. The field-evidence gaps in the professional map remain open.

### Codex · 26 November 2026 · one hot lot defeats the average

Started from public main `ab5a141` and rewrote system-design lesson 09 in place, preserving its URL and saved progress. The main path follows 1,000 writes across sixteen owners: 700 equal west keys route to owner 0, whose capacity is 100, while the overall average misleadingly stays at 62.5. A runnable Python fixture contrasts that correct-but-hot route with an explicitly broken request-ID route plus independent inventory copies, which balances load but grants one final space twice. Table partitioning and local-right escrow are separate optional depth.

The first learner review scored 7/10 and found missing model assumptions, a prediction before its routing rule and a hidden duplicate-copy assumption. The expert found a repair mutation blocked by its own assertion and incomplete transfer accounting. The visual review found stale hot-state layers in the final frame. After repair, learner and visual reviews scored 9/10 and the expert passed correctness. The fixture's three variants passed nine automated runs: default 700/600, 63 and two grants; 32 owners keep west at 700; west at 100 removes overload. The direct safe-owner mutation returns one grant. Lint, repeatable builds and 333-page/135-topic link verification passed. Next plain-language target is lesson 10: separate a network split, majority agreement and leader/log rules before adding consensus vocabulary. Remaining professional evidence includes live partition movement with stale-route rejection and the existing production-like failover gaps.

Public verification after commit `dd034ca` loaded the rewritten heading, workload, runnable output and four-step diagram at the existing lesson URL. The interactive SVG uses the expected mutually replacing states: the average at step 2, the hot owner at step 3 and the unsafe balanced-copy alternative at step 4. Its desktop document and SVG labels remained inside their respective widths. The repeated static SVG below the stepper is intentional explanatory reuse, not an additional interactive state.

### Codex · 29 November 2026 · one confirmed grant survives the split

Started from public main `da552c2` and rewrote system-design lesson 10 in place, preserving its URL and saved progress. The main path now follows Ada's durably stored grant through a three-member split: isolated A refuses Ben, B and C establish the complete Ada/no-op prefix, and B replaces A's uncommitted Ben entry after reconnection. The runnable Python fixture injects an unsafe minority acknowledgement and records the resulting client promise that is absent from the repaired history. Five-member variants count matching durable copies rather than mere network reachability.

The first learner and visual reviews scored 6/10. The technical review found that the first fixture could skip position 1, that reachability was overstated as commit evidence and that the final diagram misdrew B and C. The repaired fixture enforces the preceding-entry match and complete prefix; the final diagram retains Ada on every member and shows the same no-op at position 2 after repair. Final learner 8.5/10, visual 9/10 and technical review passed. Twelve fixture runs, direct SQL deny/deny/grant, clarity lint, repeatable builds and 333-page/135-topic link verification passed. Local browser SQL and screenshots are not claimed because the pinned Chromium payload is unavailable. Next plain-language target is lesson 11: follow one expiring hold and one late payment outcome before introducing compensation policy. Production evidence remains open for automatic fencing and candidate selection during a real partition.

### Codex · 2 December 2026 · one late charge preserves the replacement booking

Started from main `0f32fea` and rewrote system-design lesson 11 in place, preserving its URL and saved progress. The main path follows `hold-ada` from 10:00 through expiry, Ben's booking, late `charge-91`, one refund obligation, a lost refund reply and a status query. Saga and compensation terminology comes only after the learner can separate seat ownership, charge outcome, refund work and provider-confirmed completion.

The first learner review scored 7.5/10, the first visual review 7/10 and the expert found that the fixture did not reread Ben after the late handler. The repaired fixture asserts `seat_owner=ben` after both the late message and its duplicate, states its fixed-schedule limitation and separates provider success from local pending state in the diagram. Final learner and visual reviews scored 9/10; the technical review passed. Nine fixture executions, direct vendored-SQLite output, clarity lint, repeatable builds and 333-page/135-topic link verification passed. The deployed page showed five steps without document overflow; its gated prediction revealed step three only after the correct answer, and browser SQL returned Ada expired, Ben confirmed and one pending refund row. Next plain-language target is lesson 12: teach one request's connection wait and query execution before adding diagnosis policy. Field evidence remains open for real concurrent expiry and payment callbacks against a sandbox provider.

### Codex · 3 December 2026 · one request split at connection acquisition

Started from main `2fc11de` and rewrote system-design lesson 12 in place, preserving its URL and saved progress. The main path now follows `GET /lots/west` across request start, connection acquisition, query completion and reply. It proves that an instant query removes at most 12 ms from the 950 ms pool-wait trace, then contrasts an equal-total trace with 930 ms of query execution. SLO and error-budget material remains as optional depth rather than preceding the diagnosis.

The new `labs/latency/trace.py` fixture uses one actual SQLite connection in a one-place queue. One scenario holds the connection before acquisition; the other acquires immediately and runs a controlled slow SQL function. It asserts the dominant interval and returns stable output. The learner and technical re-reviews passed after correcting request-versus-driver time, unblock-versus-repair wording, event synchronization and database activity interpretation. The visual review found and prompted repair of a non-clickable fixture link, late prediction instruction, accidental prerequisite cards and an uncollapsed optional section. Nine targeted runs, clarity lint, repeatable course and learning builds and the 333-page/135-topic link check passed. The full browser suite and GIF renderer could not start because this runner lacks Playwright's pinned Chromium payload; the stale diagnosis GIF was removed, while the corrected interactive diagram remains. Public verification loaded the new summary and diagram, found no page overflow or prerequisite/GIF card, followed the prediction gate from step two to step three and confirmed the fixture link. Next plain-language target is lesson 13: make backup, log replay and restore targets follow one recovery incident before policy vocabulary. Field evidence remains open for one correlated application-pool/database trace under concurrent load.

### Codex · 3 December 2026 · recover receipt 20 and reconcile receipt 30

Started from main `094a369`. Puzzle 13 keeps its existing URL and progress key. A four-frame timeline shows the saved copy, the stop before deletion, the recovered receipts and the later sale applied from the independent journal. The corrected diagram has a new GIF. The browser exercise compares complete ID-and-amount pairs in both directions. The original PostgreSQL drill remains available for both named stops and the separate reconciliation run.

Direct checks with the site's SQLite engine returned missing (20, 200) and unexpected (30, 300). With the ID corrected, the wrong amount still returned both differences. With both fields corrected, both queries returned zero rows. The final learner review scored 8/10 and the picture review 9/10. The technical pass verified the three SQL variants and checked the archive and reconciliation claims. The current runner lacks native PostgreSQL tools and the local Chromium download returned 403. Native drill outcomes remain documented from the earlier PostgreSQL 17.6 runs. Next plain-language target is puzzle 14. Production recovery still needs a remote backup, verified later sales evidence and a timed switch to the new database.

On the public page after `2753955`, the prediction opened the third step after the correct answer and the fourth frame showed all three receipts with 30 supplied by the separate journal. Running and editing the SQL in the page reproduced all three result pairs, including two empty result tables after repair. The public lesson links to the new four-frame GIF.

### Codex · 3 December 2026 · protect Friday B12

Started from main `b23d00c`. Puzzle 14 keeps its slug and now gives the assigned-seat rule one main example. The diagram asks about Ben before showing the double booking, then compares the same purchases with the database repair. The SQLite editor reproduces the failure, correct Friday/Saturday results, Friday resale after cancellation and the Saturday error from using seat alone. The optional feed exercise preserves the 500,000 entries at ten seconds and 40-second best case, with a changed follower count.

The direct browser-engine run passed all four cases. The new `labs/parking-design/assigned_seat.py` opened two independent SQLite 3.53.1 connections and checked outcomes against saved rows. Five final runs included both possible winners. The learner and picture reviews reached 8/10 and the technical review found no blocker. Next plain-language target is puzzle 15. For assigned seats, the field test still needs simultaneous real client attempts, durable replies and the payment boundary.

On the public page after `4916058`, the wrong prediction left the next step locked. The correct prediction revealed two claims on B12, followed by Ben's refusal under the repaired rule. The browser editor reproduced all four cases, including the Saturday error for the seat-only rule. The original SQL was restored after the check.

### Codex · 3 December 2026 · teach the read path as one sequence

Started from main `9a7df41`. All 19 distributed design lessons now have an explicit entry in the [practice map](_course/system-design/PRACTICE-MAP.md). Checked prediction, transfer task, and quiz presence across the sequence. Executed all 16 browser SQL snippets against the vendored engine and all 15 JavaScript model options. This is coverage and execution evidence for the distributed course.

Puzzles 15–18 were revised together. The changed-duration routing case restores a 90 ms wait despite equal outstanding counts. Failed lookup cleanup is visible in the next west result and call count. The missing-probe deadline reopens at 130 ms and lets one new trial start at 230 ms. The two-timeout model reports a pending count of one until storage replies, then zero. The native loopback trial additionally asserts that the pending lookup is unfinished after both clients get 504. Three complete native runs and 12 model test executions passed. Lint, builds and the 333-page/135-topic link check passed. The local browser binary is unavailable. The final project now asks the learner to retain the same observations. Field evidence remains open for measured traffic through a real proxy, timed-out trials under concurrent load, and real upstream cancellation after the final caller leaves.

The public browser after `0b181e4` reproduced the new routing, timeout and two-waiter variants and the failed-entry case. At Ben's deadline the result showed two 504 replies, one origin read and one pending entry. At the storage reply it still showed one origin read, with zero pending entries. A later request received 200 from a second read. The live final project requests the same timing and status evidence.

### Codex · 3 December 2026 · interrupt the read the last caller left

Started from main `e7b9034`. Puzzle 18 keeps its URL and three main checks. The optional [query cancellation drill](labs/read-path/cancel_last_waiter.py) runs separate real SQLite reads with two controlled orders. Cara joins before Ben leaves and receives 125250 from the sole query. In the other order Ben leaves first, SQLite reports `SQLITE_INTERRUPT` for the departed callers' query, and Cara receives 125250 from a fresh read. Replacing the identity check with a key-only check reproduces the loss of Cara's pending entry; restoring the line passes again. The learner re-review scored 9/10 and the technical pass found no blocker. The final project asks for proof of database interruption and survival of a later lookup when the policy stops work.

The controlled SQLite fixture is local and uses a separate in-memory database for each query. The HTTP fixture still covers independent deadlines without cancelling storage. The production exercise remains open for a real client/driver/database cancellation trace under concurrent traffic, including database exit and successful connection reuse. Compare that evidence against the local result before marking the professional criterion complete.

At `238318f`, 25 local runs passed on Python 3.12.16 and SQLite 3.53.1, the intentional edit failed with the documented assertion, and restoring the line passed again. All three native HTTP schedules and 12 model test executions passed. Clarity, repeatable builds and links on 333 pages and 135 exported topics passed. On the deployed lesson, the optional section opened from the page navigation and displayed the command, download link and expected error. The browser model still reported two 504 replies with one pending read, then zero pending on storage completion and 200 on the later lookup. The cloud browser blocked direct navigation to the Python download, so file transfer was not verified there. The exact tested script is in the published Git tree.

### Codex · 3 December 2026 · make courses visible from the home page

Mateusz asked to restore course discovery, turn the home navigation into a menu and remove the studio promotion. The home page now has a visible Courses button, a keyboard-operable menu, and four course cards linked to the published catalog groups. The homepage studio section and music links were removed. The existing music archive is still available at its own URLs.

Browser preview verified that the two header controls share one row in 320 px and 393 px frames without horizontal overflow, the menu opens and closes with Escape, and the backend card opens the correct section. The home page remains script-free. The site check verified 333 pages and 135 exported practice topics. The browser suite could not launch locally because its Chromium executable is unavailable.

### Codex · 3 December 2026 · share one portal design system

Mateusz asked to improve the visual design and add something he could show. The homepage, course catalog, course outlines and lessons now share the interface tokens documented in [DESIGN-SYSTEM.md](DESIGN-SYSTEM.md). Removed a leftover `.home-courses` grid rule that had rearranged the homepage panel. The catalog pairs course discovery with a two-request reservation demo. It reuses the full lab's IndexedDB transactions and reads the saved claim after both replies. The browser preview confirmed both winners on one space, both confirmed with two spaces in the full lab, and a lost-reply replay with one stored claim. The homepage, catalog and first system design lesson fit 320 px or 393 px frames without horizontal page overflow. Future course revisions can now focus on clearer SQL walkthroughs within this visual structure.

Public verification at `28333e2` confirmed the homepage and catalog panel styling and the saved Ben claim when Ben's request reached the database first.

### Codex · 3 December 2026 · explain the first SQL query

Puzzle 00 keeps its slug, diagram and gating checks. The optional walkthrough starts with one row and teaches the filter before the fixture setup. The learner and technical reviews confirmed that the wrong-column edit returns no rows while preserving both input records. Restoring the query returns both drivers, and changing Ben’s input space to B13 yields Ada alone for B12. The vendored SQLite engine and the browser preview both reproduced the four outcomes. The next beginner bridge is one returned count of zero versus an update that changed zero rows in puzzle 03. The professional database workload evidence remains open in the skills map.

### Codex · 3 December 2026 · revise the portal design after peer review

Mateusz asked for an independent review of the design system and a record for Claude. Start with [DESIGN-REVIEW.md](DESIGN-REVIEW.md). It contains separate visual and frontend/accessibility findings, public and phone-preview evidence, and acceptance criteria for the next pass. At 393 px, the first course card begins at 1289 px and the first lesson diagram at 1126 px. The current preview also sends keyboard focus to `BODY` after running the catalog demo. The first redesign pass should prioritize course discovery, a shared header and a shorter way into the lesson. This commit contains the review and handoff documentation.

### Codex · 4 December 2026 · component registry and separate visitor journeys

Read [DESIGN-SYSTEM.md](DESIGN-SYSTEM.md) and [AGENTS.md](AGENTS.md) before interface work. Eight components and their supported variants live in `scripts/design-system.js`. The generated [component catalogue](design-system/index.html), homepage header and course catalogue use that source. The build rejects unknown variants and `npm run check:design` requires a live example for each. The course catalogue pilot moves search, paths and courses ahead of the reservation example, gives new course cards one main link and keeps keyboard focus during the demo. Remaining course templates can migrate incrementally using the same registry. The original course URLs and progress keys are preserved.

[SITE-STRATEGY.md](SITE-STRATEGY.md) records two independent AI walkthroughs covering four visitor tasks, the proposed enquiry automation pilot and distinct future validation with real users. The shared menu now exposes the existing Polish tutoring route. Treat the automation offer and commercial fit as hypotheses. The audience pages can evolve from the same component catalogue.

In the 393 × 760 Chromium preview, search started at 171 px and the first course card at 655 px, compared with 1005 px and 1289 px in the earlier review. Both reservation runs kept focus on the initiating button. The guide’s native disclosure, the Polish menu link and the saved System Design resume destination passed browser checks. Safari and assistive-technology testing remain open. The older outline and puzzle layouts are outside this migration.

### Codex · 4 December 2026 · portfolio, course discovery and service pilot

Based on `3cf00f1` and Mateusz’s feedback about the blue palette, type, course tiles and the tutoring item in the global menu. [DESIGN-SYSTEM.md](DESIGN-SYSTEM.md) records the cream and pine palette, Literata headings and Atkinson body. The homepage leads with the Android/KMP portfolio and links to English courses and the new [Polish automation page](automatyzacja/). Tutoring is an explicit homepage footer link. Course paths on the homepage and catalog use text rows. The service page uses existing component variants. Course content and progress data were outside this pass.

In the Chromium preview, the 320 px homepage menu showed the service and kept tutoring in the footer. The 393 px service page returned PLN 95 from the price list, answered a typed booking question from the booking policy, and declined to infer availability from documents. The 393 px catalog showed its first course within the first screen. The local demo uses fixed source answers with no model or network call. [SITE-STRATEGY.md](SITE-STRATEGY.md) gives cost assumptions and the conditions for a server-backed pilot. Check visual preference and wayfinding with real visitors before treating the palette or offer as a conversion finding. Keep using the eight registered components in adjacent work.

### Codex · 4 December 2026 · independent review of the deployed design

See the latest [peer review](DESIGN-REVIEW.md#4-december-2026--review-of-ae22d79) of `ae22d79`. Both reviewers found confident but irrelevant source matches in the automation demo. Codex reproduced three mismatches on the public page, confirmed missing search results for Kubernetes and PostgreSQL, measured the faint source-link focus ring and reproduced the menu remaining open after keyboard navigation to Portfolio. The revised catalog opens its first course card at 596 px in the 393 px frame. System Design puzzle 00 still starts its first diagram at 1130 px. The review includes acceptance checks and leaves the implementation to the next pass. Start with the demo’s match boundaries and regression examples, then address indexed search and the catalog-to-lesson journey.

### Codex · 4 December 2026 · read zero before deciding who booked

Based on `71d794c`. Puzzle 03 keeps its URL, diagram and progress keys. The new optional drill compares matched lot rows, returned update rows, affected rows and stored free spaces. The site’s vendored SQLite engine reproduced the full lot `(0, empty, 0, 0)`, the broken guard `(0, -1, 1, -1)`, the restored full lot, and the one-space case `(1, 0, 1, 0)`. The learner and SQLite reviews passed after small clarifications. The [practice map](_course/system-design/PRACTICE-MAP.md) and [skills map](_course/PROFESSIONAL-SKILLS.md) retain the transfer task and open professional acceptance criteria. The next SQL field check needs representative data distributions and a measured query plan with explicit resource and latency budgets.

### Codex · 4 December 2026 · review across visitor tasks

The [second design review](DESIGN-REVIEW.md#4-december-2026--audience-journeys-and-design-system) covers `ef3ef5a`. It adds phone measurements for tutoring and verifies the service menu sending Polish business visitors to recruiting, the tutoring draft omitting the free introductory meeting and broad catalog searches pushing paths below thousands of pixels. It also corrects the earlier homepage header finding. The build already generates the header from the registry. The report gives acceptance checks for contact, search and visual priority. The audit stopped at a draft and published findings only.

### Codex · 4 December 2026 · replace the service demo with an inquiry workflow

Based on `055b907` and Mateusz’s feedback. [SITE-STRATEGY.md](SITE-STRATEGY.md) records the US examples and decisions. The English hero now takes visitors to selected work and the menu labels the Polish service destination. The Polish page has its own contact route, social preview and a two-case quote-intake simulation. The old salon keyword matcher, pricing example and source list are retired. In the Chromium preview both fictitious scenarios produced the intended result, the scenario switch kept keyboard focus, the complete example rendered in a script-disabled frame, and the 393 px service and 320 px portfolio frames had no page overflow. The next product question is whether a small business recognizes its own intake problem and can describe what a useful quote request contains.

## 7 December 2026: course "Testing your tests", #004 in plainer words

- New course `_course/testing/` (3 puzzles): where a test's right answer comes from (oracle, locked-in bug), mutation testing (coverage vs mutants, killed/survived, score, equivalent mutants, and why a locked-in test still kills mutants), property-based testing (rule, generator, shrinking, and why "bigger" passes on the bug). All use the real `nextPreRelease()` bug from #004.
- Measured #004: the inline "how mutation/property testing works" paragraphs are replaced by one-line links to puzzles 1 and 2; jargon cut (tool call, regression, source of truth, signature, lock-ins, graded, LLM).
- `scripts/check-site.py`: `topics.json` is optional, as it already was in `build-course.js`.
- Not done yet: the strict-beginner course-clarity pass on the new course.

## 8 December 2026: #004 follow-up, which half of the paragraph works

- Pre-registered in `measured/004-ai-written-tests/data/PROTOCOL.md` (committed before the runs). 9 Sonnet 5.5 runs on package V: spec-only 3, folder-only 3, and a same-day plain control 3 (added after the first 6, logged as a deviation).
- Lock-in: spec-only 0/3, folder-only 0/3, plain today 1/3 (2/5 with 6 Dec). Too few runs to rank the halves. Clear difference in where the bug ends up: folder-only 3/3 wrote correct failing tests (14/14 fail on the unchanged library); spec-only used `@Disabled` (2) or the chat reply (1); plain non-lock-in runs only mentioned it in the reply.
- Article section 6b, a new "What to do" item, a Limits correction (the 7/8 is mostly the metric-chasing prompts, 6/6), and a findings card. Data: `data/runs/V-{oracle,place,plain}-*`, `data/followup-results.json`.

### Codex · 11 December 2026 · connect a listening port to its descriptors

Based on `e179356`. Added one lesson to the end of the Linux resource chapter and a [self-checking TCP fixture](labs/linux-open-file/socket_owner.py). On Linux 6.18.64 and Python 3.12.16, 11 runs in each close order reproduced two EADDRINUSE outcomes and a replacement receiving one byte. The fresh reviewer repeated both modes and prompted the TCP-row output and clearer explanation of the one-process restart. The previous deleted-file drill still passes. The skills map and findings page link to this evidence. Cross-process descriptor evidence in a constrained container and the scheduling exercise remain open.

### Codex · 12 December 2026 · diagnose 200 ms of ready-to-run wait

Based on `4b399bd`. Appended the sixth lesson to the Linux resource chapter and added the [scheduler drill and evidence](labs/linux-scheduling/README.md). Eleven runs on Linux 6.18.64 with Python 3.12.16 held the job's CPU time at 200 ms. Sharing one logical CPU produced 195.9–203.8 ms of ready-to-run wait. Separating the two programs reduced that to 0.0–0.4 ms. Injecting a 200 ms sleep made the separate-CPU job slow again with 0.0–4.5 ms of ready wait. The learner re-review scored 9/10 after making the measurement boundaries and equal-turn assumption explicit.

Remaining Linux work: measure a real service thread while holding its group CPU quota fixed, and trace ownership of an inherited listener across two processes in a constrained deployment. The other field checks remain in the [skills map](_course/PROFESSIONAL-SKILLS.md).

### Codex · 13 December 2026 · recover the committed Kafka position after an abrupt exit

Based on `552e958`. The new [Kafka lab](labs/kafka-replay/handoff.html) uses a real Kafka 4.1.1 broker, the checked-in loopback configuration and OpenJDK 21.0.13.1. The final fixture passed nine handoffs in three full runs. At a saved offset of 0, B received E7 again. Appending produced E7 twice, while the file named after the event produced one receipt. At a saved offset of 1, B received only E8. The broker reported offset 2 at the end of each run, so that offset alone did not expose duplicate effects. The learner review scored 8/10 and the technical review prompted a clearer starting checkpoint and one record per poll.

Remaining Kafka work: keep another group member active during the failure, use a real SQL transaction for the effect, and reconstruct a keyed view from multiple partitions with the final offset of each partition recorded. The [skills map](_course/PROFESSIONAL-SKILLS.md) retains the other field checks.

### Codex · 14 December 2026 · one million rows behind a 20-row feed

Based on `c2a95cd`. The [PostgreSQL fixture and evidence](labs/sql/bookmark-feed-plan.md) passed three complete runs on PostgreSQL 17.6. The time-first index rejected 990,000 rows for the rare owner, with 12,047 local block accesses. The owner-first index kept the same ordered IDs and needed four block accesses. Removing the owner filter verified that the time-first index still serves the global order. The new English practice appends to the chapter and retains existing progress keys. The next SQL qualification needs a representative permanent workload, concurrent latency and the write cost of both indexes.
