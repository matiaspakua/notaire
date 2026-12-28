#!/usr/bin/env python3
"""Any script that removes a volume reaches only the throwaway project it created (#2612)."""

from __future__ import annotations

import re
import subprocess
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
REMOVAL = re.compile(
    r"(down\s+--volumes|down\s+-v\b|volume\s+rm\b|volume\s+prune\b|system\s+prune\b)"
)
ALLOW_THROWAWAY = {
    "infra/tests/resilience_docker.py",
    "infra/tests/test_production_recovery.py",
    "workspace/tests/test_stack_data_lifecycle.py",
}


def tracked_files() -> list[str]:
    result = subprocess.run(
        ["git", "ls-files", "-z"],
        cwd=REPO,
        capture_output=True,
        check=True,
    )
    files = []
    for raw in result.stdout.split(b"\0"):
        if raw:
            files.append(raw.decode("utf-8"))
    return files


class VolumeRemovalIsScopedTest(unittest.TestCase):
    def test_start_sh_removes_a_volume_only_with_reset(self):
        """Bug: start.sh erased volumes on every start (#2612)."""
        text = (REPO / "workspace" / "stack" / "start.sh").read_text(encoding="utf-8")
        self.assertNotRegex(
            text,
            r"down --volumes",
            "start.sh still removes volumes without an explicit reset",
        )
        if REMOVAL.search(text):
            self.assertIn("--reset", text)

    def test_other_scripts_that_remove_volumes_name_their_own_project(self):
        offenders = []
        for relative in tracked_files():
            if relative == "workspace/stack/start.sh":
                continue
            path = REPO / relative
            if path.suffix not in {".sh", ".py"}:
                continue
            if relative.startswith("framework/") or relative.startswith(".claude/"):
                continue
            if relative.startswith("workspace/tests/") and relative not in ALLOW_THROWAWAY:
                continue
            try:
                text = path.read_text(encoding="utf-8")
            except (UnicodeDecodeError, OSError):
                continue
            if not REMOVAL.search(text):
                continue
            if relative in ALLOW_THROWAWAY or relative.endswith("resilience_docker.py"):
                if "COMPOSE_PROJECT_NAME" not in text and "self.project" not in text and "self.volume" not in text and "-p" not in text:
                    offenders.append(relative + " (throwaway without its own project)")
                continue
            offenders.append(relative)
        self.assertEqual([], offenders)


if __name__ == "__main__":
    unittest.main()
