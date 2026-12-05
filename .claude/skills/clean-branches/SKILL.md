---
name: clean-branches
description: 'Deletes merged or orphaned git branches (local, then remote) after confirmation; never a branch checked out in a worktree. For /clean-branches.'
disable-model-invocation: true
allowed-tools:
  - AskUserQuestion
  - Bash(git fetch *)
  - Bash(git branch *)
  - Bash(git worktree list*)
  - Bash(git for-each-ref *)
---

# Branch cleanup

Base = `origin/<git.baseBranch>` (`.claude/project.json`). Never touch the base
branch, the current branch, or a branch matching `git.releaseBranchPattern`.

## Steps

1. `git fetch --prune -q`.
2. **Candidates**, three lists:
   - local merged: `git branch --merged origin/<base>`;
   - local orphaned: upstream gone,
     `git for-each-ref --format='%(refname:short) %(upstream:track)' refs/heads | grep '\[gone\]'`;
   - remote merged: `git branch -r --merged origin/<base>` (minus `origin/HEAD`).
3. **Worktree guard** — `git branch` marks with `+` a branch checked out in another
   worktree (`git worktree list` gives the path). Never propose it for deletion:
   list it apart with its worktree, to remove first with `git worktree remove <path>`
   (the human runs it; a dirty worktree refuses, never `--force`).
4. **Show** the lists (branch, last commit date, merged / gone) and ask which to
   delete — local and remote confirmed separately.
5. **Delete**
   - local: `git branch -d <branch>` only. It refuses an unmerged branch (a `gone`
     branch squash-merged on GitHub): report it, never `-D`.
   - remote: `git push origin --delete <branch>`, one command per confirmed branch.
6. **Report**: deleted, refused (with git's reason), kept in a worktree.

Never delete a branch without that confirmation; never rewrite or push a branch.
