#!/usr/bin/env python3
"""Bug: the production reverse-proxy health check calls localhost (#2612).

Alpine wget tries localhost as ::1 first and no other address. The proxy's
nginx listens on IPv4 only, so the container stays unhealthy and
`up -d --wait` never returns. The check must call 127.0.0.1.
"""

from __future__ import annotations

import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
COMPOSE = REPO / "docker-compose.prod.yml"


def reverse_proxy_block(text: str) -> str:
    lines = text.splitlines()
    start = None
    for index, line in enumerate(lines):
        if line == "  reverse-proxy:":
            start = index
            break
    if start is None:
        raise AssertionError("docker-compose.prod.yml has no reverse-proxy service")
    collected = [lines[start]]
    for line in lines[start + 1 :]:
        if line and not line.startswith(" ") and not line.startswith("\t"):
            break
        if line.startswith("  ") and not line.startswith("    ") and line.endswith(":"):
            break
        collected.append(line)
    return "\n".join(collected)


class ProdReverseProxyHealthcheckTest(unittest.TestCase):
    def test_prod_reverse_proxy_healthcheck_calls_localhost(self):
        """Bug: the production reverse-proxy health check calls localhost (#2612)."""
        block = reverse_proxy_block(COMPOSE.read_text(encoding="utf-8"))
        self.assertIn("healthcheck:", block, block)
        check = block.split("healthcheck:", 1)[1]
        self.assertIn("http://127.0.0.1:80/", check, check)
        self.assertNotIn("localhost", check, check)


if __name__ == "__main__":
    unittest.main()
