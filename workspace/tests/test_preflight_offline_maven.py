#!/usr/bin/env python3
"""Closed-in Maven is offline and names the preparation command (#2611)."""

from __future__ import annotations

import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SDLC = ROOT / "workspace" / "sdlc"


class PreflightOfflineMavenTest(unittest.TestCase):
    def test_missing_plugin_names_prep_command(self):
        texts = []
        for path in sorted(SDLC.glob("*")):
            if path.suffix in {".sh", ".py"} and path.is_file():
                texts.append(path.read_text(encoding="utf-8"))
        blob = "\n".join(texts)
        self.assertTrue("prepare-gate.sh" in blob, "the gate does not name workspace/sdlc/prepare-gate.sh")
        self.assertTrue(
            " -o" in blob or "\n-o" in blob or " --offline" in blob or "MAVEN_ARGS" in blob,
            "the closed-in gate does not pass Maven -o",
        )
        prepare = SDLC / "prepare-gate.sh"
        self.assertTrue(prepare.is_file(), "workspace/sdlc/prepare-gate.sh is missing")


if __name__ == "__main__":
    unittest.main()
