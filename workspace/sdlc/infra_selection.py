#!/usr/bin/env python3
"""Choose which infrastructure tests a pull-request gate runs (#2655, CU76).

    python3 workspace/sdlc/infra_selection.py --write-pin
    python3 workspace/sdlc/infra_selection.py --mode affected --json
"""
from __future__ import annotations

import argparse
import json
import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SELECTION_FILES = (
    "workspace/sdlc/preflight.sh",
    "workspace/sdlc/run_self_tests.py",
    "workspace/sdlc/infra_selection.py",
    "workspace/sdlc/infra_reads_guard.py",
    "workspace/sdlc/infra_test_inputs.json",
    "workspace/sdlc/infra_pin.json",
)
EMPTY_TREE = "4b825dc642cb6eb9a060e54bf8d69288fbee4904"


def git_env(extra: dict[str, str] | None = None) -> dict[str, str]:
    env = {key: value for key, value in os.environ.items() if not key.startswith("GIT_")}
    env["GIT_CONFIG_NOSYSTEM"] = "1"
    env["GIT_CONFIG_GLOBAL"] = os.devnull
    env["GIT_CONFIG_SYSTEM"] = os.devnull
    if extra:
        env.update(extra)
    return env


def git(root: Path, *args: str, extra: dict[str, str] | None = None) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["git", *args],
        cwd=root,
        env=git_env(extra),
        capture_output=True,
        text=True,
    )


def infra_tests(root: Path) -> list[str]:
    folder = root / "infra" / "tests"
    if not folder.is_dir():
        return []
    return sorted(path.name for path in folder.glob("test_*.py"))


def pointer_commit(root: Path) -> str | None:
    result = git(root, "ls-tree", "HEAD", "infra")
    if result.returncode != 0:
        return None
    parts = result.stdout.split()
    if len(parts) >= 3 and parts[0] == "160000":
        return parts[2]
    return None


def infra_tree(root: Path) -> str | None:
    infra = root / "infra"
    if not infra.is_dir():
        return None
    tmp = tempfile.mkdtemp(prefix="infra-tree-", dir=os.environ.get("TMPDIR") or None)
    try:
        git_dir = Path(tmp) / "git"
        extra = {"GIT_DIR": str(git_dir), "GIT_WORK_TREE": str(infra)}
        init = subprocess.run(
            ["git", "init", "--bare", str(git_dir)],
            env=git_env(),
            capture_output=True,
            text=True,
        )
        if init.returncode != 0:
            return None
        for key, value in (
            ("core.excludesFile", os.devnull),
            ("core.autocrlf", "false"),
            ("core.fileMode", "true"),
        ):
            configured = subprocess.run(
                ["git", "config", key, value],
                env=git_env(extra),
                capture_output=True,
                text=True,
            )
            if configured.returncode != 0:
                return None
        added = subprocess.run(
            ["git", "add", "-A"],
            env=git_env(extra),
            capture_output=True,
            text=True,
        )
        if added.returncode != 0:
            return None
        written = subprocess.run(
            ["git", "write-tree"],
            env=git_env(extra),
            capture_output=True,
            text=True,
        )
        if written.returncode != 0:
            return None
        tree = written.stdout.strip()
        return tree or None
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


def load_inputs(root: Path) -> dict | None:
    path = root / "workspace" / "sdlc" / "infra_test_inputs.json"
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return None
    return data if isinstance(data, dict) else None


def load_pin(root: Path) -> dict | None:
    path = root / "workspace" / "sdlc" / "infra_pin.json"
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return None
    if not isinstance(data, dict) or "commit" not in data or "tree" not in data:
        return None
    return data


def changed_paths(root: Path) -> list[str] | None:
    base = git(root, "merge-base", "origin/main", "HEAD")
    if base.returncode != 0 or not base.stdout.strip():
        return None
    names: set[str] = set()
    commands = (
        ("diff", "--name-only", "--no-renames", base.stdout.strip(), "HEAD"),
        ("diff", "--name-only", "--no-renames"),
        ("diff", "--name-only", "--no-renames", "--cached"),
        ("ls-files", "--others", "--exclude-standard"),
    )
    for args in commands:
        result = git(root, *args)
        if result.returncode != 0:
            return None
        names.update(line for line in result.stdout.splitlines() if line)
    return sorted(names)


def declared_hit(changed: list[str], declared: list[str]) -> bool:
    for item in declared:
        if item == "tracked-list":
            return True
        prefix = item.endswith("/")
        for path in changed:
            if path == item or (prefix and path.startswith(item)):
                return True
            if not prefix and (path.startswith(item + "/")):
                return True
    return False


def always_runs(name: str, inputs: dict | None) -> bool:
    if inputs is None or name not in inputs:
        return True
    declared = inputs[name]
    if declared == "tracked-list":
        return True
    if isinstance(declared, list) and "tracked-list" in declared:
        return True
    return False


def all_run(found: list[str], reason: str) -> dict:
    return {
        "found": found,
        "run": list(found),
        "left_out": [],
        "reason": reason,
        "all_run": True,
    }


def decide(root: Path, mode: str) -> dict:
    found = infra_tests(root)
    if mode == "all":
        return all_run(found, "mode asks for every infrastructure test")
    try:
        paths = changed_paths(root)
    except OSError:
        return all_run(found, "git failed")
    if paths is None:
        return all_run(found, "no comparison base or git failed")
    if any(path == "infra" or path.startswith("infra/") for path in paths):
        return all_run(found, "the change touches infra")
    if any(path in SELECTION_FILES for path in paths):
        return all_run(found, "the change touches the selection")
    pin = load_pin(root)
    if pin is None:
        return all_run(found, "the pinned record is missing")
    pointer = pointer_commit(root)
    if pointer is None:
        return all_run(found, "the infra pointer cannot be read")
    if pin["commit"] != pointer:
        return all_run(found, "the pinned record names another commit")
    tree = infra_tree(root)
    if not tree or tree == EMPTY_TREE:
        return all_run(found, "infra content cannot be compared")
    if tree != pin["tree"]:
        return all_run(found, "infra content is not the pinned tree")
    if not (root / "docker-compose.yml").is_file() and not (root / "docker-compose.prod.yml").is_file():
        return all_run(found, "neither compose file is above infra")
    inputs = load_inputs(root)
    if inputs is None:
        return all_run(found, "the declarations cannot be read")
    run: list[str] = []
    left_out: list[str] = []
    for name in found:
        if always_runs(name, inputs):
            run.append(name)
            continue
        declared = inputs.get(name, [])
        if not isinstance(declared, list):
            run.append(name)
            continue
        if declared_hit(paths, declared):
            run.append(name)
        else:
            left_out.append(name)
    return {
        "found": found,
        "run": run,
        "left_out": left_out,
        "reason": "",
        "all_run": False,
    }


def write_pin(root: Path) -> int:
    pointer = pointer_commit(root)
    if pointer is None:
        print("infra pointer cannot be read", file=sys.stderr)
        return 1
    infra = root / "infra"
    if (infra / ".git").exists():
        head = git(infra, "rev-parse", "HEAD")
        if head.returncode != 0 or head.stdout.strip() != pointer:
            print("infra HEAD differs from the pointer", file=sys.stderr)
            return 1
        dirty = git(infra, "status", "--porcelain")
        if dirty.returncode != 0 or dirty.stdout.strip():
            print("infra files differ from the pointer", file=sys.stderr)
            return 1
    tree = infra_tree(root)
    if not tree or tree == EMPTY_TREE:
        print("infra content cannot be recorded", file=sys.stderr)
        return 1
    path = root / "workspace" / "sdlc" / "infra_pin.json"
    path.write_text(json.dumps({"commit": pointer, "tree": tree}, indent=2) + "\n", encoding="utf-8")
    print(f"wrote {path} commit={pointer} tree={tree}")
    return 0


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", default=str(ROOT))
    parser.add_argument("--mode", default="affected")
    parser.add_argument("--json", action="store_true")
    parser.add_argument("--write-pin", action="store_true")
    args = parser.parse_args(argv)
    root = Path(args.root).resolve()
    if args.write_pin:
        return write_pin(root)
    decision = decide(root, args.mode)
    if args.json:
        print(json.dumps(decision))
    else:
        if decision["all_run"]:
            print(f"infrastructure tests: all run ({decision['reason']})")
        else:
            print(f"not affected by the change: {len(decision['left_out'])} infrastructure tests")
            for name in decision["left_out"]:
                print(name)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
