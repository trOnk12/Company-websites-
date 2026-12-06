# Claude Code starter kit for Android / Kotlin

Files from [pachulski.dev/guides](https://pachulski.dev/guides/). Copy, then edit for your project.

```
CLAUDE.md                          project rules Claude reads every session  -> ./CLAUDE.md
claude/settings.json               permissions and hooks                     -> ./.claude/settings.json
claude/hooks/block-dangerous.sh    blocks rm -rf, force push, reset --hard   -> ./.claude/hooks/
claude/hooks/format-kotlin.sh      ktlint --format after each Kotlin edit    -> ./.claude/hooks/
claude/hooks/test-before-done.sh   runs changed modules' tests before "done" -> ./.claude/hooks/
claude/agents/kotlin-reviewer.md   read-only review subagent                 -> ./.claude/agents/
claude/skills/verify-change/       /verify-change skill                      -> ./.claude/skills/
```

The folder is called `claude/` here, not `.claude/`, only because the website doesn't serve hidden folders.

## Install

From your project root (the folder with `settings.gradle.kts`):

```bash
cp path/to/kit/CLAUDE.md .
mkdir -p .claude && cp -r path/to/kit/claude/* .claude/
chmod +x .claude/hooks/*.sh
```

Needs `jq` and `git`. `format-kotlin.sh` also needs [ktlint](https://pinterest.github.io/ktlint/) on your PATH; without it the hook does nothing.

Then:

1. Edit `CLAUDE.md`: your build commands, modules and rules. Delete what doesn't apply.
2. If your test task isn't `testDebugUnitTest` (projects with flavors), change the default in `.claude/hooks/test-before-done.sh`: `TASK=${TEST_TASK:-testDemoDebugUnitTest}`.
3. Restart Claude Code and run `/hooks` to check the three hooks are loaded.

## What was tested

- `block-dangerous.sh`: 28 commands, blocked and allowed as expected (bash 5).
- `test-before-done.sh`: in a fake multi-module project with a stub `gradlew`: no changes, only non-Kotlin changes, two changed modules, failing tests (exit 2 with the failures), and the second stop after a failure (lets Claude stop).
- `format-kotlin.sh`: with a stub `ktlint`. Not run against the real ktlint.

Check them in your own project before you rely on them. Hooks run with your user's permissions.
