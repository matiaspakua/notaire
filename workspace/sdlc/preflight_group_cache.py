#!/usr/bin/env python3
"""Skip a preflight suite group whose content hash already passed (#2501, CU76).

The hash is `git ls-tree` of the group's path prefixes plus the gate scripts.
`--all` never skips. A pass in a stronger mode covers a weaker one.
"""

from __future__ import annotations

import argparse
import hashlib
import importlib.util
import json
import subprocess
import sys
from pathlib import Path


def _affected():
    path = Path(__file__).with_name("preflight_affected.py")
    spec = importlib.util.spec_from_file_location("preflight_affected", path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


GROUPS = _affected().GROUPS

STRENGTH = {"fast": 0, "default": 1, "full": 2, "all": 3}
GATE_SCRIPTS = (
    "workspace/sdlc/preflight.sh",
    "workspace/sdlc/preflight_affected.py",
    "workspace/sdlc/preflight_group_cache.py",
)


def should_skip(record: dict | None, digest: str, mode: str) -> bool:
    if mode == "all" or not record or record.get("digest") != digest:
        return False
    return STRENGTH.get(record.get("mode"), -1) >= STRENGTH[mode]


def remember(record: dict | None, digest: str, mode: str) -> dict:
    if record and record.get("digest") == digest and STRENGTH.get(record.get("mode"), -1) >= STRENGTH[mode]:
        return record
    return {"digest": digest, "mode": mode}


def _git(repo: Path, *args: str) -> str:
    result = subprocess.run(["git", "-C", str(repo), *args], capture_output=True, text=True, check=True)
    return result.stdout


def digest(repo: Path, prefixes: tuple[str, ...], gates: tuple[str, ...]) -> str:
    chunks: list[str] = []
    for prefix in prefixes:
        chunks.append(_git(repo, "ls-tree", "-r", "HEAD", "--", prefix))
    for gate in gates:
        path = repo / gate
        chunks.append(path.read_text(encoding="utf-8") if path.is_file() else "")
    return hashlib.sha256("\n".join(chunks).encode()).hexdigest()


def cache_path(repo: Path) -> Path:
    common = _git(repo, "rev-parse", "--path-format=absolute", "--git-common-dir").strip()
    return Path(common) / "preflight-group-cache.json"


def load_cache(repo: Path) -> dict:
    path = cache_path(repo)
    if not path.is_file():
        return {}
    return json.loads(path.read_text(encoding="utf-8"))


def save_cache(repo: Path, cache: dict) -> bool:
    path = cache_path(repo)
    try:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(cache, sort_keys=True) + "\n", encoding="utf-8")
    except OSError:
        print(f"pass not recorded: {path} is not writable")
        return False
    return True


def group_names(requested: str) -> list[str]:
    if requested.strip() in ("", "all"):
        return sorted(GROUPS)
    return requested.split()


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=("skip", "record"))
    parser.add_argument("--group", default="")
    parser.add_argument("--groups", default="")
    parser.add_argument("--mode", required=True, choices=tuple(STRENGTH))
    parser.add_argument("--repo", default=".")
    args = parser.parse_args(argv)
    repo = Path(args.repo).resolve()
    cache = load_cache(repo)
    if args.action == "skip":
        prefixes = GROUPS[args.group]
        current = digest(repo, prefixes, GATE_SCRIPTS)
        return 0 if should_skip(cache.get(args.group), current, args.mode) else 1
    for name in group_names(args.groups):
        prefixes = GROUPS[name]
        current = digest(repo, prefixes, GATE_SCRIPTS)
        cache[name] = remember(cache.get(name), current, args.mode)
    save_cache(repo, cache)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
