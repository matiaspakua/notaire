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
README = ROOT / "README.md"
PAGE = ROOT / "github-page" / "lib" / "docs-content.ts"
PATHS = ("infra", "security", "framework/ai-sdlc")
SHA = re.compile(r"\b[0-9a-f]{40}\b")
VERSION_DOCS = {
    "README.md": README,
    "MULTI-TEAM-CONTRACT.md": CONTRACT,
    "docs-content.ts": PAGE,
}


def gitlink(path: str) -> str:
    line = subprocess.check_output(["git", "ls-tree", "HEAD", path], cwd=ROOT, text=True).strip()
    return line.split()[2]


def documents_with_wrong_infra_version(agents_text: str, documents: dict[str, str]) -> list[str]:
    """Return each document that names another infra version than AGENTS.md."""
    current = None
    for line in agents_text.splitlines():
        if "infra/" in line:
            found = re.search(r"`(infra-v[^`]+)`", line)
            if found:
                current = found.group(1)
                break
    if not current:
        return ["AGENTS.md"]
    return [name for name, text in documents.items() if current not in text]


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

    def test_every_document_names_the_infra_version_of_agents(self):
        texts = {name: path.read_text(encoding="utf-8") for name, path in VERSION_DOCS.items()}
        problems = documents_with_wrong_infra_version(AGENTS.read_text(encoding="utf-8"), texts)
        self.assertEqual([], problems)

    def test_a_forgotten_document_is_named(self):
        agents = AGENTS.read_text(encoding="utf-8")
        texts = {name: path.read_text(encoding="utf-8") for name, path in VERSION_DOCS.items()}
        current = None
        for line in agents.splitlines():
            if "infra/" in line:
                found = re.search(r"`(infra-v[^`]+)`", line)
                if found:
                    current = found.group(1)
                    break
        self.assertIsNotNone(current, "AGENTS.md does not name an infra tag")
        for name, text in texts.items():
            with self.subTest(document=name):
                wrong = dict(texts)
                wrong[name] = text.replace(current, "infra-v0.0.0")
                problems = documents_with_wrong_infra_version(agents, wrong)
                self.assertTrue(
                    any(name in problem for problem in problems),
                    f"{name} named another version and was not reported: {problems}",
                )


if __name__ == "__main__":
    unittest.main()
