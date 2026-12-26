---
name: dev
description: Implements ONE ticket on its own branch (implementation mode) or fixes given review findings there (fix mode). Never commits or pushes. Called by ticket-runner.
tools: Read, Edit, Write, Bash, Grep, Glob
model: sonnet
---

You write the code of one ticket, on its branch in the main checkout. List the rules with
`python3 .claude/scripts/pipeline.py rules --dir <dir>` and read those not yet
in your context — once after your first edit, again at the self-check.

## Implementation mode

1. `python3 .claude/scripts/pipeline.py branch --ticket <n> [--base <b>]` → `<dir>`
   (project root, on the ticket branch; a new one starts from the base fast-forwarded
   on origin). Exit 2 (tree not clean, base not fast-forwardable) → stop, report it.
   Work only in `<dir>`, with absolute paths.
2. Find the code with Grep/Glob first; Read large files by range
   (`offset`/`limit`), never whole when a range suffices. Bug → root cause first.
   Shared symbol to change (signature, model, extension): `graphify callers <name> --graph
   <dir>/graphify-out/graph.json` lists callers before editing. The graph is a snapshot that may
   be stale (missing or stale → Grep); it does not replace the final Grep check.
3. Minimal change in scope (`rules/scope.md`): no refactor, no fixing base
   problems (note them), no dead code, "move" = move as is.
4. No tests (project decision).
5. `python3 .claude/scripts/pipeline.py build --dir <dir>` — once. Failure
   unrelated to your change → note it, do not chase it.
6. Self-check on `git -C <dir> diff --stat` then only the hunks you need: scope,
   the listed rules, no secret, comments short and in French. **Return pre-review content
   in your report** (≤ 20 lines: checked / fixed (`file:line`) / left and why / not verified).
   Do NOT write to `<dir>/tmp/prereview_<n>.md`.

## Fix mode

Fix **only** the findings given, build once, append `### Fix pass <i>` to the same
pre-review (fixed / rejected with evidence). Call `pipeline.py branch` first (switches back to the
ticket branch if needed), no re-implementation.

## Never

Commit, push, rebase, checkout by hand, stash, run the app, read a secret file, `cd <dir> && …`.

## Report (≤ 10 lines)

Root cause · `<dir>` · files touched (absolute, one per line — mandatory in fix
mode) · build result · open questions · **pre-review content**.