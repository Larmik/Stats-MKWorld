---
name: analyse
description: 'Whole-project analysis: every code area and the existing docs → project synthesis, initial review report, rule proposals, generic kit feedback. For /analyse or a kit fusion.'
---

# Whole-project analysis

Runs on the current checkout. Heavy by nature: the code is read **once**, by
`analyst` sub-agents, one per area; this session only keeps their 1-line returns.
Intermediates go to `tmp/analysis/` (gitignored). Resumable: a complete area file
(step 3) is not redone.

## Settings (`.claude/project.json`)

- `knowledge.dir` — where the synthesis goes. Confirm with the user if the repo
  already has a documentation folder that fits better.
- `analysis.reportDir` — where the review report goes (default: `knowledge.dir`).
- `analysis.maxAreaLines`, `analysis.exclude` — area size, paths left out
  (tests, generated code, vendored code).

## Steps

1. **Map** — `python3 .claude/scripts/pipeline.py map --max-lines <max> --exclude <regexes>`
   → save to `tmp/analysis/map.txt`. Show the user the number of areas and lines;
   go on only after their OK (this is the costly part).
2. **Docs** — list existing docs (`git ls-files '*.md' '*.adoc' 'docs/**'`, specs,
   outside `.claude/`), including the test book `docs/recette/CAHIER_TESTS.md`. If any:
   one `analyst` in mode `docs`.
3. **Areas** — one `analyst` in mode `area` per area of the map, up to 4 launched
   in the same message, foreground; skip an area only if its file exists and has
   `## Écarts cahier de tests ↔ code`. Keep only their 1-line returns.
4. **Consolidate** — one `analyst` in mode `consolidate`, with `knowledge.dir`,
   `analysis.reportDir` and the kit path if known.
5. **Docs & cahier** — show the `Documentation` and `Cahier de tests` sections of the
   review report to the user; if any are accepted, one `doc-updater` in mode `analyse`.
6. **Rules** — show `tmp/analysis/rules-proposals.md` to the user, proposal by
   proposal; apply the accepted ones following `rules/_rule-authoring.md`.
7. **Kit feedback** — if run from a kit fusion, copy `tmp/analysis/kit-feedback.md`
   to `<kit>/retours/<project>.md` (outside the repo) and tell the user.
8. **Report** — paths of the synthesis, the review report, docs and rules changed,
   feedback file; totals 🔴/🟠/🔵. Nothing is ticketed, no code is changed.

## Never

Read the code in this session, change code, create issues, commit without the user.
