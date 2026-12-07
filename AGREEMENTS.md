# Agreements with Mateusz (read this first in every new session)

Everything decided in conversation, so it isn't lost when a session ends. Sprint history and to-do lists live in
`SPRINTS.md`; how to write a puzzle lives in `.claude/skills/course-author` and `course-clarity`.

Read [HANDOFF.md](HANDOFF.md) for the latest Claude/Codex exchange and leave the next session a dated reply.

## Priorities (2026-11-18, in order)

1. **Kotlin Multiplatform, really deep.** Close every gap an Android engineer needs to ship KMP to iOS. New
   modules are appended after the existing ones (no renumbering). Plan: `SPRINTS.md` → Sprint 13.
2. **Compose Multiplatform**: deepen the existing course `_course/compose/` (it assumes the KMP course). Early drafts of
   a foundations module (what a composable really does, the tree Compose remembers, who read that state) are on
   the branch `backup/kmp-cmp-drafts`, to fold in after its first puzzle. Plan: Sprint 13.
3. iOS for Android developers (KMP needs it): five building blocks from the review, in Sprint 12/13.
4. **Bluetooth (BLE) is paused.** Its review findings stay in Sprint 12 for later.
5. Then **UX and UI designer reviews** of the course section, and the redesign. **Content first, UI after.**

## Also agreed (21 November 2026)

- **Tutoring (`korepetycje/`, Polish):** first maths pupils are the goal. Publish only where official APIs or the owner's
  own tap allow it; anything Mateusz can do from his phone in one tap is welcome (`/korepetycje/udostepnij/`,
  GitHub Actions "Run workflow"). Plan and steps: `TUTORING.md`.
- **The blog (learning log, `learning/`):** make it perfect **before the first post**: design, reading flow, sharing
  preview, and a first article that's verifiably correct.
- **Hands-free mode:** learning by talking with the site, "like we talk, but better": one tap to start, then voice
  only: browse, open a lesson, hear it, ask, interrupt, go back. **In English.** Plan: `SPRINTS.md`
  ("hands-free course navigation"); needs a small server-side session service for the voice provider key.

## Courses lead to expert (21 November 2026)

Mateusz: "mega complete, leading to expert". Every course gets a `ROADMAP.md` from its first puzzle to expert level
(shipping and maintaining it in production), and modules are written in that order. A course isn't "done" until
its roadmap is written and strict-reviewed. Order: KMP and Compose Multiplatform (in progress), then **JVM internals
and system design** (both courses: mobile `sysdesign` and distributed `system-design`; Mateusz: "mega important"),
then iOS, then the rest.

## AI Lab and music breakdowns (agreed 21 November 2026)

- **AI Lab:** a section beside the blog with reproducible comparisons of AI approaches and tools on the same task:
  identical inputs, pinned versions, results table (correctness, time, cost, fixes needed), raw outputs and the
  script in the repo, a "when to use what" verdict, small-sample caveats, synthetic or public data only, keys stay
  with Mateusz. Optional "living benchmark" re-runs via GitHub Actions. First experiment: one agent vs writer +
  independent reviewer on course puzzles (data from our own work: reviewers found errors the writers missed).
- **Music, Side C: breakdowns of electronic-music classics.** Mateusz writes the transcript (the track's parts and
  what the artist uses); Claude structures it, checks gear and technique claims against primary sources
  (interviews, manufacturers), and adds how to rebuild each idea on his rig. Commentary and analysis only: link to
  official audio, never embed or copy recordings, lyrics or scores.

## How we teach (non-negotiable)

- Write learner-facing tutorials, exercises, diagrams, quizzes and solutions in English. **Everything in the
  course portal is English, including anything spoken** (voice navigation, narration, a voice tutor). The Polish
  tutoring page (`korepetycje/`) stays Polish: it serves local pupils and parents.
- Keep the click-by-click concept everywhere: every lesson is a short step you can follow in your head, the next
  one unlocks after the checks, and nothing is skipped or assumed.

- **Foundation first**, like mathematics: no concept is used before it's taught. Each puzzle has one core idea,
  a step-through diagram, an analogy, three checks, and sources with exact quotes that were fetched and verified.
- **The deeper the better**, through the **depth ladder**: the main path of a course must stand on its own; any
  block can open an optional, tracked, never-gating "Go deeper" floor (e.g. compiler → how compilers work,
  CPU → how a CPU runs instructions). Floors live in foundation courses ("Computers from the ground up",
  "How code becomes a program"). Design details: Sprint 13.
- **Strict-learner gap hunt** after every new module (fresh reviewer with the real learner profile): every word
  used before it's taught, every leap, missing puzzles, overloaded puzzles. Missing puzzles get written.
- **Lint must stay clean** (`node scripts/lint-course.js`); never weaken a rule to pass it. Words that slip through
  go into `_course/jargon.json`.
- Look at every new diagram (`node scripts/shoot-course.js <course>`, `.shots/<course>/strips/`): no overlaps.

## The learner's experience (goals for the UX/UI pass)

- "As easy as possible to follow", **track progress**, and a **better overview of the courses** (path across
  courses, what's next, how deep you've gone). Mateusz feels it's "not great yet" and "not beautiful yet".
- Progress is saved **by puzzle slug** in the browser (`course:<id>:done`), with export/import on
  "Your learning"; old numeric saves migrate through `_course/progress-legacy.json`. **Before renumbering any
  course, add its current order to that file** if it isn't there.

## Music section

- Mateusz's hobby; sketchbook / hand-drawn look with watercolour colours (he liked it; not AI-generic).
- Devices are drawn from real panels via `scripts/devices.js` (PERfourMER MKII, Grand Canyon, NightSky,
  OXI One MKII, Digitone II): reuse these models for any future tutorial and animation.
- Digitone/FM content follows the `synth-tutorial-builder` skill: every value checked against the manual,
  ≈ marks starting points, and a separate manual review before publishing.

## Working rules

- **Two assistants work on this repo** (Claude and ChatGPT). Start every session with `git fetch` and merge
  `main` first; never force-push; keep each change in its own commit so the other can follow.

- Work in sprints: plan → build → review → fix → ship → log (`SPRINTS.md`, each course's `REVIEW.md`).
- Deploy = push to the session branch and to `main` (Mateusz authorised merging without waiting).
- **Use tokens well:** at most two content agents at a time, each in its own course folder (never two in one
  course: renumbering collides); reviews are read-only and run after content. Agents don't commit; the main
  session integrates, runs the full tests, and deploys.
- No employer details on the public site (check `_learning/.private-terms`); no personal data in requests to
  outside services; LinkedIn posts are drafts only.
- Analytics: GoatCounter, cookie-free, counts only on pachulski.dev. **Mateusz still has to create the
  "pachulski" account.** Pending decision: Kotlin Playground for runnable snippets (sends code to kotlinlang.org).

## How we get to "perfect" (6 December 2026)

Mateusz: make everything perfect, and the texts natural, "human to human". The method, for any page, puzzle or experiment:

1. **Read real examples first.** Before writing for a new audience, read how real people in that field write (for tutoring: real tutor ads on e-korepetycje.net and OLX). Copy the register, not the clichés.
2. **Write, then hand it to fresh readers who know nothing of our conversation.** One plays the real reader (a parent from near Wschowa, a beginner Kotlin developer), one plays an editor who hunts calques, AI-style "Label: text" lines and wrong register. Ask the owner's question: what sounds unnatural, what's missing, would you act on it?
3. **Fix what two readers agree on first**; one reader's taste is a suggestion.
4. **Compare, don't just score.** When rewriting, give the same prompt to a fresh reader for the old and the new version in parallel. Ship the new one only if it wins (JVM puzzle 8: 5 → 7).
5. **Never invent** reviews, results, numbers or experience to make a text stronger. Write "not yet" instead, and list the open questions for Mateusz.
6. **Measure in the real world when possible**: questions parents actually ask, messages per visit, tests that catch hidden bugs. A reader's score is a proxy.

Writing rules for Polish pages are in `TUTORING.md` ("Jak piszemy"); for course text in `.claude/skills/course-author`.

## Direction (7 December 2026)

The site grew into nine sections for five audiences. Decision: pachulski.dev has **two pillars for one reader**, an Android/KMP engineer who wants to understand how things really work.

1. **Courses**: how Android, KMP and the JVM really work, foundation-first (order: see Priorities).
2. **Measured**: what really works when coding with AI, measured on real code and explained.

Everything else supports these or stays separate. The learning log holds small notes that feed the two pillars. The home page is the CV. Tutoring and business automation are separate Polish pages outside the main flow. Music is a separate side. **Guides were removed** (7 December): the official docs already cover that, so configurations come back only as measured results.

## What we publish (7 December 2026)

Mateusz: "not just any content; it has to be good." Every type of page has its own bar, and nothing ships below it. When existing content falls below its bar, fix it or remove it.

### Measured: the significance test

A piece ships only if all of these hold. Check them before the runs, not after.

1. **A real question.** It is a decision a working engineer makes, such as which prompt, which hook or which way to test. Show where people ask it: a thread, an issue or a tool's claim.
2. **It could go either way.** Write the prediction down before running. If no outcome would surprise anyone, skip it.
3. **Hard enough to separate.** The bare condition must fail sometimes. Pilot two tasks first, and if everything passes (as in #003), make the tasks harder before running everything.
4. **One headline sentence that stops a senior engineer**, with a number, for example "the agent locked in a real bug in 7 of 8 runs". If it can't be written, it isn't ready.
5. **The mechanism on one real example.** Use the real code, the agent's actual output and the technique explained on that example. The reader learns why.
6. **One thing to change tomorrow**, and why it works.
7. **New, or newly useful.** Search research (arXiv) and blogs first. If the finding is already known, say so on the page and cite it. Publish only if we add what they lack: the mechanism shown on real Kotlin or Android code, and a concrete setting with a measured before and after. If research already answers the practical question as well (as ImpossibleBench does for agents cheating to make tests pass, including that a one-line instruction stops most of it), don't run it.
8. **Checkable and honest.** Data and scripts go at the bottom; the article stands without them. Limits, stopped runs and exploratory parts are named.

Applied on 7 December: #001 and #004 pass and stay. #002 and #003 had every condition pass every test (point 3), so they were removed. Once GoatCounter is verified, check reads per article after two weeks and keep what people actually read.

Every conclusion, from Measured or from a course experiment, also gets a card on `measured/findings/` (Mateusz, 7 December: "a page of conclusions I can open and check"). Research findings we only cite are marked "research", not "measured here".

### Courses: the depth test

Courses must go deep: the place an engineer goes when the docs and tutorials stop explaining. On top of the clarity bar (course-clarity: a fresh learner scores at least 8/10), each puzzle must pass all of these:

1. **Deeper than the docs.** It answers a "why" that the official docs and the usual tutorials don't, for example why `remember` survives recomposition, or why a Flow loses its type in Swift. If the docs page already says it all, link the docs instead of writing a puzzle.
2. **One layer down.** It shows the mechanism one layer below the API the reader calls (the slot table under `remember`, the state machine under `suspend`, the Binder transaction under `startActivity`). Each layer goes in its own puzzle.
3. **Traced to the real thing.** The mechanism is checked against source code, a spec or a run in this session, with a pinned version (refs.json), not retold from a blog.
4. **Predict, don't memorise.** At least one check changes a condition the page didn't show and asks what happens. A learner who only memorised the text gets it wrong.
5. **The production failure.** It says what goes wrong with this mechanism in real apps, how it shows up (crash, log, profiler) and how to confirm it.
6. **On the path to expert.** It has its place in the course ROADMAP.md, which leads to shipping and maintaining the topic in production.

### Learning notes and labs

- **Learning note:** one thing Mateusz learned, checked by running it (the note says how), with the "click": the sentence that made it make sense. Notes feed courses and Measured.
- **Lab:** something you run that shows what reading can't (a race, a deadlock, a deleted file still taking space), linked from the puzzle it belongs to.

Applied on 7 December: all 6 learning notes and all 16 labs meet their bar. Every note was checked by a run, and every lab is linked from a puzzle. The courses have not been audited against the depth test yet. That audit goes course by course, starting with KMP (priority 1).
