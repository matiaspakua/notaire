#!/usr/bin/env python3
"""A GitHub-needing check is listed as not checked, never as passed (#2611)."""

from __future__ import annotations

import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RUNNER = ROOT / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh"
SHIM = ROOT / "workspace" / "sdlc" / "preflight.sh"
PHRASE = "not checked (GitHub not reachable)"
GITHUB_CHECKS = (
    "CHANGELOG Unreleased fence",
    "sdlc exception label",
    "board Status/label coherence",
)


class PreflightGithubChecksTest(unittest.TestCase):
    def test_github_check_is_skipped_not_passed_without_gh(self):
        runner = RUNNER.read_text(encoding="utf-8")
        shim = SHIM.read_text(encoding="utf-8")
        sdlc = "\n".join(
            path.read_text(encoding="utf-8")
            for path in sorted((ROOT / "workspace" / "sdlc").glob("*"))
            if path.suffix in {".sh", ".py"} and path.is_file()
        )
        self.assertTrue(PHRASE in shim + sdlc, "closed-in GitHub checks are not listed as not checked")
        self.assertIn('SKIPPED+=("$1")', runner)
        self.assertNotIn('PASSED+=("$1")', runner.split("skip()")[1].split("fail()")[0])
        for label in GITHUB_CHECKS:
            self.assertIn(label, runner)
        skip_reasons = re.findall(r'skip\s+"([^"]+)"\s+"([^"]+)"', runner)
        self.assertTrue(skip_reasons, "the runner prints no skip reasons")
        for label, reason in skip_reasons:
            self.assertNotEqual("passed", reason.lower())
            if "gh" in reason.lower() or "github" in reason.lower() or "PR" in reason:
                self.assertTrue(
                    PHRASE in reason or PHRASE in shim + sdlc,
                    f"{label} skip reason {reason!r} can be counted without saying it was not checked",
                )

    def test_skipped_check_is_never_in_passed(self):
        runner = RUNNER.read_text(encoding="utf-8")
        skip_body = runner.split("skip()")[1].split("fail()")[0]
        self.assertIn("SKIPPED+=", skip_body)
        self.assertNotIn("PASSED+=", skip_body)
        passed_body = runner.split("pass()")[1].split("warn()")[0]
        self.assertIn("PASSED+=", passed_body)
        self.assertNotIn("SKIPPED+=", passed_body)


if __name__ == "__main__":
    unittest.main()
