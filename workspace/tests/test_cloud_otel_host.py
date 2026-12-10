#!/usr/bin/env python3
"""Guards #2544: host networking cannot resolve the bridge OTEL hostname."""
from __future__ import annotations

import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CLOUD = (ROOT / "docker-compose.cloud.yml").read_text(encoding="utf-8")
BRIDGE = (ROOT / "docker-compose.yml").read_text(encoding="utf-8")
METRICS = "http://127.0.0.1:4318/v1/metrics"
TRACES = "http://127.0.0.1:4318/v1/traces"


class CloudOtelHostTest(unittest.TestCase):
    def test_cloud_override_points_otlp_at_localhost(self):
        self.assertIn(f"OTEL_METRICS_URL: {METRICS}", CLOUD)
        self.assertIn(f"OTEL_TRACES_URL: {TRACES}", CLOUD)
        self.assertIn(f"OTEL_EXPORTER_OTLP_TRACES_ENDPOINT: {TRACES}", CLOUD)
        self.assertNotIn("devsecops-otel-collector", CLOUD)

    def test_bridge_compose_keeps_the_collector_dns_name(self):
        self.assertIn("devsecops-otel-collector:4318/v1/metrics", BRIDGE)
        self.assertIn("devsecops-otel-collector:4318/v1/traces", BRIDGE)


if __name__ == "__main__":
    unittest.main()
