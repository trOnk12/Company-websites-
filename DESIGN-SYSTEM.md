# Portal design system

The [live component catalogue](design-system/index.html) shows each supported variant. [`scripts/design-system.js`](scripts/design-system.js) defines the component names, allowed variants and markup. [`style.css`](style.css) defines the appearance. The homepage header, course catalogue and automation service page use these components. The remaining page templates are migration work tracked in the [peer review](DESIGN-REVIEW.md).

| Component | Available variants | Decision |
| --- | --- | --- |
| `site-header` | `menu` | One header per page. Keep Courses and Articles visible on phones. Show AI experiments, Portfolio and Contact inline from 56rem. Group Android accessibility and both review languages under Services. The Polish and Dutch pages keep their local contact visible. Mark the language of separate audience routes. |
| `action` | `primary`, `secondary`, `text` | Choose one primary action per section. Use secondary for a supporting action and text for low-priority navigation. Give links a destination and buttons a behavior. |
| `section-nav` | `links` | Use for a short set of distinct destinations on the same page. |
| `course-card` | `new`, `started` | Show the course title as the main link. Show the previous progress and the continuation link after the course has started. |
| `disclosure` | `plain`, `module` | Use plain for supporting details and module for a curriculum entry. Use the native disclosure. |
| `feature-panel` | `dark` | Use for an optional demonstration or grouped learning paths after the page’s main task is clear. |
| `search-field` | `search` | Use a visible label and show results close to the field. |
| `status` | `idle`, `pending`, `success`, `error` | Keep the live region present and describe the outcome in words. Keep the initiating control focused while preventing duplicate runs. |

Choose an existing variant and pass its content to `render`. Use semantic HTML for ordinary headings, lists, and paragraphs. Use the existing component for the same interaction on a new page. Propose a change to this list only when the current components cannot represent a demonstrated need. Include the existing variant considered, a live example and an acceptance check. Add approved components to the registry before using them on production pages.

```js
DS.render('action', 'primary', { text: 'Browse courses', href: '../course/' });
```

## Shared design values

| Role | Tokens | Use |
| --- | --- | --- |
| Background | `--ui-canvas`, `--ui-surface`, `--ui-tint` | Page, component surface and quiet selected area. |
| Text and actions | `--ui-ink`, `--ui-muted`, `--ui-primary`, `--ui-primary-hover` | Main text, supporting text and interaction. |
| Feature | `--ui-panel`, `--ui-panel-surface`, `--ui-panel-border`, `--ui-panel-muted` | Optional dark panel and its interior surfaces. |
| Space and sizing | `--ui-pad`, `--ui-gap`, `--ui-target` | Component padding, gaps and 44 px project target at default text size. |
| Shape | `--ui-radius-control`, `--ui-radius-card`, `--ui-shadow` | Control and card shapes, with a light shared shadow. |

Use Literata for editorial headings, Atkinson Hyperlegible Next for interface text and monospace for code and observed technical output. The current palette combines warm paper surfaces with dark green controls. Keep prose readable on narrow displays and check scrollable diagrams and tables separately.

Run `npm run build:course` after editing the registry. Run `npm run check:course` and `npm run check:design` before publication. The check rejects unregistered variants in the covered pages and requires a live example for each registered variant. Review the first view at phone and desktop widths. Verify visible focus and announcements on an interactive path. The catalogue’s course links and menu work as HTML when scripts are unavailable.
