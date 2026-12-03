# Portal design system

The [peer review](DESIGN-REVIEW.md) records the current v1 findings and the work required before adopting it as the reference for new portal layouts.

Use the [homepage](index.html), [course catalog](course/index.html) and [first system design puzzle](course/system-design/00-promise.html) as examples. Shared tokens and components live in [`style.css`](style.css). Edit the course templates and rebuild the generated pages with `npm run build:course`.

| Element | Implementation | Use |
| --- | --- | --- |
| Page and text | `--ui-canvas`, `--ui-surface`, `--ui-ink`, `--ui-muted` | Set a clear reading hierarchy. Use muted text for supporting details. |
| Main action | `.button.primary`, `--ui-primary` | Choose one prominent action for a section. Keep secondary actions on the surface color. |
| Navigation | `.home-nav`, `.lesson-jumps` | Keep the catalog link visible. Use compact link groups for page destinations. |
| Panels and cards | `.feature-panel`, `.course-card`, `.course-module` | Use a dark panel for an interactive example or a group of paths. Use light cards for courses and lessons. |
| Reading surface | `.puzzle.course-top` | Keep the explanation narrow enough to read. Let the diagram and code use the full reading column. |
| Exercise result | `.reservation-result`, `.lesson-sql` | Report the observed result next to the controls. Use explicit outcome text and announce changes to assistive technology. |
| Focus and touch | `--focus`, `--ui-target`, `--ui-radius-control` | Keep the focus outline visible and use a 44 px minimum target at the default font size. |

Reuse Atkinson Hyperlegible Next for the portal interface and reserve monospace for code and observed output. Use `--ui-pad`, `--ui-gap` and the shared corner radii before adding a new spacing or shape value.

For new components, check the page at 320 px and at desktop width. Verify that keyboard order follows the layout, controls have visible focus, and exercises announce a result or an actionable error. Check that the ordinary course links still work with JavaScript unavailable.
