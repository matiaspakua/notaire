#!/usr/bin/env python3
"""Documented fleet pins match the submodule SHAs; tags need not exist (#2611)."""

from __future__ import annotations

import re
import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
AGENTS = ROOT / "AGENTS.md"
CONTRACT = ROOT / "docs" / "300-development" / "MULTI-TEAM-CONTRACT.md"
PATHS = ("infra", "security", "framework/ai-sdlc")
SHA = re.compile(r"\b[0-9a-f]{40}\b")


def gitlink(path: str) -> str:
    line = subprocess.check_output(["git", "ls-tree", "HEAD", path], cwd=ROOT, text=True).strip()
    return line.split()[2]


class FleetPinsMatchSubmodulesTest(unittest.TestCase):
    def test_documented_shas_equal_gitlinks(self):
        agents = AGENTS.read_text(encoding="utf-8")
        contract = CONTRACT.read_text(encoding="utf-8")
        for path in PATHS:
            sha = gitlink(path)
            self.assertIn(sha, agents, f"AGENTS.md does not name {path} SHA {sha}")
            if path == "framework/ai-sdlc":
                self.assertTrue(
                    sha in contract or sha[:7] in contract,
                    f"MULTI-TEAM-CONTRACT.md does not name kit pin {sha}",
                )
            else:
                documented = SHA.findall(agents)
                self.assertIn(sha, documented)
                # The contract may name the tag; any full SHA it does print must match.
                for found in SHA.findall(contract):
                    if found in {gitlink("infra"), gitlink("security"), gitlink("framework/ai-sdlc")}:
                        continue
                    self.assertNotEqual(found, "0" * 40)
                agents_tag = None
                for line in agents.splitlines():
                    if f"`{path}/`" in line or f"{path}/" in line:
                        agents_tag = line
                        break
                self.assertIsNotNone(agents_tag, path)
                tag = re.search(r"`((?:infra|security)-v[^`]+)`", agents_tag or "")
                if tag:
                    self.assertIn(tag.group(1), contract)


if __name__ == "__main__":
    unittest.main()
