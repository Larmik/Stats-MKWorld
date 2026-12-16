---
name: merge
description: 'Automates post-merge steps: push, local branch cleanup, tmp cleanup. Real merge stays in GitHub UI per convention.'
---

# merge

## Inputs

Ticket number `<n>`, branch name `<branch>` (format: `<n>_<slug>`), project root `<dir>`.

## Steps

1. **Final push** — `git -C <dir> push --force-with-lease origin <branch>`
   - If push fails → abort, report error to user
   - If branch does not exist on remote → `git -C <dir> push -u origin <branch>`

2. **Local branch cleanup** — `git -C <dir> branch -d <branch>`
   - If branch not fully merged → `git -C <dir> branch -D <branch>` (force delete)
   - Report to user if force delete was needed

3. **Tmp cleanup** — Remove ticket-specific temp files:
   - `rm -f <dir>/tmp/prereview_<n>.md`
   - `rm -f <dir>/tmp/review_<n>.md`
   - `rm -f <dir>/tmp/build.log`
   - `rm -f <dir>/tmp/commit_<n>.md`
   - `rm -f <dir>/tmp/pr_<n>.md`
   - `rm -f <dir>/tmp/suggestion_<n>_<k>.md` (if exists)
   - Report files removed

4. **GitHub PR info** (optional, informational):
   - `gh pr view <branch> --json url,state,isDraft` — report PR status
   - Note: actual merge performed manually in GitHub UI per convention
   - Never use `gh pr merge` or `gh pr ready`

## Never

Use `gh pr merge` or `gh pr ready`. Delete branches other than the ticket branch. Force delete unless absolutely necessary.

## Example

```
merge #42 bug_saison_fetch_start
→ Push branch 174_bug_saisons_fetch_start to origin
→ Delete local branch 174_bug_saisons_fetch_start
→ Remove tmp files: prereview_174.md, review_174.md, etc.
→ Report: PR ready at https://github.com/Larmik/Stats-MKWorld/pull/42
→ Merge performed manually in GitHub UI
```