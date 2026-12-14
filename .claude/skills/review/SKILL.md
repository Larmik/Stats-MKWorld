---
name: review
description: 'Reviews a ticket branch with the rules matching its diff: 🔴/🟠/🔵 report for the PR, out-of-scope Suggestion issues, re-review mode. For /review or the reviewer agent.'
---

# Review

## Inputs

Dir `<dir>` = the project root, on the ticket branch (another branch: diff it
three-dot from the repo root, never switch to it), ticket number `<n>` and scope, base (default
`git.baseBranch`), uncommitted or not. Re-review inputs (iteration ≥ 1, files
touched) → follow `references/re-review.md` **instead of** the steps below.
The report always goes to `<dir>/tmp/review_<n>.md`
(no ticket number → use the branch name as `<n>`).

## Steps

1. **Scope of the diff** — `git -C <dir> diff --stat origin/<base>` (+ untracked:
   `git -C <dir> ls-files --others --exclude-standard`). Then read the hunks file by
   file (`git -C <dir> diff origin/<base> -- <file>`), never the whole diff at once
   when it is large. > 1 000 changed lines → prioritise risky zones, say it.
2. **Rules** — `python3 .claude/scripts/pipeline.py rules --dir <dir>` lists the
   applicable rules. Read those, nothing else.
3. **Review**, the ticket as guiding thread:
   - **a. Correctness** — does what the ticket asks; logic, edge cases, error
     propagation, null/empty states.
   - **b. Conventions** — each deviation cites its rule. No invented convention.
   - **c. Architecture** — layers, dependency direction, where logic lives.
   - **d. Security** — no secret, no personal data in logs.
   - **e. Scope** — nothing missing, nothing extra (refactor, dead code, base issue
     "fixed" in passing).
   - No tests for now (project decision): never flag a missing test.
   - `docs.enabled` → never flag a missing doc update; list the documents due
     as `Docs dus: <paths>` under the report table.
4. **Rating**
   - 🔴 wrong behaviour, regression, security, data loss.
   - 🟠 behaviour edge case, structural rule breach (architecture, layering).
   - 🔵 **any pure-form deviation, even against a rule** (comment wording or length,
     naming of a local, ordering, doc block). Test: *does the code behave
     differently once fixed?* No → 🔵.
5. **Report** `<dir>/tmp/review_<n>.md` — short:

   ```
   Review #<n> vs <base> · <k> files · rules: <names>
   | # | | Finding | Fix | File:line |
   ```
   No finding → `RAS`. Out of scope never in the table.
6. **Out-of-scope audit** — only if `review.deepAudit` is true: per
   `references/suggestions.md`.

## Never

Edit code, commit, checkout, stash, push. Write outside `<dir>/tmp/`. Loop.
