# Git & GitHub conventions

On-demand reference. In the pipeline, branch rename, scope check, commit, push
and draft PR are done in one call by `pipeline.py finalize`, which applies all of
this; read it when doing these steps by hand.

## Branches

- Ticket branch: `<issue>_<slug>` (e.g. `42_crash_lancement_offline`), slug from
  the issue title, lowercase, `[a-z0-9_]`. Never a generic name (`agent_dev`, `wip`).
- Base: `origin/<git.baseBranch>` (`master`; `main` is obsolete, never a base), or a
  release branch when the ticket targets a release.
- Manual work outside the pipeline: `git fetch origin`, then branch from an up-to-date
  `master` (`git pull --ff-only`). No commit / push / PR without an explicit request.
- Never commit or push on `master` or any protected branch.

## Commits — one per ticket branch

- Title: `#<issue> <name>` — GitHub links the issue.
- Body: `Closes #<issue>` (no PR template), then
  `## Pre-review` (content of `<dir>/tmp/prereview_<issue>.md`, or
  `_No pre-review report found._`), then `## Review` (content of
  `<dir>/tmp/review_<issue>.md`).
- Build the body in a file and `git commit -F <file> --cleanup=verbatim` — never a
  fragile inline `$(cat …)`; check `git log -1 --format=%B | grep '^## '` afterwards.
- Single commit: amend (`--amend`) rather than stacking; `--force-with-lease`, never `--force`.
- Rebase (only on request): conflicts go back to the human, never resolved alone.
  A conflicted rebase strips the `##` headings of the message: check
  `git log -1 --format=%B | grep '^## '` and, if empty, restore with
  `git commit --amend --cleanup=verbatim -F <dir>/tmp/commit_<n>.md`.
- No AI attribution trailer unless the team decides otherwise (`includeCoAuthoredBy`
  in `.claude/settings.json`).

## Pull requests — draft, opened once

- First push (branch absent: `git ls-remote --exit-code --heads origin <branch>` → 2):
  `git push -u origin <branch>` then
  `gh pr create --draft --base <base> --title "#<n> <name>" --body-file <file> [--milestone <sprint>]`.
- Next pushes: `git push --force-with-lease` only. Never `gh pr ready`, never
  `gh pr merge`, never convert a ready PR back to draft.
- Before any push of agent work: `git ls-remote origin <branch>` (the real server
  state) and `git diff --cached --name-status origin/<base>` (scope = ticket files
  only, no collateral rename, no secret, no `tmp/`).
- The human reviews, marks ready and merges in the GitHub UI.
- The PR scope is the user's decision: never comment on it, never propose splitting
  changes into another PR, create only the PRs explicitly asked for.
- Board (`github.board`): the merge closes the issue; the board's built-in
  *Item closed → Done* workflow moves its card — enable it once, no command.

## GitHub access: `gh` only

All GitHub access goes through the `gh` CLI (scripts included). A GitHub MCP
server is not used: it would duplicate `gh`, cost tool schemas in every context and
return verbose objects.

## Allowed `gh` usage

Read: `gh issue view/list`, `gh pr view/list/diff/checks`, `gh api` GETs.
Write, only inside the documented flows: `gh pr create --draft` (runner / human
ask), `gh issue create` (after explicit confirmation, `issue` skill; directly with the
label `Suggestion` for the review's out-of-scope proposals),
`gh pr comment` (only when the user asks). Never merge, close, delete, or edit labels/milestones of existing items
without an explicit request. Existing issues are edited by hand by the user.
