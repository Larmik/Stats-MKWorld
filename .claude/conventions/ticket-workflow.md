# Ticket workflow

A ticket (pasted issue, issue number, "fais le ticket #42") always goes through the
`ticket` skill — code, tooling or config ticket alike. It isolates the work in a
worktree and enforces dev → review → loop → [docs] → draft PR.

## Direct handling

Only when the user explicitly asks ("fais-le directement", "sans worktree"). Then
say in the answer that the pipeline did not run.

## After the pipeline

- **PR comments / extra fix** → relaunch `/ticket <n>` with the instruction: reprise
  mode (fix on the existing branch + delta re-review), never a full replay.
- **"Pousse la branche"** → push the ticket worktree's branch per
  `.claude/conventions/git.md` (rename to `<n>_<slug>` if needed).
- **Out-of-scope proposals** → created directly by the review as GitHub issues labelled
  `Suggestion` (listed in the PR's review section), and added to `docs/AUDIT.md` by the
  doc stage.
- **Merged** → remove the ticket worktree by hand: `git worktree remove <path>`
  then `git branch -d <branch>` (never `rm -rf`). Its `tmp/` goes with it. Stale branches: `/clean-branches`.

## `tmp/` — where each file lives

Everything of a ticket lives in **its worktree**, `<wt>/tmp/` (gitignored, never
committed, deleted with the worktree): `prereview_<n>.md` (dev),
`review_<n>.md` + `suggestion_<n>_<k>.md` (review), `build.log` (build),
`commit_<n>.md` + `pr_<n>.md` (finalize), `report_<n>.md` (runner). Always written and read with the absolute `<wt>/tmp/…`
path, never a bare `tmp/…`. Details stay on disk; agents pass back paths and
short summaries, never the content.
