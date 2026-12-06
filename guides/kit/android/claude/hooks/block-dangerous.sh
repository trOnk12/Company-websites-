#!/bin/bash
# PreToolUse hook for Bash: stops commands that destroy work or rewrite shared history.
# Claude Code passes the tool call as JSON on stdin. Exit 2 blocks the call and shows stderr to Claude.
# Needs jq. From pachulski.dev/guides (tested on bash 5).

CMD=$(jq -r '.tool_input.command // empty')

block() {
  echo "Blocked by .claude/hooks/block-dangerous.sh: $1. Ask the user before doing this." >&2
  exit 2
}

# rm -rf (any flag order), unless every target is a build output folder
while IFS= read -r seg; do
  set -f; set -- $seg; set +f
  [ "$1" = "sudo" ] && shift
  [ "$1" = "rm" ] || continue
  shift; flags=""; targets=()
  for a in "$@"; do case "$a" in -*) flags="$flags$a" ;; *) targets+=("$a") ;; esac; done
  case "$flags" in *r*f*|*f*r*|*R*f*|*f*R*) ;; *) continue ;; esac
  [ ${#targets[@]} -eq 0 ] && continue
  for t in "${targets[@]}"; do
    case "/$t/" in */../*) block "recursive force delete outside the project ($t)" ;; esac
    echo "$t" | grep -Eq '^(\./)?([A-Za-z0-9_.-]+/)*build/?$' || block "recursive force delete of $t"
  done
done < <(echo "$CMD" | sed -E 's/(&&|\|\||;|\||&)/\n/g')

# force push, in any form
echo "$CMD" | grep -Eq 'git[[:space:]]+push.*([[:space:]]-f([[:space:]]|$)|--force)' && block "force push"
# throwing away uncommitted work
echo "$CMD" | grep -Eq 'git[[:space:]]+(reset[[:space:]]+--hard|clean[[:space:]]+-[a-zA-Z]*f|checkout[[:space:]]+--[[:space:]]+\.)' && block "discarding uncommitted changes"
# skipping the project's own checks
echo "$CMD" | grep -Eq 'git[[:space:]]+(commit|push).*--no-verify' && block "skipping git hooks"

exit 0
