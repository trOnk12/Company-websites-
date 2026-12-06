#!/bin/bash
# PostToolUse hook for Edit|Write: formats the Kotlin file Claude just changed with ktlint.
# Runs only on .kt and .kts files, and only if ktlint is installed. Never blocks: formatting problems
# that ktlint can't fix are printed to stderr, which Claude sees after the edit.
# Needs jq and ktlint (https://pinterest.github.io/ktlint/). From pachulski.dev/guides.

FILE=$(jq -r '.tool_input.file_path // empty')
case "$FILE" in
  *.kt|*.kts) ;;
  *) exit 0 ;;
esac
[ -f "$FILE" ] || exit 0
command -v ktlint >/dev/null 2>&1 || exit 0

# --format fixes what it can in place; anything left is reported.
if ! OUT=$(ktlint --format "$FILE" 2>&1); then
  echo "ktlint could not fix everything in $FILE:" >&2
  echo "$OUT" | tail -n 20 >&2
fi
exit 0
