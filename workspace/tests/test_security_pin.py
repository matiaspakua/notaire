"""The security submodule pin matches the published tag (#2547)."""

from __future__ import annotations

import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PIN = "f586a6dacb92eb28eca848e159807b7e54eb2191"
TAG = "security-v1.0.4"


class SecurityPinTest(unittest.TestCase):
    def test_docs_and_gitlink_name_security_v1_0_4(self) -> None:
        for relative in ("AGENTS.md", "README.md", "docs/300-development/MULTI-TEAM-CONTRACT.md"):
            text = (ROOT / relative).read_text(encoding="utf-8")
            self.assertIn(TAG, text, relative)
            self.assertNotIn("security-v1.0.3", text, relative)
        agents = (ROOT / "AGENTS.md").read_text(encoding="utf-8")
        self.assertIn(PIN, agents)
        recorded = subprocess.check_output(["git", "ls-files", "-s", "security"], cwd=ROOT, text=True)
        self.assertIn(PIN, recorded)


if __name__ == "__main__":
    unittest.main()
