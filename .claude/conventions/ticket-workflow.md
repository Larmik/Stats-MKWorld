# Ticket workflow

A ticket (pasted issue, issue number, "fais le ticket #42") always goes through the
`ticket` skill — code, tooling or config ticket alike. It isolates the work on a
dedicated branch (in the main checkout, no worktree) and enforces dev → review → loop → [docs] → draft PR.

## Direct handling

Only when the user explicitly asks ("fais-le directement", "sans pipeline"). Then
say in the answer that the pipeline did not run.

## After the pipeline

- **PR comments / extra fix** → relaunch `/ticket <n>` with the instruction: reprise
  mode (fix on the existing branch + delta re-review), never a full replay.
- **"Pousse la branche"** → push the ticket branch per
  `.claude/conventions/git.md` (rename to `<n>_<slug>` if needed).
- **Out-of-scope proposals** → created directly by the review as GitHub issues labelled
  `Suggestion` (listed in the PR's review section), and added to `docs/AUDIT.md` by the
  doc stage.
- **Merged** → `git branch -d <branch>` and delete `tmp/*_<n>.md` by hand (never
  `rm -rf`). Stale branches: `/clean-branches`.

## Doc-updater — règle obligatoire

- **Toujours** travailler sur la branche du ticket (`<n>_<slug>`), **jamais** sur `master`/`main`.
- Le `ticket-runner` doit passer la branche cible au `doc-updater` (argument `--branch` ou équivalent).
- Commit + push sur la branche du ticket avant de finir.

## `tmp/` — where each file lives

Everything of a ticket lives in `<dir>/tmp/` (project root, gitignored, never
committed, shared by tickets: each file carries the ticket number): `prereview_<n>.md` (dev),
`review_<n>.md` + `suggestion_<n>_<k>.md` (review), `build.log` (build),
`commit_<n>.md` + `pr_<n>.md` (finalize), `report_<n>.md` (runner). Always written and read with the absolute `<dir>/tmp/…`
path, never a bare `tmp/…`. Details stay on disk; agents pass back paths and
short summaries, never the content.
