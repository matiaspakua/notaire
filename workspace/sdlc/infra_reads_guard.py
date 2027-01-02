#!/usr/bin/env python3
"""Fail an infrastructure test that reads a Notaire file its declaration lacks (#2655)."""
from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
import unittest
from pathlib import Path

LAYOUT_COMPOSE = {"docker-compose.yml", "docker-compose.prod.yml"}


def git_env() -> dict[str, str]:
    env = {key: value for key, value in os.environ.items() if not key.startswith("GIT_")}
    env["GIT_CONFIG_NOSYSTEM"] = "1"
    env["GIT_CONFIG_GLOBAL"] = os.devnull
    return env


def kept_paths(root: Path) -> set[str]:
    names: set[str] = set()
    for args in (("ls-files", "-z"), ("ls-files", "-z", "--others", "--exclude-standard")):
        result = subprocess.run(
            ["git", *args],
            cwd=root,
            env=git_env(),
            capture_output=True,
        )
        if result.returncode != 0:
            continue
        for item in result.stdout.split(b"\0"):
            if not item:
                continue
            name = item.decode("utf-8", "surrogateescape")
            if name == "infra" or name.startswith("infra/"):
                continue
            names.add(name)
    return names


def load_declaration(root: Path, test: str):
    path = root / "workspace" / "sdlc" / "infra_test_inputs.json"
    data = json.loads(path.read_text(encoding="utf-8"))
    return data.get(test)


def relative_to_root(root: Path, raw) -> str | None:
    if raw is None:
        return None
    try:
        path = Path(os.fsdecode(raw))
    except (TypeError, ValueError):
        return None
    if not path.is_absolute():
        path = Path.cwd() / path
    try:
        resolved = Path(os.path.abspath(path))
        rel = resolved.relative_to(Path(os.path.abspath(root)))
    except (OSError, ValueError):
        return None
    text = rel.as_posix()
    if text == ".":
        return ""
    if text == "infra" or text.startswith("infra/"):
        return None
    return text


class Guard:
    def __init__(self, root: Path, test: str, declared):
        self.root = root.resolve()
        self.test = test
        self.declared = declared
        self.kept = kept_paths(self.root)
        self.reads: set[str] = set()
        self.tracked = False
        self._orig_stat = os.stat
        self._orig_lstat = os.lstat
        self._orig_listdir = os.listdir
        self._orig_scandir = os.scandir
        self._orig_open = open

    def allows_tracked(self) -> bool:
        if self.declared == "tracked-list":
            return True
        return isinstance(self.declared, list) and "tracked-list" in self.declared

    def declared_files(self) -> list[str]:
        if self.declared == "tracked-list" or self.declared is None:
            return []
        if isinstance(self.declared, list):
            return [item for item in self.declared if item != "tracked-list"]
        return []

    def covered(self, rel: str) -> bool:
        # tracked-list covers listing the root and git's file list, not a content read.
        if rel == "":
            return self.allows_tracked()
        for item in self.declared_files():
            if item.endswith("/"):
                if rel == item.rstrip("/") or rel.startswith(item):
                    return True
            elif rel == item or rel.startswith(item + "/"):
                return True
        return False

    def note(self, raw, *, existence: bool = False) -> None:
        rel = relative_to_root(self.root, raw)
        if rel is None:
            return
        if existence and rel in LAYOUT_COMPOSE:
            return
        if rel == "":
            if existence:
                return
            self.tracked = True
            self.reads.add(".")
            return
        # Only files git tracks or does not ignore, and the folders that hold them.
        # A missing PATH candidate such as workspace/sdlc/bin/docker is neither.
        if rel in self.kept or any(name == rel or name.startswith(rel + "/") for name in self.kept):
            self.reads.add(rel)

    def note_command(self, args, cwd) -> None:
        if not args:
            return
        parts = [os.fsdecode(item) if not isinstance(item, str) else item for item in args]
        command = Path(parts[0]).name
        folder = Path(cwd) if cwd else Path.cwd()
        if command == "git" and any(part == "ls-files" for part in parts[1:]):
            try:
                if folder.resolve() == self.root or self.root in folder.resolve().parents or folder.resolve() == self.root:
                    if folder.resolve() == self.root:
                        self.tracked = True
                        self.reads.add(".")
            except OSError:
                pass
        for part in parts[1:]:
            self.note(part if os.path.isabs(part) else folder / part)

    def install(self) -> None:
        guard = self

        def hook(event: str, args: tuple) -> None:
            if event == "open" and args:
                guard.note(args[0])
            elif event in {"os.listdir", "os.scandir"} and args:
                guard.note(args[0] if args[0] is not None else ".")
            elif event == "subprocess.Popen":
                # args: executable, args, cwd, env
                cmd = args[1] if len(args) > 1 else args[0]
                cwd = args[2] if len(args) > 2 else None
                if isinstance(cmd, (list, tuple)):
                    guard.note_command(cmd, cwd)
                elif cmd:
                    guard.note_command([cmd], cwd)

        sys.addaudithook(hook)

        def wrapped_stat(path, *rest, **kwargs):
            guard.note(path, existence=True)
            return guard._orig_stat(path, *rest, **kwargs)

        def wrapped_lstat(path, *rest, **kwargs):
            guard.note(path, existence=True)
            return guard._orig_lstat(path, *rest, **kwargs)

        def wrapped_listdir(path="."):
            guard.note(path)
            return guard._orig_listdir(path)

        def wrapped_scandir(path="."):
            guard.note(path)
            return guard._orig_scandir(path)

        def wrapped_open(file, *rest, **kwargs):
            guard.note(file)
            return guard._orig_open(file, *rest, **kwargs)

        os.stat = wrapped_stat  # type: ignore[assignment]
        os.lstat = wrapped_lstat  # type: ignore[assignment]
        os.listdir = wrapped_listdir  # type: ignore[assignment]
        os.scandir = wrapped_scandir  # type: ignore[assignment]
        import builtins

        builtins.open = wrapped_open  # type: ignore[assignment]

    def undeclared(self) -> list[str]:
        missing = []
        if self.tracked and not self.allows_tracked():
            missing.append("tracked-list")
        for rel in sorted(self.reads):
            if rel == ".":
                continue
            if not self.covered(rel):
                missing.append(rel)
        return missing


def run_test(root: Path, test: str) -> int:
    declared = load_declaration(root, test)
    guard = Guard(root, test, declared)
    guard.install()
    tests_dir = root / "infra" / "tests"
    sys.path.insert(0, str(tests_dir))
    suite = unittest.defaultTestLoader.discover(str(tests_dir), pattern=test)
    result = unittest.TextTestRunner(stream=sys.stderr, verbosity=1).run(suite)
    missing = guard.undeclared()
    if missing:
        named = ", ".join(missing)
        print(f"{test} reads undeclared Notaire files: {named}", file=sys.stderr)
        return 1
    return 0 if result.wasSuccessful() else 1


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", required=True)
    parser.add_argument("--test", required=True)
    args = parser.parse_args(argv)
    return run_test(Path(args.root).resolve(), args.test)


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
