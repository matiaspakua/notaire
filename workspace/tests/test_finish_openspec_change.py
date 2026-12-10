#!/usr/bin/env python3
"""Guards #2503: one command archives a change and refuses a dangling link to it."""

from __future__ import annotations

import importlib.util
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[2] / "workspace" / "sdlc" / "finish_openspec_change.py"


def load():
    spec = importlib.util.spec_from_file_location("finish_openspec_change", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def write(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


class FinishChangeTest(unittest.TestCase):
    def setUp(self):
        self.mod = load()

    def test_a_link_to_the_active_folder_fails_after_archive_and_does_not_commit(self):
        import tempfile

        with tempfile.TemporaryDirectory() as raw:
            root = Path(raw)
            write(root / "docs/openspec/changes/my-change/proposal.md", "# change\n")
            write(
                root / "docs/200-architecture/202-ADR/ADR-033.md",
                "[change](../../openspec/changes/my-change/proposal.md)\n",
            )
            calls = []

            def run(cmd, cwd):
                calls.append(list(cmd))
                if cmd[:2] == ["openspec", "archive"]:
                    src = root / "docs/openspec/changes/my-change"
                    dest = root / "docs/openspec/changes/archive/2026-12-10-my-change"
                    dest.parent.mkdir(parents=True, exist_ok=True)
                    src.rename(dest)
                if cmd[:3] == ["git", "diff", "--cached"]:
                    return 1
                return 0

            code = self.mod.finish(root, "my-change", issue=2503, test="test_finish", run=run)
            self.assertEqual(1, code)
            self.assertTrue(any(cmd[:2] == ["openspec", "validate"] for cmd in calls))
            self.assertTrue(any(cmd[:2] == ["openspec", "archive"] for cmd in calls))
            self.assertFalse(any(cmd[:2] == ["git", "commit"] for cmd in calls))

    def test_a_resolved_archive_link_is_committed_with_closes(self):
        import tempfile

        with tempfile.TemporaryDirectory() as raw:
            root = Path(raw)
            write(
                root / "docs/openspec/changes/archive/2026-12-10-my-change/proposal.md",
                "# change\n",
            )
            write(
                root / "docs/200-architecture/202-ADR/ADR-033.md",
                "[change](../../openspec/changes/archive/2026-12-10-my-change/proposal.md)\n",
            )
            calls = []

            def run(cmd, cwd):
                calls.append((list(cmd), cwd))
                if cmd[:3] == ["git", "diff", "--cached"]:
                    return 1
                return 0

            code = self.mod.finish(root, "my-change", issue=2503, test="test_finish", run=run)
            self.assertEqual(0, code)
            commits = [cmd for cmd, _cwd in calls if cmd[:2] == ["git", "commit"]]
            self.assertEqual(1, len(commits))
            self.assertIn("Closes #2503", commits[0][3])
            self.assertIn("test_finish", commits[0][3])
            self.assertTrue(any("--fix" in cmd for cmd, _cwd in calls))
            self.assertFalse(any(cmd[:2] == ["openspec", "archive"] for cmd, _cwd in calls))

    def test_a_missing_change_does_not_archive(self):
        import tempfile

        with tempfile.TemporaryDirectory() as raw:
            calls = []
            code = self.mod.finish(Path(raw), "my-change", issue=2503, run=lambda cmd, cwd: calls.append(cmd) or 0)
            self.assertEqual(2, code)
            self.assertEqual([], calls)


if __name__ == "__main__":
    unittest.main()
