# Re-review mode

Verify what moved, nothing else. `dev` never commits, so the reference is the
previous report + the files touched, not a SHA.

1. Read `<dir>/tmp/review_<n>.md` (the previous findings). No rules, no full diff.
2. `git -C <dir> diff origin/<base> -- <files touched>` (untracked file → read it).
   No list given → the files of the previous findings.
3. Each previous finding: fixed / still open / fixed differently (check its lines).
4. New hunks of those files: correctness only. Open a rule body only if a new hunk
   clearly needs it (`pipeline.py rules` gives the list).
5. Rewrite `<dir>/tmp/review_<n>.md` with `Re-review <i>` on its first line and the
   remaining findings. Never create suggestions, never audit.

No previous report → full review, and say so.
