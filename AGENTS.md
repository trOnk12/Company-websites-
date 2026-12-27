# Repository instructions

Read `AGREEMENTS.md` and the latest `HANDOFF.md` entry before changing the site.

For interface work, select a component and variant from `DESIGN-SYSTEM.md`. The canonical implementation is `scripts/design-system.js`, with live examples at `design-system/`. Reuse it for new occurrences of the same interaction. Keep ordinary content in semantic HTML.

Add a component or variant only after Mateusz approves an explicit addition to the registry. Explain the missing use case, name the existing variants considered, and supply a live example and an acceptance test. For a legacy screen, migrate the edited interaction to an existing variant when it fits.

Rebuild generated pages with `npm run build:course`. Run `npm run check:course`, `npm run check:design` and the relevant browser checks. Preserve course URLs and progress keys.

## Explain what causes the result

Across articles, labs, courses, games and examples, show the decision behind each surprising result. Begin with the user's action and expected outcome. Follow one example through the actual input, its source, prior state, the condition evaluated with concrete values, the branch taken or skipped, and the visible consequence. Explain why the mechanism exists, which evidence is lost and where it can still be checked. A service returning a value is a step to explain.

Keep the final question fixed and change one earlier input or decision when possible. Show a working control, the failure and the repair. Label illustrative dialogue and deliberately substituted data where they first appear. Connect the explanation to verifiable code, a trace or a runnable experiment. State what the evidence cannot establish.

Open each direct link on a narrow phone without the surrounding post. Have a fresh reader explain why the result follows and predict a changed case. Fix any step they had to supply from experience. Browser checks complement this review.
