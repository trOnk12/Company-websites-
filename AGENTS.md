# Repository instructions

Read `AGREEMENTS.md` and the latest `HANDOFF.md` entry before changing the site.

For interface work, select a component and variant from `DESIGN-SYSTEM.md`. The canonical implementation is `scripts/design-system.js`, with live examples at `design-system/`. Reuse it for new occurrences of the same interaction. Keep ordinary content in semantic HTML.

Add a component or variant only after Mateusz approves an explicit addition to the registry. Explain the missing use case, name the existing variants considered, and supply a live example and an acceptance test. For a legacy screen, migrate the edited interaction to an existing variant when it fits.

Rebuild generated pages with `npm run build:course`. Run `npm run check:course`, `npm run check:design` and the relevant browser checks. Preserve course URLs and progress keys.
