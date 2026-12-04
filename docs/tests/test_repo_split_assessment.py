#!/usr/bin/env python3
"""Mechanical promises of the four-repository split assessment.

Run with: python3 docs/tests/test_repo_split_assessment.py
"""
import re
import unittest
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
REPORT = REPO_ROOT / "docs" / "300-development" / "REPO-SPLIT-ASSESSMENT.md"


class RepoSplitAssessmentTest(unittest.TestCase):
    def text(self):
        self.assertTrue(REPORT.is_file(), "the assessment report must exist under docs/300-development")
        return REPORT.read_text(encoding="utf-8")

    def test_report_names_checker_path_invocation_and_baseline(self):
        text = self.text()
        self.assertIn("workspace/sdlc/check-broken-paths.py", text)
        self.assertIn("python3 workspace/sdlc/check-broken-paths.py", text)
        self.assertRegex(text, r"(?is)baseline output.*check-broken-paths|check-broken-paths.*baseline output")

    def test_report_covers_six_topics_for_four_repositories(self):
        text = self.text().lower()
        for heading in ("boundaries", "submodules", "paths", "documentation", "tests", "agent readiness"):
            self.assertRegex(text, rf"(?m)^#+ .*{heading}")
        for repo in ("notaire", "infrastructure", "notaire-security", "notaire-testing"):
            self.assertIn(repo, text)

    def test_report_records_the_six_baseline_commands(self):
        text = self.text()
        for command in (
            "python3 workspace/modules.py verify --all", "mvn -q test", "markdownlint",
            "cd ../infrastructure && bash verify.sh",
            "cd ../notaire-security && bash verify.sh",
            "cd ../notaire-testing && bash verify.sh",
        ):
            self.assertIn(command, text)
        self.assertIn("uninitialised", text.lower())

    def test_every_finding_has_file_line_and_one_child_intent(self):
        text = self.text()
        findings = [line for line in text.splitlines() if re.search(r"\S+\.\w+:\d+", line)]
        self.assertTrue(findings, "report must record checker and baseline findings with file:line")
        intents = r"(?:notaire|infrastructure|notaire-security|notaire-testing|cross-repo-refs|follow-up)"
        for finding in findings:
            self.assertEqual(1, len(re.findall(intents, finding, flags=re.IGNORECASE)), finding)

    def test_every_adr_names_a_child_intent_or_deferral(self):
        text = self.text()
        adrs = re.findall(r"(?ims)^#{2,3}\s+(ADR-S\d+).*?(?=^#{2,3}\s|\Z)", text)
        self.assertTrue(adrs, "report must contain report-local ADR-S decisions")
        for adr in adrs:
            section = re.search(rf"(?ims)^#{{2,3}}\s+{re.escape(adr)}.*?(?=^#{{2,3}}\s|\Z)", text).group(0)
            self.assertRegex(section, r"NT-[3-7]|Deferred:\s*.+")

    def test_skip_table_has_both_modes_per_satellite(self):
        text = self.text()
        for satellite in ("infrastructure", "notaire-security", "notaire-testing"):
            row = next((line.lower() for line in text.splitlines() if satellite in line.lower() and "|" in line), "")
            self.assertTrue(row, f"skip table row missing for {satellite}")
            self.assertRegex(row, r"\b(41|56|4)\b")
            self.assertRegex(row, r"\b(0|2)\b")


if __name__ == "__main__":
    unittest.main()
