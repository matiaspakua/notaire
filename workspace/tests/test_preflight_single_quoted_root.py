#!/usr/bin/env python3
"""Guards #2523: a single-quoted ``bash -c '…'`` body in preflight.sh sees only exported variables.

``TESTING_ROOT`` is a shell variable of preflight.sh; only ``NOTAIRE_TESTING_ROOT`` is exported. The playwright e2e and
database v&v bodies used ``$TESTING_ROOT`` inside single quotes, so it was empty there: ``cd "/e2e"`` and
``/scripts/run.sh``, and both suites failed at ``preflight.sh --all`` before running a test.

Run with: python3 workspace/tests/test_preflight_single_quoted_root.py
"""
from __future__ import annotations

import re
import unittest
from pathlib import Path

PREFLIGHT = Path(__file__).resolve().parents[2] / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh"
EXPORTED = re.compile(r"^\s*export\s+([A-Za-z_][A-Za-z0-9_]*)", re.M)


def single_quoted_bodies(text: str) -> list[str]:
    """The body of every ``bash -c '…'`` (single-quoted: expanded by the child shell, not by preflight.sh)."""
    return re.findall(r"bash -c '(.*?)'", text, re.S)


def unexported_uses(text: str) -> list[str]:
    """``$NAME`` used in a single-quoted body when NAME is assigned in the script but never exported."""
    exported = set(EXPORTED.findall(text))
    assigned = set(re.findall(r"^\s*([A-Z][A-Z0-9_]*)=", text, re.M))
    found = []
    for body in single_quoted_bodies(text):
        for name in re.findall(r"\$\{?([A-Z][A-Z0-9_]*)", body):
            if name in assigned and name not in exported:
                found.append(name)
    return sorted(set(found))


class SingleQuotedRootTest(unittest.TestCase):
    def test_preflight_uses_only_exported_variables_in_single_quoted_bodies(self):
        self.assertEqual([], found := unexported_uses(PREFLIGHT.read_text(encoding="utf-8")), found)

    def test_the_testing_root_of_2523_is_caught(self):
        script = 'TESTING_ROOT=/x\nexport NOTAIRE_TESTING_ROOT="$TESTING_ROOT"\nrun "db" bash -c \'"$TESTING_ROOT/scripts/run.sh" database\'\n'
        self.assertEqual(["TESTING_ROOT"], unexported_uses(script))


if __name__ == "__main__":
    unittest.main()
