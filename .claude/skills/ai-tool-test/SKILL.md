---
name: ai-tool-test
description: Find a trending AI coding tool (Claude Code skill, plugin, MCP server, agent CLI, prompt technique) whose claim nobody has independently checked, test it on real Kotlin, Android or backend work against a cheap control, and publish it on pachulski.dev/measured as a reproducible source the community can cite and rerun. Use when Mateusz says "find something amazing and test it", "test this AI tool", "is X worth it?", names a tool, or asks for the next Measured experiment. Pick the tool yourself unless he names one.
---

# AI tool test

Measured (`measured/`) answers one question per experiment: **does this popular AI tool do what it claims, on real work, compared with the simplest alternative?** The goal is that a developer arguing about the tool on Hacker News, Reddit or X links to our page as the evidence, because it is fairer, more open and easier to rerun than anything else out there.

Mateusz's bar: AI tools only, never easy self-graded content, never plain Kotlin benchmarks, and a result worth sharing, including when the hype doesn't hold. Don't wait for him to name tools: caveman was only an example.

References: `measured/001-caveman/` (chat answers, token cost) and `measured/002-*` (agent sessions on real projects, graded by hidden tests). Reuse their structure.

## What makes an experiment a community source

Every experiment must meet all of these. If one can't be met, say so on the page.

1. **A real argument.** The tool is popular (stars, installs, front-page posts) and its claim is unverified or disputed. Search for existing independent tests first and cite them.
2. **Pre-registered.** Tasks, hidden tests, rubric, conditions and the expected outcome are written and saved before the first run. Commit them first (or record the time) so nobody can say the tests were fitted to the results.
3. **Fair to the tool.** Run it the way its author intends: current version, recommended setup, verbatim text. List every deviation (for example "skill text read from a file instead of the Skill tool") and why it shouldn't matter. Quote the author's claim and caveats exactly.
4. **A cheap control.** Always compare three things: no tool, the tool, and the cheapest thing that could do the same job (one line in CLAUDE.md, a built-in feature). This control is what makes results surprising and useful.
5. **Graded by machines, not by me.** Code is graded by hidden tests the agent never sees. Each hidden suite is proven passable by a reference solution, and the starting code is shown to fail it. Prose is graded only against facts written before the runs.
6. **Costs as billed.** Billed output tokens (thinking included), input tokens, wall time, tool calls. Name the model.
7. **Enough runs, variance shown.** At least 2 runs per task and condition, totals plus per-task tables, and how much runs of the same cell differed. No claim the data can't carry.
8. **Fully reproducible.** Publish the tasks, prompts, every agent's final code and summary, hidden tests, reference solutions, `results.json` and the kit scripts, with one command to rerun. Pin the tool's commit and the model.
9. **The mechanism, not just the score.** Explain *why* (for #001: hidden thinking tokens). Label estimates as estimates.
10. **Shareable.** A one-sentence headline with a number, a TL;DR a reader can quote, and a ready-to-paste post (below).

Before anything else, apply "What we publish: the significance test" in AGREEMENTS.md. An experiment that fails it is not run.

## 1. Find the tool

Run these searches in one turn (extended mode):

- What is most-starred or most-installed right now: Claude Code plugins and skills (awesomeclaude.ai, skills.sh, claudepluginhub, awesome-claude-plugins), MCP servers (official MCP registry), agent CLIs.
- What developers argue about: Hacker News, Reddit r/ClaudeAI and r/ChatGPTCoding, dev.to, X.
- Whether anyone already tested it independently.

Choose the tool with the biggest gap between popularity and evidence. It must have a measurable claim, run here (text injected into the prompt, or installed from npm, PyPI or GitHub into the scratchpad after reading its code), and matter for Kotlin, Android or backend work. Skip tools already on `measured/index.html`. Record the version or commit, the licence and the exact claim.

## 2. Design (before any run)

Folder layout in the scratchpad, `<exp>/`:

```text
tasks/<T>.txt          the task as a developer would type it (fixed function signatures)
tasks/<T>/             optional starting files (e.g. buggy code plus its visible tests)
hidden/<T>Test.kt      hidden tests: edge cases the spec states but quick code misses
ref/                   reference solutions that pass every hidden test
conditions/<C>.txt     text added for each condition: none.txt (empty), control.txt, tool.txt
tool/                  the tool's files, if the agent should read them ({TOOL} in conditions)
```

- **Tasks:** 4 to 8 real tasks. Mix new features and bug fixes. Write specs a careful engineer can satisfy completely; every hidden test must trace to a sentence in the spec. Good sources of difficulty: standards with subtle rules (SemVer), money and overflow, parsing edge cases, coroutine cancellation and virtual time.
- **Prove the tests:** `HIDDEN=<exp>/hidden kit/grade.sh <T> <exp>/ref` must pass everything, and the starting code of a bug-fix task must fail.
- **Agent-session experiments** (for workflow tools such as Superpowers or TDD skills): `python3 kit/make_runs.py <exp> 2` creates one Gradle workspace and one prompt per run. The agent works alone, writes files and runs Gradle.
- **Answer-only experiments** (for style or prompt tools such as caveman): one prompt per run with no workspace, graded by tests on the extracted code and by fact lists. See `measured/001-caveman/data/`.

## 3. Run

- One fresh subagent per run: Agent tool, `subagent_type: general-purpose`, a fixed model, prompt: "Read the file <prompt path> with one Read call, then do exactly what it asks. Your final report is your reply to that user message, and nothing else."
- At most 20 subagents at once, and about 12 when each run builds with Gradle (4 CPUs). Launch every condition in the same batch so machine load is equal.
- Save `<exp>/runs.json` (`{"T1-tool-r1": "<agentId>"}`) right after launching.
- Grade with `python3 kit/analyze.py <exp> <session tasks dir>`. It is safe to rerun as agents finish. Never read a transcript into context.

## 4. Analyse honestly

- Correctness first: hidden tests passed, per task and condition, and which tests failed and why (open the agent's code).
- Then cost and process: tokens, time, Gradle runs, the agent's own tests, whether it actually used the tool (`tool_files_read`).
- Check the tool's claim line by line: holds, partly holds, or doesn't hold.
- Look for the mechanism, and write down what would change the conclusion.

## 5. Publish

- `measured/NNN-slug/index.html` with: hero number, TL;DR (3 bullets), the tool's claim quoted, setup and deviations, results (bar chart plus tables, per task), why, what the agents did differently, what to do, limits, "check it yourself" with every data file, and a "cite this" line (`Pachulski, M. (2026). <title>. pachulski.dev/measured/NNN-slug/`).
- `measured/NNN-slug/data/`: tasks, conditions, prompts, hidden tests, reference solutions, each run's final code and summary, `results.json`, a copy of the kit, and the tool's licence and notice next to any copied text. Strip absolute scratchpad paths from published files (replace with `<workspace>`).
- Licence and trademark: use the tool's name only to refer to it, and say the test is independent and not endorsed.
- Add each conclusion as a card on `measured/findings/index.html` (one sentence, the number, "Do this", the source).
- Add a `report-entry` at the top of `measured/index.html`, add the page to `scripts/check-design-system.js`, and update the home-page sentence under #work if the new result is stronger.
- Never put the session's own model identifier in the repo; the model under test is named because it is part of the result.
- Run every check (`npm run build:course`, `check:course`, `check:design`, `check:learning`, `check:automation`, `node scripts/build-music.js --check`, `python3 scripts/check-site.py`), screenshot at 390 px and 1280 px, commit, `git fetch origin main && git merge`, push to the work branch and `HEAD:main`.
- Add a HANDOFF.md entry. Send Mateusz the link, the headline number, and a ready-to-paste post (under 280 characters for X, plus a 3-sentence version for LinkedIn and Hacker News) that leads with the number and links the page. Don't post anywhere yourself.
