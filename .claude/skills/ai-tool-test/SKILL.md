---
name: ai-tool-test
description: Find a trending AI coding tool (Claude Code skill, plugin, MCP server, agent tool, prompt technique), test its claim on real Kotlin, Android or backend tasks against a control, and publish the result on pachulski.dev/measured. Use when Mateusz says "find something amazing and test it", "test this AI tool", "is X worth it?", or names a skill, plugin or MCP server to try.
---

# AI tool test

Measured (`measured/`) is the site section where popular AI tools get tested with real numbers. It is only for AI tools. Mateusz rejected plain Kotlin benchmarks and easy self-graded content: every experiment tests an AI tool's concrete claim, and the result has to be worth sharing, including when the hype doesn't hold.

Experiment #001 (`measured/001-caveman/`) is the reference: copy its structure, its data folder and its honesty.

## 1. Find the tool

Search for what developers are excited about right now. Run these searches in one turn:

- GitHub trending and recent stars: Claude Code skills, plugins, MCP servers, agent tools.
- Directories: awesomeclaude.ai, skill and MCP registries (for example skillselion.com), the official MCP registry, awesome-claude-code lists.
- Discussion: Hacker News, dev.to, Reddit r/ClaudeAI, X posts from tool authors.

Pick one tool that:

- has a **measurable claim** ("cuts tokens 65%", "finds more bugs", "faster agent runs");
- can run here: a skill or prompt is injected as text; an MCP server or CLI must install from npm, PyPI or GitHub;
- is relevant to Kotlin, Android or backend work;
- hasn't been tested on the site yet (check `measured/index.html`).

If Mateusz named a tool, test that one. Record the exact version or commit, the licence and the author's own claim, quoted from its README.

## 2. Design the test before running anything

- **Conditions:** the tool, no tool, and the cheapest alternative that could work (for example one line of instructions, or the built-in feature). The cheap control is what makes the result interesting.
- **Tasks:** 5 to 8 real tasks from Android, Kotlin and backend work. Mix code tasks (graded by unit tests that compile and run) with explanation or review tasks (graded against facts or planted bugs, written to `rubric.json` **before** the runs).
- **Metrics:** correctness first. Then what the claim is about: billed output and input tokens from the usage data (thinking is billed as output and is often the biggest part), words, tool calls, time, bugs found.
- **Runs:** at least 2 per task and condition. Report totals and say how much runs varied.

Reuse the #001 kit as a starting point: `measured/001-caveman/data/` has the prompt format, the Gradle test harness (`tests/`) and `grade_code.py`.

## 3. Run it

- One fresh subagent per run: Agent tool, `subagent_type: general-purpose`, a fixed model (name it on the page), prompt: "Read the file <prompt path> with one Read call, then do exactly what it asks. Your final report is your reply to that user message, and nothing else."
- At most 20 subagents run at once. Launch in batches; save the run-to-agent map to the scratchpad as you go.
- Read results from the agent transcripts in the session's `tasks/<agentId>.output` (JSONL): the answer is the `SubagentHandback` tool input `message`; tokens are `usage` per assistant message id (count each id once). Never read a whole transcript into context: extract with a script.
- For tools that must be installed (MCP servers, CLIs), install in the scratchpad, never in the repo, and read the code before running it.

## 4. Grade honestly

- Compile and run every code answer against the tests.
- Grade explanations only against the pre-written facts. Don't score prose quality yourself; you are not a neutral judge.
- Look for the mechanism behind the numbers (for #001: hidden thinking tokens). Mark estimates as estimates.
- Compare with the tool's own claim and say plainly where it holds and where it doesn't. Quote the author fairly, including their own caveats.

## 5. Publish

- New folder `measured/NNN-slug/` with `index.html` (copy #001's structure: hero number, short answer, setup, results with bar chart and table, why, quality, what to do, limits, check it yourself) and `data/` (tasks, prompts, every answer, tests, rubric, `results.json`, grader).
- Licence: keep the tool's licence and notice next to any copied text. Use the tool's name only to refer to it, and say the test is independent.
- Add a `report-entry` at the top of the list in `measured/index.html`, add the page to `scripts/check-design-system.js`, and update the home page sentence under #work if the new result is stronger.
- Never put the session's own model identifier anywhere in the repo; the model under test is named because it is part of the result.
- Run every check in AGENTS.md (`npm run build:course`, `check:course`, `check:design`, `check:learning`, `check:automation`, `node scripts/build-music.js --check`, `python3 scripts/check-site.py`), screenshot the page at phone and desktop width, then commit, `git fetch origin main && git merge`, and push to the work branch and `HEAD:main`.
- Add a HANDOFF.md entry and send Mateusz the link with the headline number.
