#!/usr/bin/env python3
"""The change adds no suppression, allowlist, disabled test or lower coverage floor (#2611)."""

from __future__ import annotations

import re
import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
IGNORE_FILES = (".trivyignore", ".gitleaksignore")
DISABLED = re.compile(r"@Disabled\b")
EXCLUDED = re.compile(r"excludedGroups")
MINIMUM = re.compile(r"<minimum>([^<]+)</minimum>")
NOSEMGREP = re.compile(r"nosemgrep")
CODE_SUFFIXES = {".java", ".xml", ".yml", ".yaml", ".properties", ".sh", ".py", ".gradle"}
THIS_TEST = "workspace/tests/test_no_new_suppressions.py"


def _git(*args: str) -> str:
    return subprocess.check_output(["git", "-C", str(ROOT), *args], text=True)


def _merge_base() -> str:
    for ref in ("origin/main", "main"):
        try:
            return _git("merge-base", "HEAD", ref).strip()
        except subprocess.CalledProcessError:
            continue
    return "HEAD"


def _is_code(path: str) -> bool:
    if path == THIS_TEST or path.endswith(".md"):
        return False
    return Path(path).suffix in CODE_SUFFIXES


def _changed_files(base: str) -> list[str]:
    names = set(_git("diff", "--name-only", base).splitlines())
    names.update(_git("diff", "--name-only", f"{base}...HEAD").splitlines())
    names.update(_git("ls-files", "--others", "--exclude-standard").splitlines())
    return sorted(name for name in names if name)


def _added_lines(base: str) -> list[tuple[str, str]]:
    chunks = [_git("diff", base), _git("diff", f"{base}...HEAD")]
    added: list[tuple[str, str]] = []
    current = ""
    for diff in chunks:
        for line in diff.splitlines():
            if line.startswith("+++ b/"):
                current = line[6:]
                continue
            if line.startswith("+") and not line.startswith("+++"):
                added.append((current, line[1:]))
    for relative in _git("ls-files", "--others", "--exclude-standard").splitlines():
        path = ROOT / relative
        if path.is_file() and _is_code(relative):
            for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
                added.append((relative, line))
    return added


class NoNewSuppressionsTest(unittest.TestCase):
    def test_diff_adds_no_suppression_or_lower_floor(self):
        base = _merge_base()
        for relative in _changed_files(base):
            name = Path(relative).name
            self.assertNotIn(
                name,
                IGNORE_FILES,
                f"{relative} is a new ignore file",
            )
        for relative, line in _added_lines(base):
            if not _is_code(relative):
                continue
            self.assertIsNone(NOSEMGREP.search(line), f"{relative}: {line}")
            self.assertIsNone(DISABLED.search(line), f"{relative}: {line}")
            if relative.endswith("pom.xml"):
                self.assertIsNone(EXCLUDED.search(line), f"{relative}: {line}")
        for relative in IGNORE_FILES:
            path = ROOT / relative
            if path.is_file():
                before = ""
                try:
                    before = _git("show", f"{base}:{relative}")
                except subprocess.CalledProcessError:
                    before = ""
                after = path.read_text(encoding="utf-8")
                self.assertEqual(before, after, f"{relative} gained an allowlist entry")
        pom = (ROOT / "backend-api" / "pom.xml").read_text(encoding="utf-8")
        try:
            old_pom = _git("show", f"{base}:backend-api/pom.xml")
        except subprocess.CalledProcessError:
            old_pom = pom
        old_min = MINIMUM.findall(old_pom)
        new_min = MINIMUM.findall(pom)
        self.assertEqual(old_min, new_min, "JaCoCo <minimum> changed")
        self.assertNotIn("@Disabled", pom)


if __name__ == "__main__":
    unittest.main()
