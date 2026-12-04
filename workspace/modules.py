#!/usr/bin/env python3
"""The Foreman's view of the system: reads workspace/modules.yaml (issue #1292, ADR-026).

  python3 workspace/modules.py list                     modules, dependencies first
  python3 workspace/modules.py affected <path>...       modules a change touches, plus their dependents
  python3 workspace/modules.py verify <module>|--all [--dry-run] [--jobs N]
"""
import argparse
from concurrent.futures import ThreadPoolExecutor
import logging
import os
import re
import subprocess
import sys
from pathlib import Path

import yaml

REPO_ROOT = Path(__file__).resolve().parents[1]
MANIFEST = REPO_ROOT / "workspace" / "modules.yaml"
GITMODULE_PATH = re.compile(r"^\s*path\s*=\s*(\S+)")
LOGGER = logging.getLogger(__name__)


def load_modules():
    return yaml.safe_load(MANIFEST.read_text(encoding="utf-8"))["modules"]


def submodule_paths(root):
    gitmodules = root / ".gitmodules"
    if not gitmodules.is_file():
        return []
    paths = []
    for line in gitmodules.read_text(encoding="utf-8").splitlines():
        match = GITMODULE_PATH.match(line)
        if match:
            paths.append(match.group(1))
    return paths


def submodule_root(root, path):
    if path == ".":
        return None
    for sub in submodule_paths(root):
        if path == sub or path.startswith(sub + "/"):
            return sub
    if not (root / ".gitmodules").is_file():
        target = root / path
        if target.is_dir() and not (target / ".git").exists() and not any(target.iterdir()):
            return path
    return None


def submodule_ready(root, path):
    sub = submodule_root(root, path)
    if sub is None:
        return True
    return (root / sub / ".git").exists()


def ordered(modules):
    result, seen = [], set()

    def visit(name):
        if name in seen:
            return
        seen.add(name)
        for dependency in modules[name]["depends_on"]:
            visit(dependency)
        result.append(name)

    for name in modules:
        visit(name)
    return result


def owned_paths(module):
    return [module["path"], *module.get("extra_paths", [])]


def touched(modules, paths):
    return {
        name for name, module in modules.items()
        for path in paths for owned in owned_paths(module)
        if path == owned or path.startswith(owned + "/")
    }


def affected(modules, paths):
    result = touched(modules, paths)
    grew = True
    while grew:
        grew = False
        for name, module in modules.items():
            if name not in result and result & set(module["depends_on"]):
                result.add(name)
                grew = True
    return [name for name in ordered(modules) if name in result]


def verify_one(name, command, dry_run, buffered):
    if dry_run:
        return "passed", command + "\n", ""
    if buffered:
        result = subprocess.run(command, shell=True, cwd=REPO_ROOT, capture_output=True, text=True)
        return ("passed" if result.returncode == 0 else "failed"), result.stdout, result.stderr
    result = subprocess.run(command, shell=True, cwd=REPO_ROOT)
    return ("passed" if result.returncode == 0 else "failed"), "", ""


def verify(modules, names, dry_run, jobs=1):
    jobs = max(1, jobs or 1)
    to_run = []
    outcomes = {}
    for name in names:
        path = modules[name]["path"]
        sub = submodule_root(REPO_ROOT, path)
        if sub is not None and not (REPO_ROOT / sub / ".git").exists():
            outcomes[name] = ("skipped", f"skip {name}: submodule {sub} not initialised — git submodule update --init {sub}\n", "")
        else:
            to_run.append(name)

    buffered = jobs > 1
    if buffered and to_run:
        with ThreadPoolExecutor(max_workers=jobs) as pool:
            futures = {name: pool.submit(verify_one, name, modules[name]["verify"], dry_run, True) for name in to_run}
            for name in to_run:
                outcomes[name] = futures[name].result()
    else:
        for name in to_run:
            command = modules[name]["verify"]
            print(command)
            if dry_run:
                outcomes[name] = ("passed", "", "")
            else:
                outcomes[name] = verify_one(name, command, False, False)

    passed = skipped = failed = 0
    for name in names:
        status, out, err = outcomes[name]
        if status == "skipped":
            skipped += 1
            print(out, end="")
        elif status == "passed":
            passed += 1
            if buffered or dry_run:
                if buffered:
                    print(modules[name]["verify"])
                if out:
                    print(out, end="")
                if err:
                    print(err, end="", file=sys.stderr)
        else:
            failed += 1
            if buffered:
                print(modules[name]["verify"])
                if out:
                    print(out, end="")
                if err:
                    print(err, end="", file=sys.stderr)
            print(f"verify failed: {name}", file=sys.stderr)

    summary = f"verify: {passed} passed, {skipped} skipped, {failed} failed"
    print(summary)
    LOGGER.info(summary)
    return 0 if failed == 0 else 1


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("list")
    sub.add_parser("affected").add_argument("paths", nargs="+")
    check = sub.add_parser("verify")
    check.add_argument("module", nargs="?")
    check.add_argument("--all", action="store_true")
    check.add_argument("--dry-run", action="store_true")
    check.add_argument("--jobs", type=int, default=os.cpu_count() or 1)
    args = parser.parse_args(argv)
    modules = load_modules()
    if args.command == "list":
        print("\n".join(ordered(modules)))
    elif args.command == "affected":
        print("\n".join(affected(modules, args.paths)))
    else:
        if not args.all and args.module not in modules:
            print(f"unknown module: {args.module}", file=sys.stderr)
            return 2
        names = ordered(modules) if args.all else [args.module]
        return verify(modules, names, args.dry_run, jobs=args.jobs)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
