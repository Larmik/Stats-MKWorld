# Knowledge — one versioned source of truth

Everything Claude knows about this project lives in versioned files of the repo.
There is **no local memory**: auto memory is off (`autoMemoryEnabled: false` in
`settings.json`), and `CLAUDE.local.md` is never created.

## Where a piece of knowledge goes

| Kind | Destination |
|---|---|
| Fact always needed (what the project is, layout, build) | `CLAUDE.md` (≤ 40 lines) |
| Code convention, tied to files | a rule in `.claude/rules/` with `paths` |
| Process (git, tickets, docs, release, tooling) | `.claude/conventions/` |
| Project description: purpose, features, architecture, integrations, glossary | `knowledge.dir` = `docs/` (`TECHNICAL.md`, `FUNCTIONAL.md`, `overview.md`, `areas/`) |
| Known problem of the code base | `docs/AUDIT.md` (with its issue) |
| How a workflow runs | the skill or agent itself |
| One-off context of a ticket | the issue / PR, nowhere else |

## When the user says "retiens", "souviens-toi", or corrects the same thing twice

1. Pick the destination from the table; propose the exact diff.
2. On approval: on the current ticket branch if it relates to the ticket,
   otherwise propose an issue (`/issue`) "Mise à jour config Claude : …".
3. Respect the budgets of `rules/_rule-authoring.md`; replace or merge, never pile up.

## Feedback on a ticket (reprise) that touches a rule

- It matches an existing rule → update that rule, in the ticket.
- General, lasting preference with no rule → add it to the closest rule of its domain
  (`ui-`, `data-`, `stats-`, `viewmodel-`, `build-`, `kotlin-`…); a new file only if the
  topic or the `paths` differ. A new domain prefix → ask the user first.
- Feedback specific to this ticket only → no rule.
- A rule contradicts the ticket → say so, never settle it silently.

Never write to `~/.claude/projects/*/memory/`, `CLAUDE.local.md` or any file outside
the repo to remember something.
