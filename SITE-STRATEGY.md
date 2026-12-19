# Website audiences and proposed service

## What to measure now

| Route | Internet signals | Outcome to record separately |
|---|---|---|
| Polish services and case study | An offer or case visit, a case link, the enquiry demo choice, and a click to compose an email. B2B campaign codes use the existing F series. | A confirmed inquiry with a real need, an estimate sent, a paid engagement and actual time spent. Use the same time window for visits and inquiries. |
| Polish tutoring | The existing M-series campaign, visit, timetable and contact-intent events. | A conversation received, first paid lesson and return within 14 days. Record the source only when the code was supplied or the person confirms it. |
| English courses | Existing lesson and quiz signals. Guided practice additionally counts the first opening of each hint or solution on a page and a checked exercise. | A correct answer to the changed scenario without help. Opening a hint and ticking one's own completion provide different evidence. |

B2B events pass a fixed path and a validated campaign code. An email composer click records intent.
Reading or sending a message takes place outside the measurement. The site does not send message
text, unrecognized query values, full referral URLs or contact details in the event path.

The first business case is a design demonstration for the fictional Aurora salon. Real examples
require an agreed before period, the same denominator after release and approval for any client
details. The first Facebook test can show the change in one image and link to the case with a distinct
F-series code. Compare concrete conversations and paid engagements against time spent preparing
each post before widening distribution.

For return visits to courses, prioritize a short series of runnable incidents. Suggested sequence:
retry ordering and cancellation, safe payment replay, a slow database feed, and diagnostic logs
that keep credentials out. Each piece should let a reader change one condition and prove the resulting
behavior on a local fixture.

**4 December 2026.** The site serves four different visitor tasks. Keep the homepage as Mateusz’s professional identity and give each audience a destination it can share directly. Use the same [component catalogue](DESIGN-SYSTEM.md) across the routes.

## Service direction · 4 December 2026

Mateusz asked for a coherent offer that shows one concrete job and reads naturally for a Polish customer. Keep the portfolio in English. Its menu and footer name the Polish destination as “Business automation (PL)”. The [Polish landing page](automatyzacja/) opens with a simulated business inquiry and a separate local contact route.

| US reference | What we applied |
| --- | --- |
| [Elevanta Labs · service-business demo](https://elevantalabs.com/) and [Skillful Hands case](https://elevantalabs.com/work/skillful-hands) | Show the incoming message and exactly what the team gets. Include a human decision at the end. Elevanta discloses common ownership with the case business. |
| [XRAY · The Sociable Society](https://www.xray.tech/case-study/the-sociable-society) | Name the manual step the workflow removes, and agree how to observe the change. Our example measures preparation time and corrections alongside the client’s baseline. |
| [Zapier · Results Grow](https://zapier.com/blog/how-zapier-tables-and-chatgpt-prevent-missed-sales-leads/) | Start with one inbox problem for a crew already on a job. Our scope starts with one channel, one kind of inquiry and one output. |

The simulation uses two synthetic messages about air-conditioner installation. The visitor can compare a complete inquiry with one that needs clarification. Staff approve any reply and decide price and timing. A full input/output example remains readable without JavaScript. The service page exposes the contact address and uses its own localized preview image. The benchmark examples are provider-authored and inform the page structure. The public page describes what a pilot measures and makes no claims about realized results.

## Independent AI walkthroughs

Two reviewers inspected the site independently, each taking two roles. Their observations concern the source, information hierarchy and visible claims. First-click predictions are hypotheses. They did not interview visitors or observe buying behavior.

| Visitor and task | What the existing site offers | Gap and proposed destination |
| --- | --- | --- |
| Recruiter on a phone. Confirm Android/KMP experience and reach Mateusz. | The homepage gives the role, availability and email. Menu → Portfolio reveals shipped work and links to the Wire PR search. | Keep the homepage as a CV and make a short Android/KMP work section easy to reach. Use one concrete example with Mateusz’s role, the change and a directly checkable reference. |
| Owner of a small business without IT. Reduce time spent sorting and replying to requests. | The Polish [service page](automatyzacja/) demonstrates turning an incoming message into a quote request and flags missing details. | Start with one intake path. Confirm the manual task and measure whether staff can prepare a useful quote with fewer corrections. |
| Parent near Wschowa. Find math help for a class-eight student, the rate and how to ask about a time. | The separate Polish tutoring page already has the class-specific rate, formats, introductory meeting and contact. Review found no homepage path before the menu pilot. | The homepage footer names the subject and links to the tutoring page. Use its direct URL for parent-facing links. Test whether parents find the new footer entry from the homepage. |
| Developer learning system design. Find a runnable exercise. | The course catalogue has separate distributed and mobile System Design routes. Reservations cover competing backend requests. The mobile course links to a two-phone offline sync lab. | Keep Courses visible. Use those examples when testing whether visitors can distinguish the two learning paths and open a runnable exercise. |

## First service hypothesis

The initial offer starts with one enquiry process. Price each pilot by scope and state implementation, tools and support separately. A planning example of 12–16 hours at PLN 165/hour is PLN 1,980–2,640 before tool charges. That is an effort estimate for a small pilot with prepared sources and a handover, subject to discovery and testing.

A generative version could retrieve approved text on a server, pass its excerpts to the model and cite the source in the result. It needs a server-side key, a usage limit, and test questions that should trigger a handoff. At an illustrative 2,000 input and 300 output tokens per answer, 1,000 GPT-5.4 mini answers cost about USD 2.85 in model tokens. Hosting, retrieval, tool calls and maintenance are separate. See the [model rates](https://developers.openai.com/api/docs/models/gpt-5.4-mini) and [retrieval documentation](https://developers.openai.com/api/docs/guides/retrieval).

For a small business with a shared inbox, offer a pilot for one kind of enquiry. A new enquiry gets classified and a reply is drafted. A staff member approves or corrects the draft before sending it. Unclear enquiries and failures go back to the existing inbox. The owner can pause the automation and continue using the inbox manually.

Show one ordinary enquiry and one ambiguous enquiry in a synthetic demo. Define the handover in advance. Include who owns the accounts and data, what staff can change, how to pause the workflow and what support the pilot includes. Discuss price and scope after identifying the workflow. Measure minutes per enquiry and corrections against the client’s baseline if a real pilot runs. The reservation demo can illustrate software design quality. The service page needs its own demonstration of the proposed enquiry workflow.

The [OECD D4SME survey](https://www.oecd.org/en/publications/empowering-smes-in-the-age-of-ai_bf5a9816-en.html) reports time for training, maintenance costs and skills gaps among surveyed businesses. Its sample was non-representative. Use it as background for questions about adoption and handover. Local demand, willingness to pay and impact are open questions.

## Validation before expanding the homepage

Use the same tasks on the current homepage and a prototype with clear route labels. Start participants on a phone. Ask what they would click and let them continue without hints. Record the first click, completion, wrong turns and where the wording was unclear. Test tasks with people who actually fit the roles. Use synthetic data for prototypes and stop at the contact step. This follows the distinction between assumptions, research questions and actual user needs in the [GOV.UK Service Manual](https://www.gov.uk/service-manual/user-research/plan-user-research-for-your-service).

For demand, ask a few owners to describe the last week of enquiries. Learn which steps repeat, how exceptions are handled and who could own the process after handover. Test one narrow offer based on those observations. Strong evidence is a buyer willing to scope a paid pilot. Attractive copy, simulated preference and time saved in a toy demo are earlier signals.

## 19 December 2026 · Workshop site and intake

The [Workshop Podnośnik concept](automatyzacja/case-study/warsztat/) pairs a driver-facing form with the corresponding message in the workshop inbox. Two fictional roles lead to separate routes: routine service with the vehicle known, and diagnosis with details to confirm. The business would own the mailbox and approve the appointment by phone. The demo uses preset values and renders everything in the browser.

| Reference | Adopted pattern | Evidence boundary |
|---|---|---|
| [Seota · Car Care Central, Texas](https://seota.com/portfolios/car-care-central-website/) | Phone-first access to common tasks. We show opening hours, service scope and the request action without requiring a visitor to read a service catalogue. | Agency case description. The page gives no isolated effect for a contact action. |
| [WerkstattFlow · workshop websites, Germany](https://www.werkstattflow.de/website-kfz-werkstatt) and [Ulus-Webdesign · workshop intake, Germany](https://ulus-webdesign.de/online-terminannahme-werkstatt) | Keep service, car and callback details together. A requested day becomes an appointment after the workshop checks capacity. | Published design approaches. Applicability to a specific workshop still needs a visit and actual enquiry samples. |
| [d1ma · Vogel Handwerk, Germany](https://www.d1ma.de/projekte/vogel-handwerk) | Compare real web enquiries and operator follow-up across defined windows. | The provider reports outcomes after a combined redesign and marketing/technical changes. Those figures cannot identify which design detail produced an effect. |

Keep the registered cream and pine palette, Literata headings and Atkinson interface text. The offer now opens with a demonstration of the work and keeps a separate contact action. Give each concept the same depth only when the example can show what someone sees, what the business receives, who decides, and how to measure the result. Sources include agency descriptions and self-reported outcomes. No comparable cross-market conversion result was used to choose the colors or estimate revenue.

Workshop counters distinguish opening the case, running a sample and going to the service contact. These are navigation and prototype signals. The case proposes tracking actual enquiries and the fraction missing basic information on equal windows before launch and at 30 and 90 days. Real participant tests and delivery from an actual workshop form remain open.

Two independent AI walkthroughs prioritized getting to the case from the first phone screen and keeping a direct route from the driver panel to the inbox. In Chromium, the first case link now starts at 484 px at 320 × 760 and 434 px at 393 × 760, compared with 596 and 547 px for the previous first case link. Both complete and incomplete requests, keyboard focus, no-script reading, the video resource and fixed campaign propagation are covered by the browser suite. The 20-second silent MP4 shows both scenarios using captures of the actual prototype. Native Safari and live workshop delivery are pending.
