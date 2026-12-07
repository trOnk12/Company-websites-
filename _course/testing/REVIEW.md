# Review log: Testing your tests

Every course-clarity run adds a row. Pass bar: lint clean, every puzzle and diagram at least 8.

| Date | Version | Lint | Scores | What the review found → what changed |
|---|---|---|---|---|
| 2026-12-07 | v1: module 1 (3 puzzles) | clean | not yet scored by a fresh learner (usage budget); diagrams checked from the contact sheet by the author | Written so Measured #004 can link here instead of explaining mutation and property testing inline. Sources fetched this session: PIT basic concepts and home page, kotest property testing and shrinking pages, Wikipedia "Test oracle". Contact sheet: fixed labels cut off at the right edge, leftover letters (`only-N` must not be combined with `sN`). Next: run the strict-beginner pass. |
| 2026-12-07 | v1.1: after the strict-beginner pass | clean | fresh learner: round 1 → 7 · 7 · 6; round 2 (same reviewer, revised text) → 9 · 9 · 8; all 9 questions answered right and sure | Round 1: version format never explained; oracle/spec used in the diagram before defined; "every test compares" contradicted by tests that skip the compare step; equivalent mutant vs unchecked result not separated; property diagram's failing input had no repeated number; weak vs sharp rule unclear; lock analogy muddled → all fixed. Round 2: "bump", "test suite", version vs pre-release part, how `>` compares versions, why the helper oracle doesn't share the bug → fixed. Picture review (pass 2b) not run yet. |
