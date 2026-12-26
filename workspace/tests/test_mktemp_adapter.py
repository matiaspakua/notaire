#!/usr/bin/env python3
"""Notaire-owned mktemp adapter honours TMPDIR for every form the gate uses (#2611)."""

from __future__ import annotations

import os
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ADAPTER = ROOT / "workspace" / "sdlc" / "bin" / "mktemp"


def _under(path: Path, root: Path) -> bool:
    try:
        path.resolve().relative_to(root.resolve())
        return True
    except ValueError:
        return False


class MktempAdapterTest(unittest.TestCase):
    def setUp(self):
        self.assertTrue(ADAPTER.is_file(), "workspace/sdlc/bin/mktemp is missing; kit bare mktemp ignores TMPDIR")
        self.tmp = Path(tempfile.mkdtemp(prefix="mktemp-adapter-"))
        self.addCleanup(lambda: __import__("shutil").rmtree(self.tmp, True))

    def _run(self, *args: str, tmpdir: str | None) -> subprocess.CompletedProcess[str]:
        env = dict(os.environ)
        if tmpdir is None:
            env.pop("TMPDIR", None)
        else:
            env["TMPDIR"] = tmpdir
        return subprocess.run(
            ["bash", str(ADAPTER), *args],
            capture_output=True,
            text=True,
            timeout=10,
            env=env,
        )

    def test_no_argument_lands_under_tmpdir(self):
        result = self._run(tmpdir=str(self.tmp))
        self.assertEqual(0, result.returncode, result.stderr)
        created = Path(result.stdout.strip())
        self.assertTrue(created.is_file(), created)
        self.assertTrue(_under(created, self.tmp), created)

    def test_dash_d_lands_under_tmpdir(self):
        result = self._run("-d", tmpdir=str(self.tmp))
        self.assertEqual(0, result.returncode, result.stderr)
        created = Path(result.stdout.strip())
        self.assertTrue(created.is_dir(), created)
        self.assertTrue(_under(created, self.tmp), created)

    def test_dash_t_prefix_lands_under_tmpdir(self):
        result = self._run("-t", "prefix", tmpdir=str(self.tmp))
        self.assertEqual(0, result.returncode, result.stderr)
        created = Path(result.stdout.strip())
        self.assertTrue(created.exists(), created)
        self.assertTrue(_under(created, self.tmp), created)
        self.assertTrue(created.name.startswith("prefix"), created.name)

    def test_explicit_template_passes_unchanged(self):
        template = str(self.tmp / "explicit.XXXXXX")
        adapted = self._run(template, tmpdir=str(self.tmp))
        self.assertEqual(0, adapted.returncode, adapted.stderr)
        created = Path(adapted.stdout.strip())
        self.assertTrue(created.is_file(), created)
        self.assertTrue(created.name.startswith("explicit."), created.name)
        self.assertTrue(_under(created, self.tmp), created)
        again = self._run(str(self.tmp / "system.XXXXXX"), tmpdir=str(self.tmp))
        self.assertEqual(0, again.returncode, again.stderr)
        self.assertTrue(Path(again.stdout.strip()).name.startswith("system."))

    def test_tmpdir_unset_still_creates_a_file(self):
        source = ADAPTER.read_text(encoding="utf-8")
        self.assertIn("${TMPDIR:-/tmp}", source)
        result = self._run(str(self.tmp / "unset.XXXXXX"), tmpdir=None)
        self.assertEqual(0, result.returncode, result.stderr)
        created = Path(result.stdout.strip())
        self.assertTrue(created.is_file(), created)
        self.assertTrue(_under(created, self.tmp), created)


if __name__ == "__main__":
    unittest.main()
