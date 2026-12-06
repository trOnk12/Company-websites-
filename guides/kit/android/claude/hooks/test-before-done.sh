#!/bin/bash
# Stop hook: before Claude says it's done, run the unit tests of the modules it changed.
# If they fail, exit 2 keeps Claude working and shows it the failures.
# Skips when no Kotlin file changed, so questions and small talk cost nothing.
# Needs jq and git. From pachulski.dev/guides.
#
# Set TEST_TASK to your unit test task name (default: testDebugUnitTest).
# Projects with flavors use names like testDemoDebugUnitTest.

INPUT=$(cat)
# If this hook already sent Claude back once, let it stop: no endless loops.
[ "$(echo "$INPUT" | jq -r '.stop_hook_active')" = "true" ] && exit 0

cd "$CLAUDE_PROJECT_DIR" || exit 0
TASK=${TEST_TASK:-testDebugUnitTest}

# Kotlin files changed compared with the last commit (staged, unstaged and new).
CHANGED=$( { git diff --name-only HEAD 2>/dev/null; git ls-files --others --exclude-standard; } | grep -E '\.kts?$' | sort -u)
[ -z "$CHANGED" ] && exit 0

# Map each changed file to its Gradle module (the folder that holds a build.gradle.kts).
MODULES=""
for f in $CHANGED; do
  d=$(dirname "$f")
  while [ "$d" != "." ] && [ ! -f "$d/build.gradle.kts" ]; do d=$(dirname "$d"); done
  [ "$d" = "." ] && continue
  MODULES="$MODULES :$(echo "$d" | tr '/' ':'):$TASK"
done
MODULES=$(echo "$MODULES" | tr ' ' '\n' | sort -u | tr '\n' ' ')
[ -z "${MODULES// /}" ] && exit 0

if ! OUT=$(./gradlew $MODULES --quiet 2>&1); then
  echo "Unit tests fail in the modules you changed ($MODULES). Fix them before finishing:" >&2
  echo "$OUT" | grep -E 'FAILED|Test.*>|e: |Exception|expected' | head -n 40 >&2
  exit 2
fi
exit 0
