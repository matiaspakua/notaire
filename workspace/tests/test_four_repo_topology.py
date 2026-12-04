#!/usr/bin/env python3
"""Integration tests for the four-repository topology, submodule pins, and broken-path guard.

Run with: python3 workspace/tests/test_four_repo_topology.py
"""
import json
import re
import subprocess
import unittest
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
CHECKER = REPO_ROOT / "workspace" / "sdlc" / "check-broken-paths.py"


def parse_gitmodules(root: Path) -> set[str]:
    paths: set[str] = set()
    for line in (root / ".gitmodules").read_text(encoding="utf-8").splitlines():
        match = re.match(r"^\s*path\s*=\s*(.+?)\s*$", line)
        if match:
            paths.add(match.group(1))
    return paths


def parse_gitlinks(root: Path) -> set[str]:
    result = subprocess.run(
        ["git", "-C", str(root), "ls-files", "--stage"],
        check=True,
        text=True,
        capture_output=True,
    )
    paths: set[str] = set()
    for line in result.stdout.splitlines():
        if line.startswith("160000 "):
            paths.add(line.split("\t", 1)[1])
    return paths


def parse_agents_pins_table(root: Path) -> dict[str, str]:
    pins: dict[str, str] = {}
    in_section = False
    for line in (root / "AGENTS.md").read_text(encoding="utf-8").splitlines():
        if line.startswith("## Submodules and fleet pins"):
            in_section = True
            continue
        if in_section and line.startswith("## "):
            break
        if not in_section or not line.startswith("|"):
            continue
        match = re.match(r"^\|\s*`([^`]+?)/`\s*\|[^|]+\|\s*tag `([^`]+)`\s*\|", line)
        if match:
            pins[match.group(1)] = match.group(2)
    return pins


class FourRepoTopologyTest(unittest.TestCase):
    def test_ci_preflight_uses_external_e2e_path(self):
        text = (REPO_ROOT / "docs" / "300-development" / "CI-PREFLIGHT.md").read_text(encoding="utf-8")
        self.assertIn("notaire-testing/e2e", text)
        self.assertNotIn("`testing/e2e`", text)

    def test_openspec_project_shape_matches_four_repo_layout(self):
        text = (REPO_ROOT / "docs" / "openspec" / "config.yaml").read_text(encoding="utf-8")
        for repository in ("notaire", "infrastructure", "notaire-security", "notaire-testing"):
            self.assertIn(repository, text)
        self.assertNotIn("frontend-swing", text)

    def test_notaire_has_no_missing_paths(self):
        result = subprocess.run(
            ["python3", str(CHECKER), "--json"],
            cwd=REPO_ROOT,
            text=True,
            capture_output=True,
        )
        findings = json.loads(result.stdout) if result.stdout.strip().startswith("[") else []
        missing = [f for f in findings if f.get("status") == "missing"]
        self.assertEqual([], missing, f"expected zero missing paths, got {len(missing)}: {missing[:5]}")

        gitlinks = parse_gitlinks(REPO_ROOT)
        uninitialised = {p for p in gitlinks if not (REPO_ROOT / p / ".git").exists()}
        unresolved = [f for f in findings if f.get("status") == "unresolved"]
        for finding in unresolved:
            target = finding.get("target", "")
            self.assertTrue(
                any(target == sub or target.startswith(sub + "/") for sub in uninitialised),
                f"unresolved finding outside uninitialised gitlinks: {finding}",
            )

    def test_gitmodules_gitlinks_and_pins_table_agree(self):
        gitmodules = parse_gitmodules(REPO_ROOT)
        gitlinks = parse_gitlinks(REPO_ROOT)
        pins = set(parse_agents_pins_table(REPO_ROOT).keys())
        self.assertEqual(4, len(gitlinks), f"expected 4 gitlinks, got {sorted(gitlinks)}")
        self.assertEqual(gitlinks, gitmodules)
        self.assertEqual(gitlinks, pins)

    def test_gitlink_pins_carry_documented_release_tags(self):
        pins = parse_agents_pins_table(REPO_ROOT)
        uninitialised: list[str] = []
        for path, expected_tag in sorted(pins.items()):
            sub_dir = REPO_ROOT / path
            if not (sub_dir / ".git").exists():
                uninitialised.append(path)
                continue
            tags = subprocess.run(
                ["git", "-C", str(sub_dir), "tag", "--points-at", "HEAD"],
                check=True,
                text=True,
                capture_output=True,
            ).stdout.splitlines()
            self.assertIn(expected_tag, tags, f"{path} HEAD tags {tags} missing {expected_tag}")
        if uninitialised:
            self.skipTest(f"submodule(s) not initialised: {', '.join(uninitialised)}")


if __name__ == "__main__":
    unittest.main()
