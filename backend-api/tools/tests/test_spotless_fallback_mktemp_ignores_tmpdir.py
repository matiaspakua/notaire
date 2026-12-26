#!/usr/bin/env python3
"""spotless-fallback.sh bare mktemp ignores TMPDIR (#2611)."""

from __future__ import annotations

import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[1] / "spotless-fallback.sh"


class SpotlessFallbackMktempTest(unittest.TestCase):
    def test_spotless_fallback_mktemp_ignores_tmpdir(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("mktemp", text)
        for number, line in enumerate(text.splitlines(), start=1):
            if "mktemp" in line and not line.strip().startswith("#"):
                self.assertRegex(
                    line,
                    r"\$\{TMPDIR:-/tmp\}",
                    f"spotless-fallback.sh:{number} mktemp ignores TMPDIR: {line.strip()}",
                )


if __name__ == "__main__":
    unittest.main()
