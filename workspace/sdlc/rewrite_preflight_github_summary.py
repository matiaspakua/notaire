#!/usr/bin/env python3
"""Rewrite the kit runner summary so a GitHub check that was not verified is
listed as not checked, never as passed (#2611), and so is what the architecture
check could not verify (#2626). The kit runner stays unchanged.
"""

from __future__ import annotations

import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

PHRASE = "not checked (GitHub not reachable)"
MARKER_NAME = "notaire-github-not-checked"
ARCHITECTURE_MARKER_NAME = "architecture-not-checked"
INFRA_REPORT_VAR = "NOTAIRE_INFRA_SELECTION_REPORT"
GITHUB_CHECKS = (
    "board Status/label coherence",
    "CHANGELOG Unreleased fence",
    "sdlc exception label",
)
ANSI = re.compile(r"\033\[[0-9;]*m")


def marker_path(name: str = MARKER_NAME) -> Path:
    return Path(os.environ.get("TMPDIR") or tempfile.gettempdir()) / name


def github_unavailable() -> bool:
    if marker_path().is_file():
        return True
    flag = os.environ.get("NOTAIRE_GITHUB_UNAVAILABLE")
    if flag == "1":
        return True
    if flag == "0":
        return False
    if shutil.which("gh") is None:
        return True
    if os.environ.get("GH_TOKEN") or os.environ.get("GITHUB_TOKEN"):
        return False
    try:
        completed = subprocess.run(
            ["gh", "auth", "status"],
            check=False,
            capture_output=True,
            text=True,
        )
    except OSError:
        return True
    return completed.returncode != 0


def plain(line: str) -> str:
    return ANSI.sub("", line).rstrip("\n")


def skip_line(label: str) -> str:
    return f"- {label} (skipped: {PHRASE})\n"


def rewrite_live(line: str, moved_from_passed: list[str], skipped_labels: list[str]) -> str:
    text = plain(line)
    passed_live = re.match(r"✓ (board Status/label coherence)(?:\s|$)", text)
    if passed_live:
        label = passed_live.group(1)
        if label not in moved_from_passed:
            moved_from_passed.append(label)
        if label not in skipped_labels:
            skipped_labels.append(label)
        return skip_line(label)

    skipped_live = re.match(
        r"- (board Status/label coherence|CHANGELOG Unreleased fence|sdlc exception label) \(skipped: .*\)",
        text,
    )
    if skipped_live:
        label = skipped_live.group(1)
        if label not in skipped_labels:
            skipped_labels.append(label)
        return skip_line(label)
    return line if line.endswith("\n") else line + "\n"


def rewrite_summary(
    lines: list[str],
    moved_from_passed: list[str],
    skipped_labels: list[str],
) -> list[str]:
    listed: list[str] = []
    out: list[str] = []
    in_skipped_list = False

    def flush_missing() -> None:
        for label in skipped_labels:
            if label not in listed:
                out.append(f"  - {label} ({PHRASE})\n")
                listed.append(label)

    for raw in lines:
        text = plain(raw)
        passed_count = re.match(r"passed:\s+(\d+)\s*$", text)
        if passed_count:
            count = max(0, int(passed_count.group(1)) - len(moved_from_passed))
            out.append(f"passed:  {count}\n")
            in_skipped_list = False
            continue

        skipped_count = re.match(r"skipped:\s+(\d+)\s*$", text)
        if skipped_count:
            out.append("__SKIPPED_COUNT__\n")
            in_skipped_list = True
            continue

        if in_skipped_list and text.startswith("  - "):
            label = text[4:]
            listed.append(label)
            if label in GITHUB_CHECKS:
                out.append(f"  - {label} ({PHRASE})\n")
            else:
                out.append(raw if raw.endswith("\n") else raw + "\n")
            continue

        if in_skipped_list and (
            text == ""
            or text.startswith("PREFLIGHT ")
            or text.startswith("failed:")
            or text.startswith("warn:")
        ):
            flush_missing()
            in_skipped_list = False

        out.append(raw if raw.endswith("\n") else raw + "\n")

    if in_skipped_list:
        flush_missing()

    if skipped_labels and not any(plain(line).startswith("skipped:") or line == "__SKIPPED_COUNT__\n" for line in out):
        block = ["__SKIPPED_COUNT__\n"] + [f"  - {label} ({PHRASE})\n" for label in skipped_labels]
        inserted: list[str] = []
        placed = False
        for raw in out:
            if not placed and plain(raw).startswith("PREFLIGHT "):
                inserted.extend(block)
                placed = True
            inserted.append(raw)
        if not placed:
            inserted.extend(block)
        out = inserted
        listed = list(skipped_labels)

    count = len(listed) if listed else len(skipped_labels)
    return [f"skipped: {count}\n" if line == "__SKIPPED_COUNT__\n" else line for line in out]


def architecture_not_checked() -> list[str]:
    """What drift-check.mjs could not verify; it removes the file when it verified everything."""
    marker = marker_path(ARCHITECTURE_MARKER_NAME)
    if not marker.is_file():
        return []
    return [line.strip() for line in marker.read_text(encoding="utf-8").splitlines() if line.strip()]


def insert_before_result(lines: list[str], block: list[str]) -> list[str]:
    end = next(
        (index for index, line in enumerate(lines) if re.match(r"failed:|PREFLIGHT (PASSED|FAILED)", plain(line))),
        len(lines),
    )
    return [*lines[:end], *block, *lines[end:]]


def add_architecture(lines: list[str]) -> list[str]:
    """Listed under `skipped:`; the kit prints that block only when it skipped something itself."""
    listed = [f"  - architecture: {item} (not checked)\n" for item in architecture_not_checked()]
    if not listed:
        return lines
    for index, line in enumerate(lines):
        skipped_count = re.match(r"skipped:\s+(\d+)\s*$", plain(line))
        if skipped_count:
            total = int(skipped_count.group(1)) + len(listed)
            return [*lines[:index], f"skipped: {total}\n", *listed, *lines[index + 1 :]]
    return insert_before_result(lines, [f"skipped: {len(listed)}\n", *listed])


def infra_selection_block() -> list[str]:
    path = os.environ.get(INFRA_REPORT_VAR)
    if not path:
        return []
    report = Path(path)
    if not report.is_file():
        return []
    lines = [line.strip() for line in report.read_text(encoding="utf-8").splitlines() if line.strip()]
    if not lines:
        return []
    if lines[0] == "all":
        reason = lines[1] if len(lines) > 1 else "every infrastructure test ran"
        return [f"infrastructure tests: all run ({reason})\n"]
    names = lines[1:] if lines[0] == "left-out" else lines
    if not names:
        return []
    block = [f"not affected by the change: {len(names)} infrastructure tests\n"]
    block.extend(f"{name}\n" for name in names)
    return block


def add_infra_selection(lines: list[str]) -> list[str]:
    block = infra_selection_block()
    if not block:
        return lines
    return insert_before_result(lines, block)


def main() -> int:
    moved_from_passed: list[str] = []
    skipped_labels: list[str] = []
    summary: list[str] = []
    in_summary = False
    unavailable = github_unavailable()

    for line in sys.stdin:
        if not unavailable:
            unavailable = github_unavailable()
        if not in_summary and "PREFLIGHT SUMMARY" in plain(line):
            in_summary = True
        if not unavailable:
            target = summary if in_summary else None
            if target is None:
                sys.stdout.write(line)
                sys.stdout.flush()
            else:
                summary.append(line)
            continue
        if in_summary:
            summary.append(line)
            continue
        sys.stdout.write(rewrite_live(line, moved_from_passed, skipped_labels))
        sys.stdout.flush()

    if unavailable:
        summary = rewrite_summary(summary, moved_from_passed, skipped_labels)
    sys.stdout.writelines(add_infra_selection(add_architecture(summary)))
    sys.stdout.flush()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
