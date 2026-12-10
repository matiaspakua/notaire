#!/usr/bin/env python3
"""Guards #2530: a workflow never passes a directory to ``node --test``.

Pages CI runs Node 22, where ``node --test`` takes files or globs, not a directory: ``node --test scripts/`` failed with
"Cannot find module …/scripts" on the 0.12.0 release branch. Node 26 accepts a directory, so local preflight passed.

Run with: python3 workspace/tests/test_workflows_node_test_args.py
"""
from __future__ import annotations

import re
import unittest
from pathlib import Path

WORKFLOWS = Path(__file__).resolve().parents[2] / ".github" / "workflows"


def directory_arguments(text: str) -> list[str]:
    """Arguments of ``node --test`` that name a directory (end in ``/``)."""
    found = []
    for line in text.splitlines():
        match = re.search(r"node\s+--test\s+(.*)$", line)
        if match:
            found += [arg for arg in match.group(1).split() if arg.strip("'\"").endswith("/")]
    return found


class NodeTestArgumentsTest(unittest.TestCase):
    def test_no_workflow_passes_a_directory_to_node_test(self) -> None:
        problems = [f"{path.name}: {arg}" for path in sorted(WORKFLOWS.glob("*.yml"))
                    for arg in directory_arguments(path.read_text())]
        self.assertEqual(problems, [], "node --test takes files or globs on Node 22, not a directory")

    def test_a_directory_is_reported_and_a_glob_is_not(self) -> None:
        self.assertEqual(directory_arguments("          node --test scripts/"), ["scripts/"])
        self.assertEqual(directory_arguments("          node --test 'scripts/*.test.mjs'"), [])


if __name__ == "__main__":
    unittest.main()
