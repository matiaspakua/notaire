#!/usr/bin/env python3
"""Guards #2501: a preflight group whose content hash already passed is skipped."""

from __future__ import annotations

import importlib.util
import subprocess
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[2] / "workspace" / "sdlc" / "preflight_group_cache.py"


def load():
    spec = importlib.util.spec_from_file_location("preflight_group_cache", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class SkipRulesTest(unittest.TestCase):
    def setUp(self):
        self.mod = load()

    def test_same_hash_and_mode_is_cached(self):
        record = self.mod.remember(None, "abc", "default")
        self.assertTrue(self.mod.should_skip(record, "abc", "default"))

    def test_full_pass_covers_a_weaker_mode(self):
        record = self.mod.remember(None, "abc", "full")
        self.assertTrue(self.mod.should_skip(record, "abc", "default"))
        self.assertTrue(self.mod.should_skip(record, "abc", "fast"))

    def test_default_pass_does_not_cover_full(self):
        record = self.mod.remember(None, "abc", "default")
        self.assertFalse(self.mod.should_skip(record, "abc", "full"))

    def test_all_never_skips(self):
        record = self.mod.remember(None, "abc", "all")
        self.assertFalse(self.mod.should_skip(record, "abc", "all"))

    def test_a_different_hash_is_not_cached(self):
        record = self.mod.remember(None, "abc", "full")
        self.assertFalse(self.mod.should_skip(record, "def", "full"))

    def test_a_stronger_record_is_kept(self):
        weaker = self.mod.remember(None, "abc", "default")
        kept = self.mod.remember(weaker, "abc", "fast")
        self.assertEqual(kept["mode"], "default")


class RecordUnwritableCommonDirTest(unittest.TestCase):
    def test_record_on_unwritable_common_dir_says_pass_not_recorded(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        repo = Path(tmp.name)
        subprocess.run(["git", "init", "-q"], cwd=repo, check=True)
        subprocess.run(["git", "config", "user.email", "t@example.com"], cwd=repo, check=True)
        subprocess.run(["git", "config", "user.name", "t"], cwd=repo, check=True)
        (repo / "backend-api").mkdir()
        (repo / "backend-api" / "App.java").write_text("class A {}\n", encoding="utf-8")
        (repo / "workspace" / "sdlc").mkdir(parents=True)
        (repo / "workspace" / "sdlc" / "preflight.sh").write_text("echo ok\n", encoding="utf-8")
        subprocess.run(["git", "add", "."], cwd=repo, check=True)
        subprocess.run(["git", "commit", "-q", "-m", "init"], cwd=repo, check=True)
        git_dir = repo / ".git"
        git_dir.chmod(0o555)
        self.addCleanup(git_dir.chmod, 0o755)
        result = subprocess.run(
            [
                "python3",
                str(SCRIPT),
                "record",
                "--mode",
                "default",
                "--groups",
                "backend",
                "--repo",
                str(repo),
            ],
            capture_output=True,
            text=True,
            timeout=20,
        )
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertIn("pass not recorded", (result.stdout + result.stderr).lower())


class DigestTest(unittest.TestCase):
    def setUp(self):
        self.mod = load()
        self.tmp = tempfile.TemporaryDirectory()
        self.repo = Path(self.tmp.name)
        subprocess.run(["git", "init", "-q"], cwd=self.repo, check=True)
        subprocess.run(["git", "config", "user.email", "t@example.com"], cwd=self.repo, check=True)
        subprocess.run(["git", "config", "user.name", "t"], cwd=self.repo, check=True)
        (self.repo / "backend-api").mkdir()
        (self.repo / "backend-api" / "App.java").write_text("class A {}\n", encoding="utf-8")
        (self.repo / "gate.sh").write_text("echo ok\n", encoding="utf-8")
        subprocess.run(["git", "add", "."], cwd=self.repo, check=True)
        subprocess.run(["git", "commit", "-q", "-m", "init"], cwd=self.repo, check=True)

    def tearDown(self):
        self.tmp.cleanup()

    def test_changing_a_group_file_changes_the_digest(self):
        first = self.mod.digest(self.repo, ("backend-api/",), ("gate.sh",))
        (self.repo / "backend-api" / "App.java").write_text("class B {}\n", encoding="utf-8")
        subprocess.run(["git", "add", "backend-api/App.java"], cwd=self.repo, check=True)
        subprocess.run(["git", "commit", "-q", "-m", "edit"], cwd=self.repo, check=True)
        second = self.mod.digest(self.repo, ("backend-api/",), ("gate.sh",))
        self.assertNotEqual(first, second)

    def test_changing_a_gate_script_changes_the_digest(self):
        first = self.mod.digest(self.repo, ("backend-api/",), ("gate.sh",))
        (self.repo / "gate.sh").write_text("echo changed\n", encoding="utf-8")
        subprocess.run(["git", "add", "gate.sh"], cwd=self.repo, check=True)
        subprocess.run(["git", "commit", "-q", "-m", "gate"], cwd=self.repo, check=True)
        second = self.mod.digest(self.repo, ("backend-api/",), ("gate.sh",))
        self.assertNotEqual(first, second)


if __name__ == "__main__":
    unittest.main()
