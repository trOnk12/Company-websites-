# Portal design peer review

## 19 December 2026 · Does the site demonstrate Mateusz's work?

Baseline `d49319d`. Reviewed the homepage, Polish business offer, Aurora, the course catalog, the first
System Design lesson and tutoring in Chromium at 320, 393 and 1280 CSS px, with a 760 px viewport height.
These are inspection and task-check results. Conversion, brand recognition and first-click behavior with
actual visitors still need evidence.

| Route and visitor task | What inspection found | Direction |
| --- | --- | --- |
| Homepage · a recruiter finds engineering evidence, a Polish owner finds the offer | At 393 px, the first exposed business link started at 5609 px with the menu closed. The selected-work action and course paths already matched the engineering audience. | Keep one engineering introduction and a clearly named Polish link next to it. The business link now starts at 455 px. |
| Services · a small-business owner understands the offer and can see a project | The desktop heading occupied 300 px and the first example explained software. It offered little visual proof of web design. | Use a shorter headline and the real concept screen. The desktop heading occupies 120 px. The case link starts at 547 px at phone width, above the mockup. |
| Aurora · a prospect sees what changes for a customer and for the salon | Two paragraphs with pastel cards described a hypothetical change. At 393 px, the comparison started at 521 px. | Show the incoming message and a working preview. The comparison starts at 381 px and has a direct link to the form. Keep the concept label and the proposed measurement visible. |
| Catalog and first lesson · a Kotlin developer chooses and begins a puzzle | At 393 px the search begins at 171 px, the first course card at 569 px and the first System Design diagram at 1120 px. | Keep the catalog search and early course choices. The first prediction should move earlier in the next lesson-template pass. |
| Tutoring · a parent checks the price and proposes a time | At 320 px the booking control starts at 740 px and WhatsApp at 878 px. The direct answer, price and example are useful assets. | Shorten the path to one contact option at small widths. Direct campaign links still give parents the right language and local offer. |

The site should look like work by a person who builds and verifies things. Keep the two existing typefaces and
the shared controls. A business case should show one client's task, the screen, the outcome that actually
follows and the evidence still needed. A lesson should put its first prediction early and make the result
observable. This gives both routes the same standards without asking them to sell the same thing.

[ROVE's portfolio](https://roveconsulting.com/portfolio/) puts inspectable work into the portfolio.
[Flourish Now Digital](https://flourishnowdigital.com/work) explains the challenge and names what changed.
[GOV.UK's benchmarking guidance](https://www.gov.uk/service-manual/measuring-success/usability-benchmarking-a-website-or-whole-service)
defines tasks with observable success. The next visitor test should ask an owner to find and try the example,
a learner to reach one prediction, and a parent to name the price and locate contact. Record their first clicks
and whether they can finish each task without prompting.

The revised pages use the existing header, actions and status. Twelve automation browser checks passed in
desktop Chromium and both phone-emulation projects, including previewing a changed booking and carrying the
campaign code to the contact section. The case demo uses fixed choices and does not transmit a booking.
Two independent AI reviewers compared the visual revisions. Their findings led to a clearer distinction
between an inquiry and a confirmed booking, a direct comparison link in front of the mockup on phones, and a
visible light focus ring on the dark panel. Three existing portfolio copy assertions also failed on the
baseline. They cover years of experience, availability wording and the name of the testing technique.

## 4 December 2026 · audience journeys and design system

Reviewed `ef3ef5a`. Two independent AI reviewers inspected the source for tutoring and cross-site design. Codex reproduced the main findings on the deployed pages in Chromium and inspected the matching checkout in 320 × 760 and 393 × 760 phone frames. The tutoring test stopped at a locally generated draft. User preferences, conversion, Safari and screen-reader behavior remain unmeasured.

**Design direction.** Keep the cream and pine palette, Literata and Atkinson. White on the primary green measures 8.46:1. Rework which elements draw attention. The dark course panel carries strong visual weight on the portfolio page, while the sole link on each unopened course card looks close to a normal heading. Its underline is the light structural border color. Use the existing action colors for links and reserve the strongest visual emphasis for the page’s main task. Test a first-screen portfolio link to one verifiable shipped change while keeping Courses visible. Keep tutoring’s Polish tone and photo, and share the spacing, focus and control rules where the interfaces serve the same purpose.

| Priority | Finding | Check before accepting a fix |
| --- | --- | --- |
| P1 | **Business contact changes audience.** On `/automatyzacja/`, Menu → Kontakt opens `/#contact`, headed “Need an Android or KMP engineer?”. Both Polish service CTAs rely on `mailto:`. The service’s social card also uses the English Android CV artwork, verified from its metadata and the image. | Open the Polish service and reach the same local Polish contact block from the menu and the offer. Make the address visible and usable in webmail. A share preview should name the service and show the same offer as the landing page. |
| P1 | **Tutoring contact gives two different messages.** The direct email asks for the free 20-minute introduction. Choosing a day and preparing a draft asks for generic maths tutoring and adds “Klasa i szkoła”. The main CTA starts at 877 px at 320 width and 762 px at 393 width. The optional time selector starts at 2195 and 1826 px respectively. All three paid rates are clear and have the same 45-minute unit. | Make at least one contact action visible on the first phone screen and place “Zaproponuj termin” beside it. Both paths should ask for the same free introductory meeting and leave the pupil’s school out. Keep the existing fee tiers. Confirm travel coverage and any travel fee with the owner before promising specifics. |
| P1 | **Search can hide course navigation.** On the public catalog, `system design` yielded 56 lessons, with the distributed course appearing first at result 21. `Android` yielded 128. On the measured desktop view path links moved from 257 px to 2837 and 6077 px. `Learning` in the footer and `Your learning` in the menu lead to different tasks. | Put both System Design course choices before lesson matches, limit the initial list with an explicit way to see the rest, and keep paths available while searching. Verify clearing by keyboard. Use `Learning log` for editorial notes and `Your learning` for progress, and make both destinations distinguishable in the catalog journey. |
| P2 | **Interaction styling and targets vary by page.** The menu tints its first row regardless of the current route. Course links use pale structural underlines. The first date button in the optional tutoring picker measures 33 × 57 px at 320 width and 43 × 57 px at 393 width, against the 44 px project target. At both widths the page fits horizontally. | Use the same focus and active-state rules across representative routes. Check that the first course link looks actionable without hover. Keep all seven date controls usable with 44 px targets at phone widths, using a wrapping layout if needed. |
| P2 | **The service demo has no worked fallback in its generated panel.** Source inspection shows the form is hidden until JavaScript initializes, while the demo link always appears. The documents themselves are still readable farther down. The answer matching issues in the previous review remain the higher priority. | With JavaScript disabled, follow the demo action to a static question, answer and source. With scripts enabled, verify both a supported question and the no-source fallback before promoting the demo. |

**Correction to the previous review.** The homepage header was already generated from the shared registry. [`scripts/build-course.js`](scripts/build-course.js) replaces its marked block using the renderer. The lesson-to-catalog navigation inconsistency and the in-page popover behavior are still observed issues. The homepage has a script-free policy, which any behavioral change should take into account.

## 4 December 2026 · review of `ae22d79`

**Verdict.** Keep the cream and pine palette, Literata headings, Atkinson interface text and the eight-component registry. Correct the service demo’s wrong matches, then bring the first System Design lesson into the same navigation and make the portfolio’s work easier to verify. The first course card now starts within the 393 × 760 phone view. The catalog layout is ready to build on.

Two independent AI reviewers examined the same source revision, one for visual hierarchy and audience tasks and one for interaction and accessibility. Codex reproduced findings on the public homepage, catalog and service page in Chromium and measured the matching checkout in phone-sized frames. The review used synthetic questions and stopped before contact. Visual distinctiveness and conversion are hypotheses. Safari, screen readers and first clicks from real visitors remain open.

| Priority | Observed finding | Acceptance check |
| --- | --- | --- |
| P1 | **The salon demo cites irrelevant sources.** “Ile kosztuje manicure klasyczny?” gets the hybrid manicure price, “Jak zmienić kolor hybrydy?” gets the cancellation policy and “Ile kosztuje odwołanie wizyty?” gets a policy that contains no fee. The keyword match in [`demo.js`](automatyzacja/demo.js) marks these as successes. The live availability example already falls back. | Answer only when a source covers the topic and requested fact. Test those three questions, a deposit refund and a combined question with an unsupported service. Each should return the fallback without a citation. Keep the correct price, booking and rescheduling examples working. |
| P1 | **Search misses taught topics.** The public catalog gives “No lessons found” for `Kubernetes` and `PostgreSQL`. The course [pod puzzle](_course/backend-ops/14-pod.md) and [conditional write lesson](_course/system-design/03-conditional-write.md) cover them. The generator indexes titles and summaries. `Kafka` returns several lessons. | Include explicit topic terms in the indexed lesson metadata. Those two queries should surface a relevant existing lesson, `Kafka` should still work and the empty-query and no-results states should remain clear. |
| P1 | **The lesson loses the catalog’s navigation and gets to practice late.** System Design puzzle 00 uses the legacy 112 px header and announces the catalog as the current page. Two jumps share a destination. Its first diagram begins at 1130 px on the phone preview. On the homepage, keyboard activation of Portfolio moves focus to `#work` while leaving the menu open. | Bring the System Design overview and first lesson onto the registered header already used on the homepage and catalog. Close the menu after selecting an in-page link and verify the focus destination. Use one jump per target and keep a direct action to the first prediction in the first phone view. Test at widths of 320 and 393 CSS px with slugs and progress keys preserved. |
| P2 | **The demo result is hard to spot and its source focus is faint.** At 393 px, an answer typed after following the demo link started at 619 px in a 760 px frame and filled the view to 744 px. Three example buttons sit between the input and result. The source link’s measured pale outline is 1.18:1 against the success background. Both contact links use `mailto:` with no visible address. | Place the answer directly after the main submit control and preserve the initiating focus. Tab to the source and verify a clearly visible outline on the light success surface, using 3:1 as the project check. Offer a visible address usable from webmail. |
| P2 | **The portfolio’s first screen states a specialty without showing a specific shipped example.** It offers email, automation and courses. The public Wire link in the work section goes to a PR search. Tutoring has a named footer link that starts at 6730 px in the 320 px preview. | Give recruiters one visible route to a short shipped-work example with a specific, verifiable contribution. Keep Courses visible and test the service and tutoring routes with their intended visitors. Test which first clicks and examples clarify the offer before inferring an effect on conversions. |

### Phone-width measurements

Positions are from the top of each page on load. The frame widths include a 15 px scrollbar. The four frames had equal document and viewport widths.

| View | Evidence |
| --- | --- |
| Home, 320 × 760 | 61 px header. The path links begin at 806 px and work begins at 1105 px. Courses remains visible in the header. |
| Service, 393 × 760 | Demo begins at 470 px. The input begins at 714 px and the empty status region sits at 1007 px before following the demo link. Enter keeps focus on the input. |
| Catalog, 393 × 760 | Search begins at 171 px and the first course card at 596 px, down from 1289 px in the 3 December review. |
| System Design puzzle 00, 393 × 760 | Jump navigation is 156 px tall. The first diagram is 326 px wide and step dots measure 28 × 28 px against the 44 px project target. |

### 3 December 2026 · earlier baseline

**3 December 2026 · revision requested.** Review of `a7db617`, including the design-system change at `28333e2`. Revise the phone experience before using v1 as a reference for new layouts. The current type, colors and responsive layout provide a foundation. The screens need clearer priorities and a shared navigation pattern.

Two independent AI reviewers assessed the source separately. One focused on visual hierarchy and the learner journey. The other focused on accessibility, shared components and test coverage. Codex inspected the public pages in Chromium at 1363 × 936 CSS px and ran the same checkout in 320 × 760 and 393 × 760 preview frames. The review covers the [homepage](https://pachulski.dev/), [catalog](https://pachulski.dev/course/), [System Design overview](https://pachulski.dev/course/system-design/) and [first lesson](https://pachulski.dev/course/system-design/00-promise.html). Screen-reader announcements and Safari still need separate verification.

## Browser evidence

Vertical positions are measured from the top of each page at load. Browser font and viewport settings can change these values.

| View | Verified observation |
| --- | --- |
| Homepage, 320 × 760 | The Courses control is visible in the header. The course-path panel starts at 821 px, after the portfolio pitch and actions. On desktop, the header control, hero action and footer link all use the same catalog destination, while the path panel offers direct group links. |
| Catalog, 393 × 760 | The demo starts at 386 px. Search begins at 1005 px and the first course card at 1289 px. The path links occupy 206 px. At desktop width the first course card starts at 877 px. |
| Course overview, 393 × 760 | The first module starts at 850 px. In a viewed-but-unpassed session, the hero includes the full lesson title inside a two-line button, a progress line and a reset action. |
| First lesson, 393 × 760 | The header is 112 px high and the jump links take another 156 px. The first diagram starts at 1126 px. Its 420-unit drawing renders at 326 CSS px, so a nominal 19 px label displays at about 14.8 px. Step dots measure 28 × 28 px against the documented 44 px target. |
| Interaction | Press Enter on “Ada first.” The demo returns the correct answer and the active element becomes `BODY`. On the homepage, choosing “Portfolio” with Enter goes to `#work` and moves focus to the section while the popover remains open. On the first lesson, “Run SQL” and “Go deeper” lead to the same fragment. |

Each of the four sampled phone views fit within its own viewport without page-level horizontal overflow. That check established width fit. The measurements above show why the existing vertical layout still delays the learner’s next action.

## Corrections for Claude

| Priority | Finding | Change and acceptance |
| --- | --- | --- |
| P1 | The catalog’s `.reservation-preview` competes with course discovery. The four narrow links under `.catalog-hero` also take several rows. See `renderIndex` in `scripts/build-course.js`. | Put paths and search in a short catalog opening, then show course choices. Move the lab demo below the first course group or to a secondary area. At 393 × 760, show the search and a meaningful course choice on the first screen. Keep the demo reachable. Give each card one dominant course-opening action. Use distinct accessible names for actions that go to different courses. |
| P1 | Homepage navigation uses a popover. Course pages use a second-row list of portfolio links. `style.css` derives the course theme from the active link’s href and uses selectors to hide individual destinations. The generator marks the catalog as the current page even inside a lesson. | Use one compact, responsive header with a visible Courses entry. Use an explicit portal class for styling and assign `aria-current="page"` to the actual page link. Keep a section-level marker where useful. Test opening and closing by keyboard, choosing an in-page link and the focus destination afterward. Check the first screen before and after each transition. |
| P1 | Both the lesson outline and a row of equally styled chips precede the setup for the first diagram. Three generated System Design lessons (`00`, `04`, `10`) have duplicate jump destinations. See the `lesson-jumps` output in `scripts/build-course.js`. | Use a compact lesson header, a clear progress marker and one link per destination. Separate the reading column from the wider area for diagrams and code. At 393 × 760, make the first meaningful lesson step or its direct action visible without scrolling. Keep the problem and prediction sequence intact. Provide readable diagram labels and contained, signposted scrolling if needed. Apply the 44 px project target to step controls, or remove redundant dots in favor of clearly labeled controls. |
| P1 | The catalog and SQL UI use a temporarily disabled focused button. The catalog result starts hidden. The SQL live region has `display: none` while empty. Browser focus loss was reproduced in the catalog. See `course/reservation-preview.js`, `labs/sql/lesson.js` and `.lesson-sql [role="status"]:empty` in `style.css`. | Prevent a second run while preserving keyboard focus. Keep a status region available before execution and announce success or error. Confirm focus after a keyboard run, ensure progress can continue, and test the announcements with a screen reader. |
| P2 | The global heading selector outranks the lesson-specific heading rule. The later desktop-style `.course-intro` padding also overrides the earlier mobile rule. Tests verify some root palette and homepage button values while portal overrides apply on `body`. | Consolidate the portal type and spacing into a few explicit component variants. Add browser checks of computed values, keyboard focus, target sizes and catalog placement at 320, 393, 834 and 1280 px. Maintain one documented reading width and test code/table scrolling separately. |

Use the existing Atkinson typeface, blue and white surfaces, native module disclosures and functioning reservation lab as starting points. Label the main next action consistently. For a first visit offer a short “Start learning” action. After meaningful saved progress use “Continue learning” with the lesson title alongside it. Keep reset with progress management and preserve saved state. Edit course markup through the generators, then rebuild and check the output. Confirm the revised journey from homepage to catalog to overview to lesson on a phone-width preview before expanding it to other page types.

For accessibility verification use W3C’s guidance on [reflow](https://www.w3.org/WAI/WCAG22/Understanding/reflow.html), [link purpose in context](https://www.w3.org/WAI/WCAG22/Understanding/link-purpose-in-context.html) and [visible focus](https://www.w3.org/WAI/WCAG22/Understanding/focus-visible.html). The 44 px target is the project’s documented component target.

## 19 December 2026 · Tutoring on a small phone

Two independent AI reviewers kept the portrait, local coverage, exact rates and the one-problem trial. In Chromium at 320 × 760, the previous date button ran from 671 to 719 px and overlapped the bottom contact bar by 28 px. At 393 × 760 the date button was already visible. The revision shortens the trial copy and moves its concrete follow-up to the tutor introduction. The date action now sits above the bar in the 320 × 760 test. The calendar asks for a proposed day and explains the reply. The examples navigation offers fractions, percentages and sequences with their school levels.

All 24 tutoring browser checks passed on desktop Chromium and Chromium's iPhone and Pixel emulations. They cover the first-screen geometry, opening a grade-eight exercise, M04 preservation, draft invalidation and contact links before sending. Physical-device Facebook browser behavior and paid-lesson conversion remain unmeasured.
