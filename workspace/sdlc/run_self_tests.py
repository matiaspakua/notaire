#!/usr/bin/env python3
"""Run the process self-tests in parallel (#2502, CU76).

Each `test_*.py` file of the given directories runs as its own `python3 -m unittest discover -s <dir> -p <file>`
process, so imports and paths behave exactly as a serial `discover -s <dir>`. Up to os.cpu_count() files run at
once. Only failing files print their output.

In a gate run the environment names the infrastructure selection and a report file. Infrastructure tests the
change cannot affect are left out; every other file still runs. Called by hand, every given file runs.

    python3 workspace/sdlc/run_self_tests.py workspace/tests docs/tests ...
"""
from __future__ import annotations

import os
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

SDLC = Path(__file__).resolve().parent
ROOT = SDLC.parents[2]
MODE_VAR = "NOTAIRE_INFRA_SELECTION"
REPORT_VAR = "NOTAIRE_INFRA_SELECTION_REPORT"


def test_files(directories: list[str]) -> list[tuple[Path, str]]:
    return [(Path(d), f.name) for d in directories for f in sorted(Path(d).glob("test_*.py"))]


def child_env() -> dict[str, str]:
    env = dict(os.environ)
    env.pop(MODE_VAR, None)
    env.pop(REPORT_VAR, None)
    return env


def is_infra_dir(directory: Path) -> bool:
    try:
        resolved = directory.resolve()
    except OSError:
        resolved = directory
    return resolved.name == "tests" and resolved.parent.name == "infra"


def run_one(directory: Path, name: str, guarded: bool) -> tuple[str, int, str]:
    env = child_env()
    if guarded:
        command = [
            sys.executable,
            str(SDLC / "infra_reads_guard.py"),
            "--root",
            str(directory.resolve().parents[1]),
            "--test",
            name,
        ]
        result = subprocess.run(command, capture_output=True, text=True, env=env)
    else:
        result = subprocess.run(
            [sys.executable, "-m", "unittest", "discover", "-s", str(directory), "-p", name],
            capture_output=True,
            text=True,
            env=env,
        )
    return f"{directory}/{name}", result.returncode, result.stdout + result.stderr


def write_report(decision: dict) -> None:
    path = os.environ.get(REPORT_VAR)
    if not path:
        return
    report = Path(path)
    if decision.get("all_run"):
        report.write_text(f"all\n{decision.get('reason') or 'every infrastructure test ran'}\n", encoding="utf-8")
        return
    lines = ["left-out", *decision.get("left_out", [])]
    report.write_text("\n".join(lines) + "\n", encoding="utf-8")


def select_infra(files: list[tuple[Path, str]]) -> tuple[list[tuple[Path, str]], dict | None]:
    mode = os.environ.get(MODE_VAR)
    if not mode:
        return files, None
    sys.path.insert(0, str(SDLC))
    import infra_selection

    repo = ROOT
    infra_dirs = [directory for directory, _name in files if is_infra_dir(directory)]
    if infra_dirs:
        repo = infra_dirs[0].resolve().parents[1]
    decision = infra_selection.decide(repo, mode)
    allowed = set(decision["run"])
    kept = [
        (directory, name)
        for directory, name in files
        if not is_infra_dir(directory) or name in allowed
    ]
    write_report(decision)
    return kept, decision


def main(directories: list[str]) -> int:
    files = test_files(directories)
    files, decision = select_infra(files)
    start = time.monotonic()
    guarded = bool(os.environ.get(MODE_VAR))
    with ThreadPoolExecutor(max_workers=os.cpu_count() or 4) as pool:
        results = list(
            pool.map(lambda item: run_one(item[0], item[1], guarded and is_infra_dir(item[0])), files)
        )
    failed = [(path, output) for path, code, output in results if code != 0]
    for path, output in failed:
        print(f"--- {path} ---\n{output}")
    left = 0 if decision is None else len(decision.get("left_out", []))
    extra = f", {left} not affected" if left else ""
    print(f"self-tests: {len(files)} files, {len(failed)} failed, {time.monotonic() - start:.1f}s{extra}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
