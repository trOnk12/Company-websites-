# Review log: LLMs for mobile engineers

Every course-clarity run adds a row. Pass bar: lint clean, every puzzle and diagram at least 8.

| Date | Version | Lint | Scores | What the review found → what changed |
|---|---|---|---|---|
| 2026-11-17 | v1: module 1 (6 puzzles) | clean | correctness/clarity: 8/9 · 8/9 · 8/9 · 8/8 · 9/9 · 6/8 (one combined ML engineer + learner reviewer); pictures checked from the contact sheet | Gemini Nano runs only for the top foreground app, with per-app request and battery quotas (verified in ML Kit GenAI docs); the Prompt API is beta; cancelling must reach through the proxy to the model; latency grows "mostly" with the answer; tokenizer splits vary; why temperature 0 still varies; prompt caching; Firebase AI Logic; stale labels in the sampling diagram. → All fixed. Next puzzle planned: what a call costs and how it fails (max_tokens, output pricing, rate limits, structured output). Not re-scored after these fixes. |
| 2026-12-31 | Coding agent practice, chapters 3–6 | clean | Independent clarity 9, 8, 9, 8. Correctness 9, 9, 10, 9. Diagrams before 8, 7, 7.5, 8 and after 9.5, 9, 9, 9.5. | The original fails at 900 and the minute patch fails at 901. Both now appear in the review. Changed the four prediction prompts, made the wrong-charge direction explicit, added a case where leaving the code alone is right and moved predictions before examples in the export. Rechecked diagrams on 320 and 1280 px. No text overlap, question skipping by keyboard or dot, or broken reveals. Scores are agent reviews. A human transfer exercise is still proposed. |
