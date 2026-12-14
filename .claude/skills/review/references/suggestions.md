# Out-of-scope suggestions (GitHub issues)

Full review only, and only when `review.deepAudit` is true in `.claude/project.json`.

## Audit

- Files the branch **modified** only (never a file outside the diff, never a deleted one).
- A file longer than `review.deepAuditMaxLines` → audit the 50 lines around each
  hunk only, not the whole file.
- Look for what the rules forbid on lines the diff did not touch, and functional
  improvement ideas.

## Issues — one per file, created directly

- Duplicates first: `gh issue list --search "<file> <key words>" --state open --limit 5`;
  an open issue already covers it → cite it, create nothing.
- `gh issue create --title "<pastille> <file>: <short summary>" --body-file <dir>/tmp/suggestion_<n>_<k>.md
  --label Suggestion --project "<github.board>"` (pastille, title, body, theme:
  `.claude/conventions/ticket-creation.md`).
- Body: checklist of actions with `file:line`, then `Détecté lors de la review de #<n>`.
  Public repo: no secret in the body.
- In-scope 🔵 go here only when `review.fixInScopeImprovements` is false.
- List the created issues in the report: `Suggestions: #<a> <file>, #<b> <file>` (or `none`).
