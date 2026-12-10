#!/usr/bin/env python3
"""Guards #2548: the frontend image defines the same probe compose already uses."""
from __future__ import annotations

import unittest
from pathlib import Path

DOCKERFILE = Path(__file__).resolve().parents[2] / "frontend" / "Dockerfile"


class FrontendImageHealthcheckTest(unittest.TestCase):
    def test_runner_stage_probes_the_frontend_root(self):
        runner = DOCKERFILE.read_text(encoding="utf-8").split("AS runner", 1)[1]
        self.assertIn("HEALTHCHECK", runner)
        self.assertIn("http://localhost:3000/", runner)
        self.assertIn("--interval=15s", runner)
        self.assertIn("--timeout=10s", runner)
        self.assertIn("--start-period=60s", runner)
        self.assertIn("--retries=5", runner)


if __name__ == "__main__":
    unittest.main()
