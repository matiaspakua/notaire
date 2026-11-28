#!/usr/bin/env python3
"""The English-content E2E checks skip when the QA satellite is not checked out."""

from __future__ import annotations

import os
import unittest
from pathlib import Path

from e2e_support import e2e_tests_dir, skip_without_e2e

REPO = Path(__file__).resolve().parents[2]


class E2eSupportTest(unittest.TestCase):
    def test_resolution_order_and_skip_when_absent(self) -> None:
        env = os.environ.get("NOTAIRE_TESTING_ROOT", "").strip()
        satellite = Path(env).expanduser() / "e2e" / "tests" if env else None
        local = REPO / "testing" / "e2e" / "tests"
        if satellite is not None and satellite.is_dir():
            self.assertEqual(satellite, e2e_tests_dir())
            self.assertEqual(satellite, skip_without_e2e())
            return
        self.assertEqual(local, e2e_tests_dir())
        if local.is_dir():
            self.assertEqual(local, skip_without_e2e())
            return
        with self.assertRaises(unittest.SkipTest):
            skip_without_e2e()


if __name__ == "__main__":
    unittest.main()
