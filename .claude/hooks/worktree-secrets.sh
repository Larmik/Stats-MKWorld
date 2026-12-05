#!/usr/bin/env bash
# PostToolUse(Bash) hook — after a `git worktree add`, symlinks the gitignored
# secrets of the main checkout (project.json secrets.dir and secrets.files,
# folders or files) into every worktree missing them, when their parent folder
# exists there. Never reads a secret: existence tests and ln -s only, and only
# destination paths are printed. Never blocks.
set -uo pipefail

payload=$(cat 2>/dev/null) || exit 0
command=$(printf '%s' "$payload" | jq -r '.tool_input.command // ""' 2>/dev/null) || exit 0
printf '%s' "$command" | grep -qE 'worktree[[:space:]]+add' || exit 0

root="${CLAUDE_PROJECT_DIR:-$PWD}"
secrets=$(jq -r '[.secrets.dir // empty] + (.secrets.files // []) | .[] | rtrimstr("/")' \
    "$root/.claude/project.json" 2>/dev/null)
[ -n "$secrets" ] || exit 0
main=$(git -C "$root" worktree list --porcelain | awk '/^worktree /{print substr($0,10); exit}')
exclude="$(git -C "$main" rev-parse --path-format=absolute --git-common-dir)/info/exclude"
worktrees=$(git -C "$main" worktree list --porcelain | awk '/^worktree /{print substr($0,10)}')

report=""
while IFS= read -r name; do
    [ -e "$main/$name" ] || continue
    # Refuse to link a secret that is not gitignored: it could end up committed.
    git -C "$main" check-ignore -q "$name" || continue
    # A trailing-slash ignore rule (`dir/`) does not match a symlink: exclude it locally too.
    if [ -d "$main/$name" ]; then
        grep -qxF "/$name" "$exclude" 2>/dev/null || printf '/%s\n' "$name" >> "$exclude"
    fi
    while IFS= read -r path; do
        [ "$path" = "$main" ] && continue
        [ -d "$(dirname "$path/$name")" ] || continue
        if [ -L "$path/$name" ] && [ ! -e "$path/$name" ]; then
            rm "$path/$name"   # dangling link: recreate
        fi
        if [ ! -e "$path/$name" ]; then
            ln -s "$main/$name" "$path/$name" && report="$report[linked] $path/$name"$'\n'
        fi
    done <<< "$worktrees"
done <<< "$secrets"

[ -n "$report" ] || exit 0
jq -n --arg msg "Secrets provisioned:"$'\n'"$report" \
    '{hookSpecificOutput: {hookEventName: "PostToolUse", additionalContext: $msg}}'
