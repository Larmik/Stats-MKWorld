# Re-review mode

Verify what moved, nothing else. `dev` never commits, so the reference is the
previous report + the files touched, not a SHA.

1. **Previous findings** — received in the invocation (findings table + `Docs due:` from the reviewer's return). No `tmp/` file to read.
2. `git -C <dir> diff origin/<base> -- <files touched>` (untracked file → read it).
   No list given → the files of the previous findings.
3. Each previous finding: fixed / still open / fixed differently (check its lines).
4. New hunks of those files: correctness only. Open a rule body only if a new hunk
   clearly needs it (`pipeline.py rules` gives the list).
5. Return updated findings table with `Re-review <i>` header and remaining findings.
   Never create suggestions, never audit.

No previous report → full review, and say so.