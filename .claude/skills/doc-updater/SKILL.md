---
name: doc-updater
description: 'Updates docs/ (TECHNICAL.md, FUNCTIONAL.md, AUDIT.md, recette/CAHIER_TESTS.md) after review. Mandatory step — blocks delivery if docs due are not updated.'
---

# doc-updater

## Inputs

Dir `<dir>` = the project root, on the ticket branch (never master/main). Ticket number `<n>`, title, base, and the `Docs due:` list from the last review.

## Steps

1. **Read conventions** — `.claude/conventions/documentation.md`
2. **Identify impacted docs** — Based on changed files in the diff:
   - Modified Kotlin files → update `docs/TECHNICAL.md`
   - Modified UI/Compose files → update `docs/FUNCTIONAL.md`
   - Any bug/security fix → update or add entry in `docs/AUDIT.md`
3. **Update TECHNICAL.md** — Apply conventions:
   - Update sections describing changed code
   - No file mentions, no historical narrative (git preserves it)
   - Prohibitions in present tense on current code
4. **Update FUNCTIONAL.md** — Apply conventions:
   - Update user-flow sections impacted by changes
   - Create section directly if no natural home
   - Mirror any `FUNCTIONAL.md` change in `docs/guide/index.html` (conventions § Guide en ligne); publication is automatic on merge
5. **Update AUDIT.md** — Apply conventions:
   - Treated entry is removed (no `[x] ✅`, history in git)
   - Partial entry becomes `[~]` describing remaining work
   - New entry has `path:line`, a severity, and a `Prevention:` line
   - Cross-reference the matrix § 9 of AUDIT.md if a category appears or a rule is created/renamed
6. **Cahier de tests** — `docs/recette/CAHIER_TESTS.md` (conventions § Cahier de tests):
   - Check the diff's impact; add missing cases, modify changed ones (behaviour, steps, `#NNN` labels), remove obsolete ones
   - Update intro counters and annex D; regenerate html with `python3 docs/recette/build_cahier.py` (never edit it by hand)
   - Purely internal change → report "aucun impact cahier"
7. **Graphify** — if a `docs/` file changed and `graphify-out/` exists: `graphify update <dir>` (code only; docs remain pending via `graphify-out/needs_update` until `/graphify <dir> --update`)
8. **Cross-references** — Reference rules by filename (e.g. `ui-compose.md`); code does not cite rules (cf. `code-style.md`)

## Never

Edit code, commit, checkout, stash, push. Modify only files under `docs/` (including `docs/recette/`) and `.claude/`. Do not invent conventions; follow `documentation.md`.

## Re-review mode

If review iteration ≥ 1: only update sections that changed since previous review. Do not re-audit unchanged files.

## Report (≤ 8 lines)

Sections updated (`file:§`), audit entries removed / reduced, cahier cases added / modified / removed or "aucun impact cahier", "no doc impact" if none.
**If docs were due and nothing was updated → explicitly say "BLOCKED: docs due not updated"**.