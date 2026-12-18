# Ticket workflow

A ticket (pasted issue, issue number, "fais le ticket #42") always goes through the
`ticket` skill — code, tooling or config ticket alike. It isolates the work on a
dedicated branch (in the main checkout, no worktree) and enforces dev → review → loop → docs → ready PR.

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
- **Merged** → `git branch -d <branch>`. Stale branches: `/clean-branches`.

## Doc-updater — règle obligatoire

- **Toujours** travailler sur la branche du ticket (`<n>_<slug>`), **jamais** sur `master`/`main`.
- Le `ticket-runner` doit passer la branche cible au `doc-updater`.
- **Bloquant** : si la review liste des `Docs due:` et que doc-updater ne met rien à jour → le runner bloque la livraison (`failed`).

## Pas de fichiers `tmp/`

Les rapports (pre-review, review, doc) circulent **dans les retours des agents** vers le runner.
Le runner assemble le corps de la PR directement et le passe à `pipeline.py finalize` via stdin.
Aucun fichier `tmp/` n'est généré ni lu.