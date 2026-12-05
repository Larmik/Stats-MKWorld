#!/usr/bin/env python3
"""Deterministic plumbing of the ticket pipeline.

Each mechanical step is ONE call with a short output, so an agent spends one
turn where it would spend ten (every turn re-reads the agent's whole context).
Run from the main checkout: `python3 .claude/scripts/pipeline.py <command> …`.

  doctor                              check git, gh, jq, python, project.json, hooks
  worktree --ticket N [--base B]      create or reuse the ticket worktree, print its path
  build --worktree WT                 run commands.build; print OK, or the log tail on failure
  rules --worktree WT [--base B] [--files F…]
                                      print the rules whose `paths` match the changed (or given) files
  map [--max-lines N] [--exclude RE…] split the tracked code into areas of at most N lines
  finalize --worktree WT --ticket N --slug S --title T [--base B] [--result R]
                                      rename branch, check scope, commit, push, draft PR
"""
from __future__ import annotations

import argparse
import json
import re
import subprocess
import sys
import time
from pathlib import Path

# Never committed, whatever the project's .gitignore says.
FORBIDDEN = re.compile(
    r"(^|/)(tmp/|\.env(\.|$)|.*\.(keystore|jks|p8|p12|pem|key)$|google-services\.json$"
    r"|service-account.*\.json$|GoogleService-Info.*\.plist$|secrets\.properties$|local\.properties$)"
)
LOG_TAIL = 40


def fail(message: str, code: int = 1) -> None:
    print(f"ERROR: {message}")
    raise SystemExit(code)


def run(args: list[str], cwd: Path | None = None, check: bool = True) -> subprocess.CompletedProcess:
    try:
        proc = subprocess.run(args, cwd=cwd, capture_output=True, text=True)
    except FileNotFoundError:
        proc = subprocess.CompletedProcess(args, 127, "", f"{args[0]}: command not found")
    if check and proc.returncode != 0:
        fail(f"{' '.join(args)}\n{(proc.stderr or proc.stdout).strip()[-1500:]}")
    return proc


def git(wt: Path, *args: str, check: bool = True) -> str:
    return run(["git", "-C", str(wt), *args], check=check).stdout.strip()


def main_checkout(start: Path) -> Path:
    common = git(start, "rev-parse", "--path-format=absolute", "--git-common-dir")
    return Path(common).parent


def config(root: Path) -> dict:
    try:
        return json.loads((root / ".claude/project.json").read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        fail(f"cannot read .claude/project.json: {error}")
    return {}


def base_ref(cfg: dict, explicit: str | None) -> str:
    base = explicit or cfg.get("git", {}).get("baseBranch", "master")
    return base if base.startswith("origin/") else f"origin/{base}"


def secret_paths(cfg: dict) -> list[str]:
    """Secrets of project.json, relative to the root: the `dir` folder, then the `files` entries."""
    secrets = cfg.get("secrets") or {}
    paths = ([secrets["dir"]] if secrets.get("dir") else []) + list(secrets.get("files") or [])
    return [p.rstrip("/") for p in paths]


def is_secret(path: str, secrets: list[str]) -> bool:
    return bool(FORBIDDEN.search(path)) or any(path == s or path.startswith(s + "/") for s in secrets)


def link_secrets(root: Path, wt: Path, cfg: dict) -> str:
    """Symlink every gitignored secret (folder or file) whose parent exists in the worktree; never reads them."""
    notes = []
    for name in secret_paths(cfg):
        source, target = root / name, wt / name
        if not source.exists() or not target.parent.is_dir():
            continue
        if run(["git", "-C", str(root), "check-ignore", "-q", name], check=False).returncode != 0:
            notes.append(f"secrets: '{name}' is not gitignored, not linked")
            continue
        if source.is_dir():
            # A trailing-slash ignore rule (`dir/`) does not match a symlink: exclude it locally too.
            exclude = Path(git(root, "rev-parse", "--path-format=absolute", "--git-common-dir")) / "info/exclude"
            exclude.parent.mkdir(exist_ok=True)
            lines = exclude.read_text(encoding="utf-8").splitlines() if exclude.exists() else []
            if f"/{name}" not in lines:
                exclude.write_text("\n".join([*lines, f"/{name}"]) + "\n", encoding="utf-8")
        if target.is_symlink() and not target.exists():
            target.unlink()
        if not target.exists():
            target.symlink_to(source)
            notes.append(f"secrets: linked {target}")
    return "\n".join(notes)


# --------------------------------------------------------------------------- #


def cmd_doctor(args) -> int:
    """One line per check; exit 1 if any check fails."""
    checks: list[tuple[bool, str]] = []
    checks.append((sys.version_info >= (3, 10), f"python {sys.version.split()[0]} (>= 3.10)"))
    root = main_checkout(Path.cwd())
    cfg = config(root)
    placeholders = [k for k, v in _flatten(cfg).items() if isinstance(v, str) and v.startswith("<")]
    checks.append((not placeholders, "project.json filled" + (f" — placeholders: {', '.join(placeholders)}" if placeholders else "")))
    base = base_ref(cfg, None)
    remote = run(["git", "-C", str(root), "ls-remote", "--exit-code", "--heads", "origin", base.split("/", 1)[1]], check=False)
    checks.append((remote.returncode == 0, f"base branch {base} exists on origin"))
    checks.append((run(["jq", "--version"], check=False).returncode == 0, "jq installed (hooks)"))
    hooks = list((root / ".claude/hooks").glob("*.sh"))
    not_exec = [h.name for h in hooks if not (h.stat().st_mode & 0o111)]
    checks.append((not not_exec, "hooks executable" + (f" — chmod +x {', '.join(not_exec)}" if not_exec else "")))
    gh = run(["gh", "--version"], cwd=root, check=False)
    checks.append((gh.returncode == 0, "gh installed" if gh.returncode == 0 else "gh installed — brew install gh"))
    if gh.returncode == 0:
        auth = run(["gh", "auth", "status"], cwd=root, check=False)
        checks.append((auth.returncode == 0, "gh authenticated" if auth.returncode == 0 else "gh authenticated — gh auth login"))
        repo = run(["gh", "repo", "view", "--json", "nameWithOwner", "-q", ".nameWithOwner"], cwd=root, check=False)
        expected = cfg.get("github", {}).get("repo", "")
        ok = repo.returncode == 0 and (expected.startswith("<") or repo.stdout.strip() == expected)
        checks.append((ok, f"gh sees the repo {repo.stdout.strip() or '?'} (project.json: {expected})"))
        helper = run(["git", "-C", str(root), "config", "--get-regexp", r"credential\..*helper"], check=False).stdout
        url = git(root, "remote", "get-url", "origin", check=False)
        # Any working helper counts (gh, macOS keychain…): the ls-remote above went through it.
        pushes = "gh auth git-credential" in helper or not url.startswith("https://") or (bool(helper.strip()) and remote.returncode == 0)
        checks.append((pushes, "git push authenticated (gh, SSH or credential helper)" if pushes else "git push authenticated — gh auth setup-git"))
        if cfg.get("github", {}).get("board"):
            scoped = "'project'" in auth.stdout + auth.stderr
            checks.append((scoped, "gh token has the project scope (github.board)" if scoped else "gh token has the project scope — gh auth refresh -s project"))
    for ok, label in checks:
        print(f"{'OK ' if ok else 'KO '} {label}")
    return 0 if all(ok for ok, _ in checks) else 1


def _flatten(data: dict, prefix: str = "") -> dict:
    out = {}
    for key, value in data.items():
        if key.startswith("_"):
            continue
        name = f"{prefix}{key}"
        out.update(_flatten(value, name + ".") if isinstance(value, dict) else {name: value})
    return out


def cmd_worktree(args) -> int:
    root = main_checkout(Path.cwd())
    cfg = config(root)
    base = base_ref(cfg, args.base)
    git(root, "fetch", "-p", "-q")
    g = cfg.get("git", {})
    path = (root / g.get("worktreeParent", "..")).resolve() / f"{g.get('worktreePrefix', 'wt-')}{args.ticket}"
    listed = git(root, "worktree", "list", "--porcelain")
    if f"worktree {path}" not in listed:
        branches = git(root, "branch", "--list", f"{args.ticket}_*", "--format=%(refname:short)").split()
        remote = git(root, "branch", "-r", "--list", f"origin/{args.ticket}_*", "--format=%(refname:short)").split()
        if branches:
            git(root, "worktree", "add", str(path), branches[0])
        elif remote:
            git(root, "worktree", "add", "--track", "-b", remote[0].split("/", 1)[1], str(path), remote[0])
        else:
            git(root, "worktree", "add", str(path), "-b", f"{args.ticket}_wip", base)
        status = "created"
    else:
        status = "reused"
    (path / "tmp").mkdir(exist_ok=True)
    print(f"WORKTREE {path} ({status}, branch {git(path, 'branch', '--show-current')}, base {base})")
    note = link_secrets(root, path, cfg)
    if note:
        print(note)
    return 0


def cmd_build(args) -> int:
    wt = Path(args.worktree).resolve()
    command = config(main_checkout(wt)).get("commands", {}).get("build", "")
    if not command or command.startswith("<"):
        fail("commands.build is not configured in .claude/project.json")
    log = wt / "tmp/build.log"
    log.parent.mkdir(exist_ok=True)
    start = time.time()
    with log.open("w", encoding="utf-8") as stream:
        code = subprocess.run(command, shell=True, cwd=wt, stdout=stream, stderr=subprocess.STDOUT).returncode
    seconds = int(time.time() - start)
    if code == 0:
        print(f"BUILD OK ({seconds}s) — log {log}")
        return 0
    tail = log.read_text(encoding="utf-8", errors="replace").splitlines()[-LOG_TAIL:]
    print(f"BUILD FAILED exit={code} ({seconds}s) — full log {log}\n" + "\n".join(tail))
    return 1


def glob_regex(pattern: str) -> re.Pattern:
    out, i = "", 0
    while i < len(pattern):
        if pattern.startswith("**/", i):
            out, i = out + "(?:.*/)?", i + 3
        elif pattern.startswith("**", i):
            out, i = out + ".*", i + 2
        elif pattern[i] == "*":
            out, i = out + "[^/]*", i + 1
        elif pattern[i] == "?":
            out, i = out + "[^/]", i + 1
        else:
            out, i = out + re.escape(pattern[i]), i + 1
    return re.compile(f"^{out}$")


def rule_paths(text: str) -> list[str] | None:
    """`paths` globs of a rule frontmatter; None when the rule has no `paths`."""
    match = re.match(r"^---\n(.*?)\n---", text, re.S)
    if not match or not re.search(r"^paths:", match.group(1), re.M):
        return None
    block = match.group(1).split("paths:", 1)[1]
    return re.findall(r'^\s*-\s*["\']?([^"\'\n]+)["\']?\s*$', block, re.M)


def cmd_rules(args) -> int:
    wt = Path(args.worktree).resolve()
    if args.files:
        changed = set(args.files)
        print(f"FILES {len(changed)}")
    else:
        base = base_ref(config(main_checkout(wt)), args.base)
        changed = set(git(wt, "diff", "--name-only", base).split())
        changed |= set(git(wt, "ls-files", "--others", "--exclude-standard").split())
        print(f"CHANGED {len(changed)} file(s) vs {base}")
    for rule in sorted((wt / ".claude/rules").rglob("*.md")):
        globs = rule_paths(rule.read_text(encoding="utf-8"))
        if globs is None:
            print(f"{rule} (global)")
            continue
        regexes = [glob_regex(g) for g in globs if not g.startswith("<")]
        hits = [f for f in changed if any(r.match(f) for r in regexes)]
        if hits:
            print(f"{rule} ({len(hits)} file(s))")
    return 0


TEXT_SKIP = re.compile(r"\.(png|jpe?g|gif|webp|ico|pdf|zip|jar|aar|so|dylib|ttf|otf|woff2?|mp[34]|lock)$|(^|/)(package-lock\.json|yarn\.lock|Podfile\.lock|gradlew(\.bat)?)$")


def cmd_map(args) -> int:
    """Group tracked text files by directory into areas of at most --max-lines lines."""
    root = main_checkout(Path.cwd())
    sizes: dict[str, int] = {}
    for path in git(root, "ls-files").splitlines():
        if TEXT_SKIP.search(path) or path.startswith((".claude/", ".github/")):
            continue
        if any(re.search(pattern, path) for pattern in args.exclude or []):
            continue
        try:
            with (root / path).open("rb") as stream:
                sizes[path] = sum(1 for _ in stream)
        except OSError:
            continue

    def lines(prefix: str) -> int:
        return sum(n for p, n in sizes.items() if p.startswith(prefix))

    areas: list[tuple[str, int, int]] = []

    def split(prefix: str) -> None:
        files = [p for p in sizes if p.startswith(prefix)]
        total = sum(sizes[p] for p in files)
        children = sorted({p[len(prefix):].split("/", 1)[0] for p in files if "/" in p[len(prefix):]})
        own = [p for p in files if "/" not in p[len(prefix):]]
        if total <= args.max_lines or not children:
            areas.append((prefix or "./", len(files), total))
            return
        for child in children:
            split(f"{prefix}{child}/")
        if own:
            areas.append((f"{prefix or './'}(files)", len(own), sum(sizes[p] for p in own)))

    split("")
    # Pack neighbouring small areas of the same top-level folder up to the limit.
    batches: list[list[tuple[str, int, int]]] = []
    for area in areas:
        top = area[0].split("/", 1)[0]
        last = batches[-1] if batches else None
        if (last and last[0][0].split("/", 1)[0] == top
                and sum(a[2] for a in last) + area[2] <= args.max_lines):
            last.append(area)
        else:
            batches.append([area])
    print(f"MAP {len(sizes)} file(s), {sum(sizes.values())} line(s) -> {len(batches)} area(s) of <= {args.max_lines} lines")
    for index, batch in enumerate(batches, 1):
        total = sum(a[2] for a in batch)
        flag = "  (over limit: one folder)" if total > args.max_lines else ""
        print(f"A{index:02d}\t{sum(a[1] for a in batch)} files\t{total} lines{flag}\t" + " ".join(a[0] for a in batch))
    return 0


def cmd_finalize(args) -> int:
    wt = Path(args.worktree).resolve()
    cfg = config(main_checkout(wt))
    base = base_ref(cfg, args.base)
    n, branch = args.ticket.lstrip("#"), f"{args.ticket.lstrip('#')}_{args.slug}"
    if not re.fullmatch(r"[a-z0-9_]+", args.slug):
        fail("slug must match [a-z0-9_]+")

    if git(wt, "branch", "--show-current") != branch:
        git(wt, "branch", "-m", branch)

    git(wt, "add", "-A")
    staged = git(wt, "diff", "--cached", "--name-status", base).splitlines()
    secrets = secret_paths(cfg)
    bad = [line for line in staged if is_secret(line.split("\t")[-1], secrets)]
    if bad:
        git(wt, "reset", "-q")
        fail("forbidden files staged, nothing committed:\n" + "\n".join(bad), 2)
    if not staged:
        fail("nothing to commit against the base", 2)

    commits = int(git(wt, "rev-list", "--count", f"{base}..HEAD"))
    if commits > 1:
        git(wt, "reset", "-q")
        fail(f"{commits} commits on the branch (a human added some): nothing rewritten", 3)

    tmp = wt / "tmp"
    template = wt / ".github/pull_request_template.md"
    body = template.read_text(encoding="utf-8").replace("<issue>", n) if template.exists() else f"Closes #{n}\n"
    prereview, review = tmp / f"prereview_{n}.md", tmp / f"review_{n}.md"
    body += "\n## Pre-review\n\n" + (prereview.read_text(encoding="utf-8").strip() if prereview.exists()
                                     else "_No pre-review report found._")
    if review.exists():
        body += "\n\n## Review\n\n" + review.read_text(encoding="utf-8").strip()
    if args.result == "capped":
        body += "\n\n> Résultat : plafonné — des retours 🔴/🟠 restent ouverts (voir Review)."
    pr_file, commit_file = tmp / f"pr_{n}.md", tmp / f"commit_{n}.md"
    pr_file.write_text(body + "\n", encoding="utf-8")
    commit_file.write_text(f"#{n} {args.title}\n\n{body}\n", encoding="utf-8")
    git(wt, "commit", *(["--amend"] if commits == 1 else []), "-q", "-F", str(commit_file), "--cleanup=verbatim")
    if "\n## " not in git(wt, "log", "-1", "--format=%B"):
        fail("commit body lost its ## headings", 5)
    print(f"COMMIT {git(wt, 'rev-parse', '--short', 'HEAD')} on {branch} — {len(staged)} file(s):")
    print("\n".join(staged))

    on_remote = run(["git", "-C", str(wt), "ls-remote", "--exit-code", "--heads", "origin", branch],
                    check=False).returncode == 0
    push = ["git", "-C", str(wt), "push", "-q", *(["--force-with-lease"] if on_remote else ["-u"]), "origin", branch]
    pushed = run(push, check=False)
    if pushed.returncode != 0:
        print(f"PUSH FAILED: {pushed.stderr.strip()[-800:]}\nretry: {' '.join(push)}")
        return 4
    if on_remote:
        view = run(["gh", "pr", "view", branch, "--json", "url,state,isDraft", "-q",
                    '.url + " (" + .state + (if .isDraft then ", draft" else "" end) + ")"'],
                   cwd=wt, check=False)
        print(f"PR {view.stdout.strip() or 'none open for this branch — not reopened'}")
        return 0
    create = ["gh", "pr", "create", "--draft", "--base", base.split("/", 1)[1], "--head", branch,
              "--title", f"#{n} {args.title}", "--body-file", str(pr_file)]
    created = run(create, cwd=wt, check=False)
    if created.returncode != 0:
        print(f"PR CREATE FAILED: {created.stderr.strip()[-800:]}")
        return 4
    print(f"PR {created.stdout.strip()} (draft)")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("doctor").set_defaults(func=cmd_doctor)
    p = sub.add_parser("worktree"); p.add_argument("--ticket", required=True); p.add_argument("--base")
    p.set_defaults(func=cmd_worktree)
    p = sub.add_parser("build"); p.add_argument("--worktree", required=True); p.set_defaults(func=cmd_build)
    p = sub.add_parser("rules"); p.add_argument("--worktree", required=True); p.add_argument("--base")
    p.add_argument("--files", nargs="*")
    p.set_defaults(func=cmd_rules)
    p = sub.add_parser("map"); p.add_argument("--max-lines", type=int, default=4000)
    p.add_argument("--exclude", nargs="*", help="regexes of paths to leave out (tests, generated code)")
    p.set_defaults(func=cmd_map)
    p = sub.add_parser("finalize")
    for name in ("--worktree", "--ticket", "--slug", "--title"):
        p.add_argument(name, required=True)
    p.add_argument("--base")
    p.add_argument("--result", default="converged", choices=("converged", "capped"))
    p.set_defaults(func=cmd_finalize)
    args = parser.parse_args()
    return args.func(args)


if __name__ == "__main__":
    sys.exit(main())
