#!/usr/bin/env python3
"""Guards #2550: start.sh must not treat a compose health flap as the final result.

`docker compose up -d` returns 1 when the frontend's depends_on sees the API
unhealthy before Flyway finishes. The script has `set -e`, so that exit used
to skip the actuator wait even when `restart: unless-stopped` later recovered
the API and left the frontend uncreated.
"""
from __future__ import annotations

import re
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
START = REPO / "workspace" / "stack" / "start.sh"
COMPOSE = REPO / "docker-compose.yml"


def script_wait_seconds(text: str) -> int:
    match = re.search(
        r"for i in \{1\.\.(\d+)\}; do\n\s+if curl -sf http://localhost:\$BACKEND_PORT/actuator/health",
        text,
    )
    assert match, "backend actuator wait loop not found"
    iterations = int(match.group(1))
    sleep = re.search(
        r"Waiting for Backend API[\s\S]{0,80}?sleep (\d+)",
        text,
    )
    assert sleep, "backend wait sleep not found"
    return iterations * int(sleep.group(1))


def backend_start_period(text: str) -> int:
    marker = text.index("health/liveness")
    match = re.search(r"start_period:\s*(\d+)s", text[marker:marker + 400])
    assert match, "backend liveness probe has no start_period"
    return int(match.group(1))


class StartShHealthWaitTest(unittest.TestCase):
    def test_compose_up_failure_still_reaches_the_actuator_wait(self):
        text = START.read_text(encoding="utf-8")
        up = text.index("up -d --build")
        captured = text.index("compose_rc=$?", up)
        wait = text.index("/actuator/health", captured)
        self.assertLess(captured, wait)
        self.assertIn("compose up exited", text[up:wait])

    def test_frontend_is_started_after_the_api_is_up(self):
        text = START.read_text(encoding="utf-8")
        ready = text.index("Backend API is ready")
        self.assertIn("up -d frontend", text[ready:])

    def test_backend_start_period_covers_the_script_wait(self):
        script = START.read_text(encoding="utf-8")
        compose = COMPOSE.read_text(encoding="utf-8")
        self.assertGreaterEqual(backend_start_period(compose), script_wait_seconds(script))


if __name__ == "__main__":
    unittest.main()
