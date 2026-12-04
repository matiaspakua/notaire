#!/usr/bin/env python3
"""Contract tests for preflight.sh submodule degradation and kit self-test invocation.

Run with: python3 workspace/tests/test_preflight_submodule_skips.py
"""
import unittest
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
PREFLIGHT = REPO_ROOT / "workspace" / "sdlc" / "preflight.sh"


class PreflightSubmoduleSkipsTest(unittest.TestCase):
    def setUp(self):
        self.text = PREFLIGHT.read_text(encoding="utf-8")

    def test_kit_self_tests_put_kit_root_on_path(self):
        self.assertIn("PYTHONPATH=framework/ai-sdlc", self.text)
        self.assertIn("run_self_tests.py local-ai/sdlc/tests framework/ai-sdlc/tests", self.text)

    def test_kit_self_tests_skip_when_submodule_uninitialised(self):
        self.assertIn('skip "kit self-tests"', self.text)
        self.assertIn("framework/ai-sdlc", self.text)

    def test_process_self_tests_do_not_discover_removed_testing_repo(self):
        process_tests = self.text.split('run "process script self-tests"', 1)[1]
        process_tests = process_tests.split("# repolens module gate", 1)[0]
        self.assertNotIn("testing/tests", process_tests)

    def test_pages_framework_suites_skip_with_reason(self):
        self.assertIn('skip "pages vitest (framework suites)"', self.text)
        self.assertIn('skip "pages build + link check"', self.text)


if __name__ == "__main__":
    unittest.main()
