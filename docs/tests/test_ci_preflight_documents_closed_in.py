#!/usr/bin/env python3
"""CI-PREFLIGHT.md explains the preparation command and the closed-in run (#2611)."""

from __future__ import annotations

import unittest
from pathlib import Path

DOC = Path(__file__).resolve().parents[2] / "docs" / "300-development" / "CI-PREFLIGHT.md"


class CiPreflightDocumentsClosedInTest(unittest.TestCase):
    def test_sections_exist_and_name_the_command(self):
        text = DOC.read_text(encoding="utf-8")
        self.assertRegex(text, r"(?im)^## .*Preparation command")
        self.assertRegex(text, r"(?im)^## .*Running closed in")
        self.assertIn("prepare-gate.sh", text)
        self.assertIn("TMPDIR", text)


if __name__ == "__main__":
    unittest.main()
