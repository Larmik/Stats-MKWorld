#!/usr/bin/env bash
# UserPromptSubmit hook — reminds that handling a ticket goes through the `ticket`
# skill (worktree, dev → review → draft PR). Informative only, never blocks.
set -uo pipefail

prompt=$(jq -r '.prompt // ""' 2>/dev/null) || exit 0
[ -n "$prompt" ] || exit 0

# Skill already requested explicitly.
printf '%s' "$prompt" | grep -qiE '/(ticket|review|issue)\b' && exit 0

trigger='(fais|faire|traite|traiter|implémente|implemente|corrige|corriger|prends|démarre|demarre|do|fix|implement)[^.]{0,40}(ticket|issue)'
trigger="$trigger"'|(ticket|issue)[[:space:]]*#?[0-9]{1,6}|^[[:space:]]*#[0-9]{1,6}([[:space:]]|$)'
printf '%s' "$prompt" | grep -qiE "$trigger" || exit 0

msg='Rappel — ce message ressemble à une demande de traitement de ticket : passer par le skill `ticket` (worktree isolé, dev → review → PR brouillon). Traitement direct seulement sur demande explicite, en le disant. Ignorer ce rappel si le message ne demande pas de traiter un ticket.'
jq -n --arg msg "$msg" '{hookSpecificOutput: {hookEventName: "UserPromptSubmit", additionalContext: $msg}}'
