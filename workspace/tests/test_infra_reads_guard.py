#!/usr/bin/env python3
"""A guard fails an infrastructure test that reads an undeclared Notaire file (#2655, CU76)."""
from __future__ import annotations

import json
import os
import shutil
import subprocess
import sys
import tempfile
import textwrap
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GUARD = ROOT / "workspace" / "sdlc" / "infra_reads_guard.py"


def _env() -> dict[str, str]:
    env = {key: value for key, value in os.environ.items() if not key.startswith("GIT_")}
    env["GIT_CONFIG_NOSYSTEM"] = "1"
    env["GIT_CONFIG_GLOBAL"] = "/dev/null"
    return env


class InfraReadsGuardTest(unittest.TestCase):
    def setUp(self):
        self.assertTrue(GUARD.is_file(), "workspace/sdlc/infra_reads_guard.py is missing")
        self.root = Path(tempfile.mkdtemp(prefix="infra-guard-", dir=os.environ.get("TMPDIR") or None))
        self.addCleanup(shutil.rmtree, self.root, ignore_errors=True)
        subprocess.run(["git", "init", "-b", "main"], cwd=self.root, env=_env(), check=True, capture_output=True)
        subprocess.run(["git", "config", "user.email", "test@example.invalid"], cwd=self.root, env=_env(), check=True)
        subprocess.run(["git", "config", "user.name", "Test"], cwd=self.root, env=_env(), check=True)
        (self.root / "docker-compose.yml").write_text("services: {}\n", encoding="utf-8")
        (self.root / "docker-compose.prod.yml").write_text("services: {}\n", encoding="utf-8")
        (self.root / "secret.txt").write_text("secret\n", encoding="utf-8")
        (self.root / "declared.txt").write_text("ok\n", encoding="utf-8")
        tests = self.root / "infra" / "tests"
        tests.mkdir(parents=True)
        (self.root / "infra" / "README.md").write_text("infra\n", encoding="utf-8")
        sdlc = self.root / "workspace" / "sdlc"
        sdlc.mkdir(parents=True)
        self.inputs = sdlc / "infra_test_inputs.json"

    def declare(self, mapping: dict) -> None:
        self.inputs.write_text(json.dumps(mapping) + "\n", encoding="utf-8")

    def write_test(self, name: str, body: str) -> None:
        (self.root / "infra" / "tests" / name).write_text(textwrap.dedent(body), encoding="utf-8")

    def commit(self) -> None:
        subprocess.run(["git", "add", "-A"], cwd=self.root, env=_env(), check=True, capture_output=True)
        subprocess.run(["git", "commit", "-m", "t"], cwd=self.root, env=_env(), check=True, capture_output=True)

    def run_guard(self, name: str) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            [
                sys.executable,
                str(GUARD),
                "--root",
                str(self.root),
                "--test",
                name,
            ],
            cwd=self.root,
            capture_output=True,
            text=True,
            env=_env(),
        )

    def test_an_undeclared_read_fails_and_names_the_test_and_the_file(self):
        cases = {
            "direct": (
                "test_direct.py",
                """
                import unittest
                from pathlib import Path
                class T(unittest.TestCase):
                    def test_read(self):
                        Path(__file__).resolve().parents[2].joinpath("secret.txt").read_text()
                """,
                [],
            ),
            "module": (
                "test_module.py",
                """
                import unittest
                import helper_reads
                class T(unittest.TestCase):
                    def test_read(self):
                        helper_reads.read()
                """,
                [],
            ),
            "above": (
                "test_above.py",
                """
                import unittest
                from pathlib import Path
                class T(unittest.TestCase):
                    def test_read(self):
                        Path(__file__).resolve().parents[2].joinpath("secret.txt").read_text()
                """,
                [],
            ),
            "exists": (
                "test_exists.py",
                """
                import unittest
                from pathlib import Path
                class T(unittest.TestCase):
                    def test_read(self):
                        Path(__file__).resolve().parents[2].joinpath("secret.txt").exists()
                """,
                [],
            ),
            "listed": (
                "test_listed.py",
                """
                import unittest
                from pathlib import Path
                class T(unittest.TestCase):
                    def test_read(self):
                        list(Path(__file__).resolve().parents[2].joinpath("docs").iterdir())
                """,
                [],
            ),
            "command": (
                "test_command.py",
                """
                import subprocess, unittest
                from pathlib import Path
                class T(unittest.TestCase):
                    def test_read(self):
                        target = Path(__file__).resolve().parents[2] / "secret.txt"
                        subprocess.run(["wc", "-c", str(target)], check=True, capture_output=True)
                """,
                [],
            ),
            "git-list": (
                "test_git_list.py",
                """
                import subprocess, unittest
                from pathlib import Path
                class T(unittest.TestCase):
                    def test_read(self):
                        root = Path(__file__).resolve().parents[2]
                        subprocess.run(["git", "ls-files"], cwd=root, check=True, capture_output=True)
                """,
                [],
            ),
        }
        (self.root / "docs").mkdir()
        (self.root / "docs" / "note.md").write_text("n\n", encoding="utf-8")
        (self.root / "infra" / "tests" / "helper_reads.py").write_text(
            "from pathlib import Path\n"
            "def read():\n"
            "    Path(__file__).resolve().parents[2].joinpath('secret.txt').read_text()\n",
            encoding="utf-8",
        )
        for label, (name, body, declared) in cases.items():
            with self.subTest(case=label):
                self.write_test(name, body)
                self.declare({name: declared})
                self.commit()
                result = self.run_guard(name)
                self.assertNotEqual(0, result.returncode, result.stdout + result.stderr)
                text = result.stdout + result.stderr
                self.assertIn(name, text)
                if label == "git-list":
                    self.assertTrue("tracked" in text.lower() or "ls-files" in text or "secret.txt" in text, text)
                elif label == "listed":
                    self.assertTrue("docs" in text, text)
                else:
                    self.assertIn("secret.txt", text)

        self.write_test(
            "test_declared.py",
            """
            import unittest
            from pathlib import Path
            class T(unittest.TestCase):
                def test_read(self):
                    Path(__file__).resolve().parents[2].joinpath("declared.txt").read_text()
            """,
        )
        self.declare({"test_declared.py": ["declared.txt"]})
        self.commit()
        result = self.run_guard("test_declared.py")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_a_path_lookup_of_a_missing_tool_is_not_a_read(self):
        bindir = self.root / "workspace" / "sdlc" / "bin"
        bindir.mkdir(parents=True)
        (bindir / "mktemp").write_text("#!/bin/sh\n", encoding="utf-8")
        self.write_test(
            "test_which.py",
            """
            import os, shutil, unittest
            from pathlib import Path
            class T(unittest.TestCase):
                def test_read(self):
                    root = Path(__file__).resolve().parents[2]
                    bindir = root / "workspace" / "sdlc" / "bin"
                    os.environ["PATH"] = str(bindir) + os.pathsep + os.environ.get("PATH", "")
                    shutil.which("docker")
                    (root / "declared.txt").read_text()
            """,
        )
        self.declare({"test_which.py": ["declared.txt"]})
        self.commit()
        result = self.run_guard("test_which.py")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertNotIn("workspace/sdlc/bin/docker", result.stdout + result.stderr)

    def test_a_tracked_list_declaration_does_not_cover_an_undeclared_open(self):
        self.write_test(
            "test_tracked_open.py",
            """
            import subprocess, unittest
            from pathlib import Path
            class T(unittest.TestCase):
                def test_read(self):
                    root = Path(__file__).resolve().parents[2]
                    subprocess.run(["git", "ls-files"], cwd=root, check=True, capture_output=True)
                    (root / "secret.txt").read_text()
            """,
        )
        self.declare({"test_tracked_open.py": "tracked-list"})
        self.commit()
        result = self.run_guard("test_tracked_open.py")
        text = result.stdout + result.stderr
        self.assertNotEqual(0, result.returncode, text)
        self.assertIn("test_tracked_open.py", text)
        self.assertIn("secret.txt", text)

        self.declare({"test_tracked_open.py": ["tracked-list", "secret.txt"]})
        result = self.run_guard("test_tracked_open.py")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

        self.write_test(
            "test_tracked_list_only.py",
            """
            import subprocess, unittest
            from pathlib import Path
            class T(unittest.TestCase):
                def test_read(self):
                    root = Path(__file__).resolve().parents[2]
                    subprocess.run(["git", "ls-files"], cwd=root, check=True, capture_output=True)
                    list(root.iterdir())
            """,
        )
        self.declare({"test_tracked_list_only.py": "tracked-list"})
        self.commit()
        result = self.run_guard("test_tracked_list_only.py")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_the_standalone_declaration_covers_every_file_that_test_opens(self):
        result = subprocess.run(
            [
                sys.executable,
                str(GUARD),
                "--root",
                str(ROOT),
                "--test",
                "test_infra_standalone.py",
            ],
            cwd=ROOT,
            capture_output=True,
            text=True,
            env=_env(),
        )
        text = result.stdout + result.stderr
        self.assertEqual(0, result.returncode, text[-2000:] if len(text) > 2000 else text)


if __name__ == "__main__":
    unittest.main()
