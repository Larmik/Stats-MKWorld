# Ticket creation (GitHub Issues)

On-demand reference for every skill that drafts an issue (`issue`, `review` suggestions).
Never post without explicit confirmation. The repo is **public**: no secret, token,
keystore path or real Discord id in an issue.

## Title

`<pastille> [<Theme>] - <short title>` — the priority pastille always comes first (guide
below); theme optional (table below). No priority label: the pastille is the priority.

## Priority (pastille)

| Pastille | When | Milestone |
|---|---|---|
| 🔴 | crash, blocking bug, data loss, exploitable flaw, **or prerequisite** of a 🔴/🟠 ticket | **current** sprint |
| 🟠 | visible bug, wrong stats, security hardening, prerequisite of lower tickets | next sprint |
| 🟡 | minor or latent bug, debt with a real effect (perf, architecture, i18n, tooling) | next sprint |
| 🔵 | refactor with no visible change, polish, cleanup | next sprint |

- Hesitating between two levels → pick the lower one and say so.
- A prerequisite is at least as high as the highest ticket it unblocks.
- Changing a priority = editing the title's pastille (`gh issue edit <n> --title …`).

## Prerequisites

A ticket that needs others first starts its body (before `## 🎯 Contexte`) with
`> ⛔ **Prérequis :** #<n> (<reason in a few words>), #<m> (…)`. Only hard prerequisites
(the ticket can't be done or released correctly before); a simple link stays in
`## 📌 Notes`. Closing a prerequisite doesn't require editing the line.

## Labels (create them once with `gh label create`, see bootstrap)

| Family | Values | Rule |
|---|---|---|
| Type | `type:bug`, `type:feature`, `type:maintenance`, `type:project` | exactly one |
| Status | `status:backlog` | one |
| Origin | `Suggestion` | out-of-scope proposal created by the review |
| Grooming | `needs-grooming` | while not estimated |

## Milestones and board

- No sprints for now: **no milestone** (ignore the « Milestone » column of the priority
  guide). When sprints start: one milestone per sprint with a due date, current = nearest
  future due date (`gh api repos/{owner}/{repo}/milestones?state=open&sort=due_on`).
- Every issue goes to the board `github.board` of `.claude/project.json`
  (`gh issue create --project "Stats MKWorld"`); it lands in « No Status ».
- An issue coming from `docs/AUDIT.md` cites its id (e.g. « audit B28 ») in its notes.

## Themes (extensible — add a row rather than inventing a label)

| Theme | Scope |
|---|---|
| `[Conformité Archi]` | aligning code with the architecture rules |
| `[Cybersécurité]` | hardening, secrets, permissions, vulnerable deps |
| `[Suivi MàJ]` | dependency / SDK / tooling updates |
| `[Overlay]` | change of the RTDB contract read by WarOverlay (issue on `Larmik/WarOverlay`) |

One theme per ticket at most.
