#!/usr/bin/env python3
"""Factory and RepoLens extraction boundaries (two systems, ADR-006 of the kit).

Static scan (always): the kit's own scan (core and dashboard) and RepoLens's own boundary test, each owned by
its system: adopter markers, parent-index escapes, and imports across the two.

Copy check: each tree is copied outside the repository and runs its own tests
plus a CLI help check. RepoLens tests run when pytest is importable.
"""
from __future__ import annotations

import importlib.util
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
KIT = ROOT / "framework" / "ai-sdlc"
REPOLENS = ROOT / "framework" / "repolens"

# The kit stopped shipping aisdlc.boundaries when it retired factory-dashboard (kit 2.0.0).
# The adopter keeps the same scan so a pin cannot name Notaire or import RepoLens.
ADOPTER = re.compile("|".join(["notai" + "re", "backend" + "-api", "workspace" + "/sdlc"]), re.IGNORECASE)
IMPORT_REPOLENS = re.compile(r"^\s*(?:import|from)\s+repolens\b", re.MULTILINE)
PARENT_ESCAPE = re.compile(r"\.parents\[\s*([3-9]|\d{2,})\s*\]")
FACTORY_CORE = ("aisdlc", "bin", "templates", "plugins", "profiles")
DASHBOARD = ("ui",)


def _hits(path: Path, root: Path, text: str, patterns: tuple[re.Pattern[str], ...]) -> list[str]:
    found = []
    for number, line in enumerate(text.splitlines(), 1):
        if any(pattern.search(line) for pattern in patterns):
            found.append(f"{path.relative_to(root)}:{number}: {line.strip()}")
    return found


def _files(root: Path, folders: tuple[str, ...], suffixes: tuple[str, ...]) -> list[Path]:
    paths: list[Path] = []
    for folder in folders:
        base = root / folder
        if not base.exists():
            continue
        for path in sorted(base.rglob("*")):
            if not path.is_file() or "__pycache__" in path.parts:
                continue
            if path.suffix in suffixes or path.name in suffixes:
                paths.append(path)
    return paths


def scan_factory(kit: Path) -> list[str]:
    hits: list[str] = []
    for path in _files(kit, FACTORY_CORE, (".py", ".sh", ".toml", ".yml", ".yaml", ".md")):
        text = path.read_text(encoding="utf-8", errors="replace")
        hits.extend(_hits(path, kit, text, (ADOPTER, IMPORT_REPOLENS, PARENT_ESCAPE)))
    return hits


def scan_dashboard(kit: Path) -> list[str]:
    hits: list[str] = []
    for path in _files(kit, DASHBOARD, (".ts", ".tsx", ".js", ".css", ".html", ".md")):
        hits.extend(_hits(path, kit, path.read_text(encoding="utf-8", errors="replace"), (ADOPTER,)))
    return hits


def scan_repolens() -> list[str]:
    """RepoLens owns its boundary test; run it here without pytest so a host without its stack still checks."""
    spec = importlib.util.spec_from_file_location("repolens_boundaries", REPOLENS / "tests" / "test_boundaries.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    try:
        module.test_the_package_runners_and_launcher_stay_free_of_the_kit_and_of_adopters()
        module.test_repolens_does_not_live_inside_the_factory_kit()
    except AssertionError as exc:
        return [str(exc)]
    return []


def _fail(title: str, hits: list[str]) -> int:
    print(f"FAIL {title}")
    for hit in hits:
        print(f"  {hit}")
    return 1


def _copy(src: Path, dst: Path, exclude: set[str]) -> None:
    def ignore(directory: str, names: list[str]) -> set[str]:
        skipped = {"__pycache__", ".pytest_cache", ".ruff_cache", ".venv", ".venv-telemetry", "dist", "build",
                   "node_modules", "test-results", ".e2e-factory"}
        if Path(directory) == src:
            skipped |= exclude
        return {name for name in names if name in skipped or name.endswith(".egg-info")}

    shutil.copytree(src, dst, ignore=ignore, symlinks=False)


def _run(argv: list[str], cwd: Path) -> subprocess.CompletedProcess[str]:
    return subprocess.run(argv, cwd=cwd, text=True, capture_output=True, check=False)


def main() -> int:
    failed = 0
    factory_hits = scan_factory(KIT) + scan_dashboard(KIT)
    repolens_hits = scan_repolens()
    if factory_hits:
        failed |= _fail("factory core", factory_hits)
    else:
        print("factory core and dashboard: no adopter marker, no repolens import, no parent escape")
    if repolens_hits:
        failed |= _fail("repolens core", repolens_hits)
    else:
        print("repolens core: no adopter marker, no aisdlc import, no parent escape")
    if failed:
        return failed

    with tempfile.TemporaryDirectory(prefix="aisdlc-extract-") as tmp:
        base = Path(tmp)
        factory_copy = base / "ai-sdlc"
        repolens_copy = base / "repolens"
        _copy(KIT, factory_copy, set())
        _copy(REPOLENS, repolens_copy, set())
        print(f"copied the factory kit to {factory_copy}")
        suite = _run([sys.executable, "-m", "unittest", "discover", "-s", "tests", "-q"], factory_copy)
        if suite.returncode != 0:
            sys.stdout.write(suite.stdout[-4000:])
            sys.stderr.write(suite.stderr[-4000:])
            print("FAIL factory copy tests")
            return 1
        print("factory copy: unittest ok")
        help_run = _run([sys.executable, "bin/aisdlc", "--help"], factory_copy)
        if help_run.returncode != 0:
            print(help_run.stderr)
            print("FAIL factory copy CLI")
            return 1
        print("factory copy: aisdlc --help ok")

        probe = _run([sys.executable, "-c", "import pytest"], repolens_copy)
        if probe.returncode != 0:
            print("repolens copy tests skipped: pytest is not importable")
        else:
            tests = _run([sys.executable, "-m", "pytest", "-q", "-p", "no:cacheprovider", "tests"], repolens_copy)
            if tests.returncode != 0:
                sys.stdout.write(tests.stdout[-4000:])
                sys.stderr.write(tests.stderr[-4000:])
                print("FAIL repolens copy tests")
                return 1
            print("repolens copy: pytest ok")
        cli = _run([sys.executable, "-m", "repolens", "--help"], repolens_copy)
        if cli.returncode != 0:
            print(cli.stderr)
            print("FAIL repolens copy CLI")
            return 1
        print("repolens copy: python -m repolens --help ok")
    print("extraction boundaries: ok")
    return 0


if __name__ == "__main__":
    sys.exit(main())
