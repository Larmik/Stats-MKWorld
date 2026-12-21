---
name: issue
description: Drafts GitHub issues per the ticket conventions, created after confirmation — from a bug/feature description, or a crash (--crash). For "créer un ticket".
allowed-tools:
  - Read
  - Grep
  - Glob
  - Agent
  - AskUserQuestion
  - Bash(gh issue create *)
  - Bash(gh issue list *)
  - Bash(gh issue view *)
  - Bash(gh api repos/*/milestones*)
  - Bash(gh label list *)
---

# Issue drafting

Follow `.claude/conventions/ticket-creation.md` for title, priority pastille, prerequisites,
labels, theme, milestone and board — this skill never redefines them. Repo, board: `.claude/project.json`.

## Inputs

- **Description** — a bug / feature / technical subject given by the user, or the last
  "should be a separate ticket" item of the conversation. None found → ask.
- **Crash** — locate the frames in the code, state the root cause and the fix to
  apply; priority from the spread/severity the user gives.

## Steps

1. **Check existing issues before anything else**: `gh issue list --search "<key words>" --state all --limit 10`
   (several keyword sets: symptom, file/class names, audit id). Read each plausible match
   (`gh issue view <n>`, closed ones too: the subject may be partly fixed or follow-up).
   Subject already covered → no duplicate: either narrow the new draft to what is **not**
   covered and list the covered points in `## 📌 Notes` (« déjà couvert par #n : … », link in
   `> ⛔ Prérequis` only if hard), or propose to the user to extend/reuse the existing issue
   (never edit it yourself). Fully covered → stop and say so. Unsure → ask.
2. **Investigate the code** (skip for a purely organisational ask): bug → files and
   flow involved, root-cause hypotheses ranked, `file:line`; feature → where it fits
   (screen, ViewModel, repository) and existing constraints. Wide search → an `Explore`
   agent. A few solid leads, not an audit.
3. Draft each issue with `.github/ISSUE_TEMPLATE/ticket.md`, body in French. Proposed
   solutions never contradict `.claude/rules/` (e.g. no unbounded parallel calls to
   MKCentral, no duplicated component). Public repo: no secret, token, keystore path or
   real Discord id in the body.
4. Resolve labels and milestone (`.claude/conventions/ticket-creation.md`); unsure → ask.
5. **Show the drafts** (title, labels, milestone, body) and ask for confirmation —
   creating an issue is outward-facing.
6. On "yes": `gh issue create --title … --body-file <tmp file> --label … --project "<board>"
   [--milestone …]`; report the URLs.

Never create an issue without that confirmation; never edit or close existing issues.
