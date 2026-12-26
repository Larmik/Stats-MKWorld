#!/usr/bin/env bash
# PreToolUse hook — blocks edits on the integration branch (master) for source code.
# Allows edits to .claude/ (config), docs/, and other non-source directories.
set -uo pipefail

payload=$(cat 2>/dev/null) || exit 0
tool=$(printf '%s' "$payload" | jq -r '.tool_name // ""' 2>/dev/null) || exit 0
[[ "$tool" == "Edit" || "$tool" == "Write" || "$tool" == "MultiEdit" ]] || exit 0

# Get current branch
branch=$(git -C "${CLAUDE_PROJECT_DIR:-$PWD}" branch --show-current 2>/dev/null) || exit 0
[[ "$branch" == "master" ]] || exit 0

# Get the file path being edited (try multiple possible keys)
file_path=$(printf '%s' "$payload" | jq -r '.tool_input.file_path // .tool_input.path // ""' 2>/dev/null) || exit 0
[[ -n "$file_path" ]] || exit 0

# Allow edits to config, docs, and non-source directories
case "$file_path" in
    */.claude/*) exit 0 ;;
    */docs/*) exit 0 ;;
    */.github/*) exit 0 ;;
    */graphify-out/*) exit 0 ;;
    */tmp/*) exit 0 ;;
    *CLAUDE.md) exit 0 ;;
    *build.gradle*) exit 0 ;;
    *gradle.properties*) exit 0 ;;
    *settings.gradle*) exit 0 ;;
    *local.properties*) exit 0 ;;
esac

jq -n --arg msg "⛔ Bloqué : modification interdite sur la branche d'intégration (master). Travaillez sur une branche de ticket (<n>_<slug>)." \
  '{hookSpecificOutput: {hookEventName: "PreToolUse", permissionDecision: "deny", additionalContext: $msg}}'