#!/usr/bin/env python3
"""Guards #2502 (CU76): the process self-tests run one file per process, in parallel, with the same results.

Run with: python3 workspace/tests/test_run_self_tests.py
"""
from __future__ import annotations

import json
import os
import shutil
import subprocess
import sys
import tempfile
import time
import unittest
from pathlib import Path

RUNNER = Path(__file__).resolve().parents[2] / "workspace" / "sdlc" / "run_self_tests.py"
SLOW = "import time, unittest\n\nclass T(unittest.TestCase):\n    def test_slow(self):\n        time.sleep(1)\n"
PASS = "import unittest\n\nclass T(unittest.TestCase):\n    def test_ok(self):\n        self.assertTrue(True)\n"
FAIL = "import unittest\n\nclass T(unittest.TestCase):\n    def test_broken(self):\n        self.assertEqual(1, 2)\n"


class RunSelfTestsTest(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="selftests-"))
        self.addCleanup(shutil.rmtree, self.root, ignore_errors=True)

    def suite(self, name: str, files: dict[str, str]) -> Path:
        folder = self.root / name
        folder.mkdir()
        for file, body in files.items():
            (folder / file).write_text(body, encoding="utf-8")
        return folder

    def run_runner(self, *dirs: Path):
        return subprocess.run([sys.executable, str(RUNNER), *map(str, dirs)], capture_output=True, text=True)

    def test_a_failing_file_fails_the_run_and_is_named(self):
        folder = self.suite("t", {"test_ok.py": PASS, "test_broken.py": FAIL})
        result = self.run_runner(folder)
        self.assertEqual(1, result.returncode, result.stdout + result.stderr)
        self.assertIn("test_broken.py", result.stdout)
        self.assertIn("AssertionError", result.stdout)
        self.assertNotIn("test_ok.py ---", result.stdout)

    def test_passing_files_run_concurrently(self):
        folder = self.suite("t", {f"test_slow{i}.py": SLOW for i in range(4)})
        start = time.monotonic()
        result = self.run_runner(folder)
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertLess(time.monotonic() - start, 3.5, "four 1-second files must not run one after the other")
        self.assertIn("4 files", result.stdout)

    def test_several_directories_are_collected(self):
        result = self.run_runner(self.suite("a", {"test_a.py": PASS}), self.suite("b", {"test_b.py": PASS}))
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertIn("2 files", result.stdout)

    def test_only_infrastructure_tests_are_ever_left_out(self):
        repo = Path(tempfile.mkdtemp(prefix="selftests-infra-", dir=os.environ.get("TMPDIR") or None))
        self.addCleanup(shutil.rmtree, repo, ignore_errors=True)
        env = {key: value for key, value in os.environ.items() if not key.startswith("GIT_")}
        env["GIT_CONFIG_NOSYSTEM"] = "1"
        env["GIT_CONFIG_GLOBAL"] = "/dev/null"
        subprocess.run(["git", "init", "-b", "main"], cwd=repo, env=env, check=True, capture_output=True)
        subprocess.run(["git", "config", "user.email", "t@example.invalid"], cwd=repo, env=env, check=True)
        subprocess.run(["git", "config", "user.name", "T"], cwd=repo, env=env, check=True)
        (repo / "docker-compose.yml").write_text("services: {}\n", encoding="utf-8")
        (repo / "docker-compose.prod.yml").write_text("services: {}\n", encoding="utf-8")
        workspace = repo / "workspace" / "tests"
        workspace.mkdir(parents=True)
        (workspace / "test_workspace.py").write_text(PASS, encoding="utf-8")
        infra = repo / "infra" / "tests"
        infra.mkdir(parents=True)
        (repo / "infra" / ".gitignore").write_text("__pycache__/\n", encoding="utf-8")
        (infra / "test_infra_standalone.py").write_text(PASS, encoding="utf-8")
        (infra / "test_resilience_copies.py").write_text(PASS, encoding="utf-8")
        sdlc = repo / "workspace" / "sdlc"
        sdlc.mkdir(parents=True, exist_ok=True)
        src = Path(__file__).resolve().parents[2] / "workspace" / "sdlc"
        for name in ("infra_selection.py", "infra_reads_guard.py"):
            shutil.copy2(src / name, sdlc / name)
        (sdlc / "infra_test_inputs.json").write_text(
            json.dumps({"test_infra_standalone.py": "tracked-list", "test_resilience_copies.py": []}) + "\n",
            encoding="utf-8",
        )
        (repo / "frontend").mkdir()
        (repo / "frontend" / "page.tsx").write_text("1\n", encoding="utf-8")
        subprocess.run(["git", "add", "-A"], cwd=repo, env=env, check=True, capture_output=True)
        subprocess.run(["git", "rm", "-r", "--cached", "infra"], cwd=repo, env=env, check=True, capture_output=True)
        subprocess.run(
            ["git", "update-index", "--add", "--cacheinfo", "160000,aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa,infra"],
            cwd=repo,
            env=env,
            check=True,
            capture_output=True,
        )
        subprocess.run(["git", "commit", "-m", "base"], cwd=repo, env=env, check=True, capture_output=True)
        subprocess.run(["git", "update-ref", "refs/remotes/origin/main", "HEAD"], cwd=repo, env=env, check=True)
        pin = subprocess.run(
            [sys.executable, str(sdlc / "infra_selection.py"), "--write-pin", "--root", str(repo)],
            cwd=repo,
            env=env,
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, pin.returncode, pin.stdout + pin.stderr)
        subprocess.run(["git", "add", "workspace/sdlc/infra_pin.json"], cwd=repo, env=env, check=True, capture_output=True)
        subprocess.run(["git", "commit", "-m", "pin"], cwd=repo, env=env, check=True, capture_output=True)
        subprocess.run(["git", "update-ref", "refs/remotes/origin/main", "HEAD"], cwd=repo, env=env, check=True)
        (repo / "frontend" / "page.tsx").write_text("2\n", encoding="utf-8")

        report = repo / "report.txt"
        gate_env = dict(env)
        gate_env["NOTAIRE_INFRA_SELECTION"] = "affected"
        gate_env["NOTAIRE_INFRA_SELECTION_REPORT"] = str(report)
        gated = subprocess.run(
            [sys.executable, str(RUNNER), str(workspace), str(infra)],
            cwd=repo,
            env=gate_env,
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, gated.returncode, gated.stdout + gated.stderr)
        self.assertIn("2 files", gated.stdout)
        self.assertTrue(report.is_file(), "the runner wrote no selection report")
        text = report.read_text(encoding="utf-8")
        self.assertIn("test_resilience_copies.py", text)
        self.assertNotIn("test_workspace.py", text)

        by_hand = subprocess.run(
            [sys.executable, str(RUNNER), str(workspace), str(infra)],
            cwd=repo,
            env=env,
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, by_hand.returncode, by_hand.stdout + by_hand.stderr)
        self.assertIn("3 files", by_hand.stdout)

        child = infra / "test_child_env.py"
        child.write_text(
            "import os, unittest\n"
            "class T(unittest.TestCase):\n"
            "    def test_env(self):\n"
            "        self.assertNotIn('NOTAIRE_INFRA_SELECTION', os.environ)\n"
            "        self.assertNotIn('NOTAIRE_INFRA_SELECTION_REPORT', os.environ)\n",
            encoding="utf-8",
        )
        child_env = dict(gate_env)
        child_run = subprocess.run(
            [sys.executable, str(RUNNER), str(infra)],
            cwd=repo,
            env=child_env,
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, child_run.returncode, child_run.stdout + child_run.stderr)


if __name__ == "__main__":
    unittest.main()
