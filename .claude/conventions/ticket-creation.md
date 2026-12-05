# Ticket creation (GitHub Issues)

On-demand reference for every skill that drafts an issue (`issue`, `review` suggestions).
Never post without explicit confirmation. The repo is **public**: no secret, token,
keystore path or real Discord id in an issue.

## Title

`[<Theme>] - <short title>` — theme optional (table below); no priority emoji in
the title, priority is a label.

## Labels (create them once with `gh label create`, see bootstrap)

| Family | Values | Rule |
|---|---|---|
| Type | `type:bug`, `type:feature`, `type:maintenance`, `type:project` | exactly one |
| Priority | `P1-urgent`, `P2-normal`, `P3-conformity`, `P4-optimisation`, `P5-nice-to-have` | exactly one |
| Status | `status:backlog` | one |
| Origin | `Suggestion` | out-of-scope proposal created by the review |
| Grooming | `needs-grooming` | while not estimated |

Priority guide:

| Label | When | Milestone |
|---|---|---|
| `P1-urgent` | widespread crash, blocking regression, prod incident, exploitable flaw | **current** sprint |
| `P2-normal` | standard bug or feature | next sprint |
| `P3-conformity` | aligning existing code with rules/architecture, no functional change | next sprint |
| `P4-optimisation` | performance, simplification, tooling, light debt | next sprint |
| `P5-nice-to-have` | polish beyond the need | next sprint |

Hesitating between two levels → pick the lower one and say so.

## Milestones and board

- No sprints for now: **no milestone** (ignore the « Milestone » column of the priority
  guide). When sprints start: one milestone per sprint with a due date, current = nearest
  future due date (`gh api repos/{owner}/{repo}/milestones?state=open&sort=due_on`).
- Every issue goes to the board `github.board` of `.claude/project.json`
  (`gh issue create --project "Stats MKWorld"`); it lands in « No Status ».
- An issue coming from `docs/AUDIT.md` cites its id (e.g. « audit B27 ») in its notes.

## Themes (extensible — add a row rather than inventing a label)

| Theme | Scope |
|---|---|
| `[Conformité Archi]` | aligning code with the architecture rules |
| `[Cybersécurité]` | hardening, secrets, permissions, vulnerable deps |
| `[Suivi MàJ]` | dependency / SDK / tooling updates |
| `[Overlay]` | change of the RTDB contract read by WarOverlay (issue on `Larmik/WarOverlay`) |

One theme per ticket at most.
