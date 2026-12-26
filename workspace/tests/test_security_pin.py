"""The security submodule pin is the one the documents name (#2547, #2611)."""

from __future__ import annotations

import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PIN = "cb037de15540dadc26373e4dce15d70787b2f136"
TAG = "security-v1.0.5"


class SecurityPinTest(unittest.TestCase):
    def test_docs_and_gitlink_name_the_pinned_security_version(self) -> None:
        for relative in ("AGENTS.md", "README.md", "docs/300-development/MULTI-TEAM-CONTRACT.md"):
            text = (ROOT / relative).read_text(encoding="utf-8")
            self.assertIn(TAG, text, relative)
            self.assertNotIn("security-v1.0.4", text, relative)
        agents = (ROOT / "AGENTS.md").read_text(encoding="utf-8")
        self.assertIn(PIN, agents)
        recorded = subprocess.check_output(["git", "ls-files", "-s", "security"], cwd=ROOT, text=True)
        self.assertIn(PIN, recorded)


if __name__ == "__main__":
    unittest.main()
