#!/usr/bin/env python3
"""
Archive one OpenSpec change, lint what it synced, and commit (#2503, CU-76).

The four steps that were done by hand: validate, `openspec archive`, markdownlint
--fix on the archived change and any synced spec this worktree already changed,
then a commit that says `Closes #<issue>`. A Markdown link that names the change
and does not resolve to a file fails the command before that commit.

    python3 workspace/sdlc/finish_openspec_change.py <change> --issue <n> [--test <name>]
"""
from __future__ import annotations

import argparse
import os
import re
import subprocess
import sys
from pathlib import Path

CHANGE_NAME = re.compile(r"^[a-z0-9]+(?:-[a-z0-9]+)*$")
LINK = re.compile(r"\[[^\]]*\]\(([^)\s]+)")
SKIP = {".git", "node_modules"}


def default_run(cmd: list[str], cwd: Path) -> int:
    env = os.environ.copy()
    env["OPENSPEC_TELEMETRY"] = "0"
    return subprocess.run(cmd, cwd=cwd, env=env).returncode


def _archives(root: Path, change: str) -> list[Path]:
    folder = root / "docs" / "openspec" / "changes" / "archive"
    if not folder.is_dir():
        return []
    return sorted(
        path for path in folder.iterdir()
        if path.is_dir() and (path.name == change or path.name.endswith("-" + change))
    )


def locate(root: Path, change: str) -> tuple[str, Path | None]:
    active = root / "docs" / "openspec" / "changes" / change
    if active.is_dir():
        return "active", active
    found = _archives(root, change)
    if found:
        return "archived", found[-1]
    return "missing", None


def _markdown(root: Path):
    for name in ("README.md", "CONSTITUTION.md", "CONSTITUTION-AGENT-CARD.md", "AGENTS.md", "CLAUDE.md"):
        path = root / name
        if path.is_file():
            yield path
    for folder in (root / "docs", root / ".claude"):
        if not folder.is_dir():
            continue
        for path in folder.rglob("*.md"):
            if not any(part in SKIP for part in path.parts):
                yield path


def dangling_links(root: Path, change: str) -> list[str]:
    problems = []
    for path in _markdown(root):
        text = path.read_text(encoding="utf-8", errors="replace")
        for match in LINK.finditer(text):
            target = match.group(1).split("#", 1)[0]
            if change not in target or "://" in target:
                continue
            if not (path.parent / target).resolve().exists():
                problems.append(f"{path.relative_to(root)} -> {target}")
    return problems


def _changed_specs(root: Path) -> list[Path]:
    if not (root / ".git").exists():
        return []
    result = subprocess.run(
        ["git", "diff", "--name-only", "HEAD"], cwd=root, capture_output=True, text=True
    )
    if result.returncode != 0:
        return []
    specs = []
    for line in result.stdout.splitlines():
        if line.startswith("docs/openspec/specs/") and line.endswith(".md"):
            specs.append(root / line)
    return specs


def lint_targets(root: Path, change: str) -> list[Path]:
    _state, folder = locate(root, change)
    files = list(folder.rglob("*.md")) if folder else []
    files.extend(path for path in _changed_specs(root) if path.is_file())
    return sorted(set(files))


def commit_message(change: str, issue: int, test: str | None) -> str:
    lines = [f"chore(openspec): archive {change}", "", f"Closes #{issue}"]
    if test:
        lines.append(f"Test: {test}")
    return "\n".join(lines) + "\n"


def finish(root: Path, change: str, issue: int, test: str | None = None, run=default_run) -> int:
    if not CHANGE_NAME.match(change):
        print(f"change name must be a slug, got {change!r}", file=sys.stderr)
        return 2
    root = Path(root)
    state, _folder = locate(root, change)
    if state == "missing":
        print(f"no active or archived change {change}", file=sys.stderr)
        return 2
    docs = root / "docs"
    if state == "active":
        if run(["openspec", "validate", change, "--strict"], docs) != 0:
            return 1
        if run(["openspec", "archive", change, "--yes"], docs) != 0:
            return 1
    targets = lint_targets(root, change)
    if targets:
        linter = root / "frontend" / "node_modules" / ".bin" / "markdownlint-cli2"
        if run([str(linter), "--fix", *[str(path) for path in targets]], root) != 0:
            return 1
    problems = dangling_links(root, change)
    if problems:
        print("dangling link to the change:", file=sys.stderr)
        for problem in problems:
            print(problem, file=sys.stderr)
        return 1
    if run(["git", "add", "--", "docs/openspec/changes", "docs/openspec/specs"], root) != 0:
        return 1
    staged = run(["git", "diff", "--cached", "--quiet"], root)
    if staged == 0:
        return 0
    if staged != 1:
        return staged
    return run(["git", "commit", "-m", commit_message(change, issue, test)], root)


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("change")
    parser.add_argument("--issue", type=int, required=True)
    parser.add_argument("--test", default=None)
    parser.add_argument("--repo", type=Path, default=Path(__file__).resolve().parents[2])
    args = parser.parse_args(argv)
    return finish(args.repo, args.change, args.issue, args.test)


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
