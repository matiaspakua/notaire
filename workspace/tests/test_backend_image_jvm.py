"""Guards #2549: the API image keeps the heap inside a measured container budget."""

from __future__ import annotations

import unittest
from pathlib import Path

DOCKERFILE = Path(__file__).resolve().parents[2] / "backend-api" / "Dockerfile"


class BackendImageJvmTest(unittest.TestCase):
    def test_runner_caps_heap_metaspace_and_uses_serial_gc(self) -> None:
        runner = DOCKERFILE.read_text(encoding="utf-8").split("AS runner", 1)[1]
        self.assertIn("-XX:MaxRAMPercentage=30.0", runner)
        self.assertIn("-XX:MaxMetaspaceSize=192m", runner)
        self.assertIn("-XX:ReservedCodeCacheSize=64m", runner)
        self.assertIn("-Xms64m", runner)
        self.assertIn("-XX:+UseSerialGC", runner)
        self.assertNotIn("-XX:+UseG1GC", runner)


if __name__ == "__main__":
    unittest.main()
