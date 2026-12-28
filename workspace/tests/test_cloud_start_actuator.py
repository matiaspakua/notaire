#!/usr/bin/env python3
"""Guards #2532. Cloud boot must mint actuator credentials before the API container starts.

The Cursor Cloud entrypoint (.cursor/start.sh) used to copy .env.example and
start Compose immediately. infra/scripts/start-infra.sh then replaced the
change-me placeholder, so Prometheus scraped with a password the running API
did not have (HTTP 401 on /actuator/prometheus). workspace/stack/start.sh
already calls the helper first.
"""

from __future__ import annotations

import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
CLOUD_START = REPO_ROOT / ".cursor" / "start.sh"


class CloudStartActuatorTest(unittest.TestCase):
    def setUp(self):
        self.text = CLOUD_START.read_text(encoding="utf-8")

    def test_ensures_actuator_credentials_before_compose_up(self):
        ensure = self.text.index("ensure-actuator-credentials.sh")
        compose = self.text.index("docker compose --env-file .env up")
        self.assertLess(ensure, compose)

    def test_ensures_mfa_key_before_compose_up(self):
        ensure = self.text.index("ensure-mfa-encryption-key.sh")
        compose = self.text.index("docker compose --env-file .env up")
        self.assertLess(ensure, compose)

    def test_readme_points_playwright_at_the_testing_repository(self):
        readme = (REPO_ROOT / "frontend" / "README.md").read_text(encoding="utf-8")
        self.assertNotIn("../testing/e2e", readme)
        self.assertIn("notaire-testing", readme)

    def test_cloud_start_keeps_existing_data_and_says_so(self):
        self.assertNotIn("down --volumes", self.text)
        self.assertNotIn("down -v", self.text)
        self.assertIn("installation.sh", self.text)
        self.assertTrue("kept" in self.text.lower() or "created" in self.text.lower())

    def test_cloud_start_refuses_production_and_names_the_production_command(self):
        self.assertIn("docker-compose.prod.yml", self.text)
        self.assertIn("docker compose -f docker-compose.prod.yml --env-file .env up -d --build", self.text)


if __name__ == "__main__":
    unittest.main()
