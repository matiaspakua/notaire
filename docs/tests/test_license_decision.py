#!/usr/bin/env python3
"""Guards ADR-034 / #1226: the README does not claim an MIT license that the tree does not grant.

The license section already says the project is proprietary. The badge used to link a missing LICENSE
and say MIT. Run with: python3 docs/tests/test_license_decision.py
"""
from __future__ import annotations

import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
README = ROOT / "README.md"


class LicenseDecisionTest(unittest.TestCase):
    def test_readme_matches_the_proprietary_decision(self):
        text = README.read_text(encoding="utf-8")
        self.assertIn("proyecto propietario", text)
        self.assertNotIn("License-MIT", text)
        self.assertNotIn("](LICENSE)", text)
        self.assertFalse((ROOT / "LICENSE").exists())


if __name__ == "__main__":
    unittest.main()
