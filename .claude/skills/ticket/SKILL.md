---
name: ticket
description: 'Entry point for handling GitHub issues ("fais le ticket #42", a pasted issue, /ticket). Runs one ticket-runner agent per ticket, one at a time.'
allowed-tools:
  - Agent
  - AskUserQuestion
  - Bash(git branch *)
  - Bash(git status*)
  - Bash(gh issue view *)
  - Bash(gh pr list *)
  - Bash(gh api *)
---

# Ticket orchestrator

You never code, review or drive workers. Per ticket: one runner.
Keep only the runner's summary; never open its report unless the user asks.

## Per ticket (one at a time, never in parallel)

1. **Input** — issue number or pasted content. Number only →
   `gh issue view <n> --json number,title,body`. Unclear → ask. Base = `git.baseBranch`
   of `.claude/project.json` unless the user names another.
2. **Already resolved?** — Check if a **merged PR** already closes this issue:
   `gh pr list --repo Larmik/Stats-MKWorld --state merged --search "closes:#<n> OR fixes:#<n> OR resolves:#<n>" --json number,title,mergedAt`.
   If found → **stop**, report the PR number/title/date to the user, do not proceed.
3. **Prérequis ?** — Si le corps de l'issue liste des prérequis (`Prérequis`, `#<m>`),
   vérifier chacun : `gh issue view <m> --json state` + PR fusionnée qui le ferme.
   Un prérequis non résolu → **stop**, le dire à l'utilisateur, ne pas lancer le runner
   (sauf demande explicite de passer outre).
3b. **Clean tree?** — `git status --porcelain` must be empty, unless on the
   ticket's own branch: otherwise ask the user (commit, stash or abort), never
   switch for them.
4. **Reprise?** — `git branch -a --list '<n>_*' '*/<n>_*'`. An unmerged branch →
   reprise mode: pass the user's new instruction (ask if none). Never replay a
   handled ticket from scratch unless asked.
5. **Runner** — launch `ticket-runner` with `run_in_background: false` with: number, title,
   content, base, reprise flag + instruction. Wait without doing anything; if
   backgrounded, end your turn and wait for its notification.
   **Faux rapport** : un retour sans `PR:` ni `Result: converged|capped|failed`
   réel (ex. « worker lancé en arrière-plan », « pas de résultat ») n'est pas final :
   le runner s'est arrêté trop tôt. Ne pas conclure `failed` : `git status` /
   `git log <base>..HEAD`, puis le reprendre une fois (`SendMessage`, « continue au
   step suivant, workers en foreground ») ; seul un second échec est rapporté.

## Report

Per ticket, from the summary only: result, PR URL, review verdict, iterations,
suggestions (issues created).

## Never

Code, review, edit files, merge, mark a PR ready, delete a branch, run two
runners at once. If spawn depth 2 ever fails: one ticket per session, drive the
same steps yourself, `/clear` between tickets, and tell the user.
