#!/usr/bin/env python3
"""
Archive one OpenSpec change, lint what it synced, and commit (#2503, #2633, CU-76).

The four steps that were done by hand: validate, `openspec archive`, markdownlint
--fix --no-globs on the archived change and the specs that change updates, then a
commit that says `Closes #<issue>`. A Markdown link that names the change and
does not resolve to a file fails the command before that commit.

    python3 workspace/sdlc/finish_openspec_change.py <change> --issue <n> [--test <name>]
"""
from __future__ import annotations

import argparse
import importlib.util
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path

CHANGE_NAME = re.compile(r"^[a-z0-9]+(?:-[a-z0-9]+)*$")
LINTER_REL = Path("frontend") / "node_modules" / ".bin" / "markdownlint-cli2"
LINKS_MODULE = Path(__file__).resolve().with_name("markdown_links.py")


def default_run(cmd: list[str], cwd: Path) -> int:
    env = os.environ.copy()
    env["OPENSPEC_TELEMETRY"] = "0"
    return subprocess.run(cmd, cwd=cwd, env=env).returncode


def _git(root: Path, *args: str) -> subprocess.CompletedProcess[bytes]:
    return subprocess.run(["git", *args], cwd=root, capture_output=True)


def _archives(root: Path, change: str) -> list[Path]:
    folder = root / "docs" / "openspec" / "changes" / "archive"
    if not folder.is_dir():
        return []
    expected = re.compile(rf"^\d{{4}}-\d{{2}}-\d{{2}}-{re.escape(change)}$")
    return sorted(path for path in folder.iterdir() if path.is_dir() and expected.match(path.name))


def locate(root: Path, change: str) -> tuple[str, Path | None]:
    active = root / "docs" / "openspec" / "changes" / change
    if active.is_dir():
        return "active", active
    found = _archives(root, change)
    if found:
        return "archived", found[-1]
    return "missing", None


def load_links():
    if not LINKS_MODULE.is_file():
        raise RuntimeError(f"{LINKS_MODULE.name} is missing; links cannot be checked")
    spec = importlib.util.spec_from_file_location("markdown_links", LINKS_MODULE)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


def working_tree_files(root: Path) -> set[str]:
    names: set[str] = set()
    result = _git(root, "ls-files", "-z", "--cached", "--others", "--exclude-standard")
    if result.returncode != 0:
        return names
    for item in result.stdout.split(b"\0"):
        if not item:
            continue
        name = item.decode("utf-8")
        path = root / name
        if path.exists() or path.is_symlink():
            names.add(name)
    return names


def dangling_links(root: Path, change: str) -> list[str]:
    links = load_links()
    extra = working_tree_files(root)
    index = links.Index(root, extra_existing=extra)
    index.drop_missing()
    problems = []
    tracked, extra_md = links.markdown_documents(root)
    for document in tracked + extra_md:
        path = root / document
        if path.is_symlink() or not path.is_file():
            continue
        try:
            text = path.read_text(encoding="utf-8")
        except (OSError, UnicodeDecodeError):
            continue
        for link in links.find_links(text):
            target = links.split_target(link.raw)[0]
            if change not in target or "://" in target:
                continue
            resolved = links.resolve_from(document, link.raw)
            if resolved is None:
                continue
            if index.exists(resolved) != "open":
                problems.append(f"{document} -> {target}")
    return problems


def change_specs(folder: Path) -> list[str]:
    specs_root = folder / "specs"
    if not specs_root.is_dir():
        return []
    found = []
    for path in sorted(specs_root.rglob("spec.md")):
        if path.is_file() or path.is_symlink():
            found.append(path.relative_to(specs_root).parent.as_posix())
    return found


def spec_paths(root: Path, capabilities: list[str]) -> list[Path]:
    return [root / "docs" / "openspec" / "specs" / cap / "spec.md" for cap in capabilities]


def symbolic_links(root: Path, folder: Path, extra: list[Path]) -> list[Path]:
    found = []
    if folder.is_symlink():
        found.append(folder)
    elif folder.is_dir():
        for path in folder.rglob("*"):
            if path.is_symlink():
                found.append(path)
    for path in extra:
        current = path
        while True:
            if current.is_symlink():
                found.append(current)
                break
            if current == root or current.parent == current:
                break
            current = current.parent
    unique = []
    seen = set()
    for path in found:
        key = str(path)
        if key not in seen:
            seen.add(key)
            unique.append(path)
    return unique


def literal(path: str) -> str:
    return f":(top,literal){path}"


def _rel(root: Path, path: Path) -> str:
    return path.relative_to(root).as_posix()


def pending_under(root: Path, prefixes: list[str]) -> list[tuple[str, str]]:
    if not prefixes:
        return []
    result = _git(
        root,
        "status",
        "--porcelain",
        "-z",
        "--untracked-files=all",
        "--no-renames",
        "--",
        *[literal(prefix) for prefix in prefixes],
    )
    if result.returncode != 0:
        raise RuntimeError(result.stderr.decode("utf-8", "replace") or "git status failed")
    found = []
    for raw in result.stdout.split(b"\0"):
        if not raw:
            continue
        text = raw.decode("utf-8", "surrogateescape")
        found.append((text[:2], text[3:]))
    return found


def in_index(root: Path, path: str) -> bool:
    result = _git(root, "ls-files", "--error-unmatch", "--", literal(path))
    return result.returncode == 0


def can_add(root: Path, path: str) -> bool:
    target = root / path
    return target.exists() or target.is_symlink() or in_index(root, path)


def lint_targets(root: Path, change: str) -> list[Path]:
    _state, folder = locate(root, change)
    files = []
    if folder:
        files.extend(
            path for path in folder.rglob("*.md") if path.is_file() and not path.is_symlink()
        )
        files.extend(
            path
            for path in spec_paths(root, change_specs(folder))
            if path.is_file() and not path.is_symlink()
        )
    return sorted(set(files))


def commit_message(change: str, issue: int, test: str | None) -> str:
    lines = [f"chore(openspec): archive {change}", "", f"Closes #{issue}"]
    if test:
        lines.append(f"Test: {test}")
    return "\n".join(lines) + "\n"


def _print_list(heading: str, paths: list[str]) -> None:
    print(f"{heading}:")
    for path in paths:
        print(path)
    print()


def committed_files(root: Path) -> list[str]:
    result = _git(root, "diff-tree", "--no-commit-id", "--name-only", "--no-renames", "-r", "-z", "HEAD")
    if result.returncode != 0:
        return []
    names = [
        item.decode("utf-8", "surrogateescape")
        for item in result.stdout.split(b"\0")
        if item
    ]
    return names


def finish(root: Path, change: str, issue: int, test: str | None = None, run=default_run) -> int:
    if not CHANGE_NAME.match(change):
        print(f"change name must be a slug, got {change!r}", file=sys.stderr)
        return 2
    root = Path(root)
    state, folder = locate(root, change)
    if state == "missing" or folder is None:
        print(f"no active or archived change {change}", file=sys.stderr)
        return 2
    linter = root / LINTER_REL
    if not linter.is_file():
        print(
            f"markdownlint-cli2 is missing at {LINTER_REL.as_posix()}; run `cd frontend && npm ci`",
            file=sys.stderr,
        )
        return 1
    capabilities = change_specs(folder)
    specs = spec_paths(root, capabilities)
    links = symbolic_links(root, folder, specs)
    if links:
        print("symbolic link refused:", file=sys.stderr)
        for link in links:
            print(_rel(root, link), file=sys.stderr)
        return 1
    try:
        links = load_links()
    except RuntimeError as exc:
        print(str(exc), file=sys.stderr)
        return 1
    if state == "active":
        extra = working_tree_files(root)
        broken = links.broken_in_folder(root, folder, extra_existing=extra)
        if broken:
            print("broken link in the active change:", file=sys.stderr)
            for problem in broken:
                print(problem, file=sys.stderr)
            return 1
        for spec in specs:
            rel = _rel(root, spec)
            if pending_under(root, [rel]):
                print(f"pending edits in specification {rel}", file=sys.stderr)
                return 1
        if run is default_run and shutil.which("openspec") is None:
            print("openspec is not installed", file=sys.stderr)
            return 1
        docs = root / "docs"
        if run(["openspec", "validate", change, "--strict"], docs) != 0:
            return 1
        old_folder = f"docs/openspec/changes/{change}"
        if run(["openspec", "archive", change, "--yes"], docs) != 0:
            return 1
        state, folder = locate(root, change)
        if state != "archived" or folder is None:
            print(f"archive of {change} did not produce docs/openspec/changes/archive/<date>-{change}", file=sys.stderr)
            return 1
        extra = working_tree_files(root)
        links.rewrite_moved_links(
            root,
            old_folder,
            _rel(root, folder),
            extra_existing=extra,
        )
        capabilities = change_specs(folder)
        specs = spec_paths(root, capabilities)
    elif state == "archived" and folder is not None:
        extra = working_tree_files(root)
        links.repair(root, paths=[_rel(root, folder)], extra_existing=extra)
    prefixes = [
        f"docs/openspec/changes/{change}",
        _rel(root, folder),
        *[_rel(root, spec) for spec in specs],
    ]
    pending = pending_under(root, prefixes)
    if state == "archived" and not pending:
        print(f"archived change {change} has nothing pending")
        return 0
    targets = lint_targets(root, change)
    before = {_rel(root, path): path.read_bytes() for path in targets}
    if targets:
        command = [str(linter), "--fix", "--no-globs", *[f":{_rel(root, path)}" for path in targets]]
        if run(command, root) != 0:
            print("markdownlint-cli2 could not correct every finding", file=sys.stderr)
            return 1
    corrected = [
        rel
        for rel, content in before.items()
        if (root / rel).is_file() and (root / rel).read_bytes() != content
    ]
    problems = dangling_links(root, change)
    if problems:
        print("dangling link to the change:", file=sys.stderr)
        for problem in problems:
            print(problem, file=sys.stderr)
        return 1
    pending = pending_under(root, prefixes)
    if not pending:
        print(f"archived change {change} has nothing pending")
        _print_list("Corrected", corrected)
        _print_list("Committed", [])
        return 0
    addable = [path for _status, path in pending if can_add(root, path)]
    if addable:
        if run(["git", "add", "-A", "--", *[literal(path) for path in addable]], root) != 0:
            return 1
    pending = pending_under(root, prefixes)
    if not pending:
        print(f"archived change {change} has nothing pending")
        _print_list("Corrected", corrected)
        _print_list("Committed", [])
        return 0
    message = commit_message(change, issue, test)
    if run(["git", "commit", "-m", message, "--only", "--", *[literal(path) for _status, path in pending]], root) != 0:
        return 1
    _print_list("Corrected", corrected)
    _print_list("Committed", committed_files(root))
    return 0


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
