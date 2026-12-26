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
        wrap_bin = self.tmp / "wrap-bin"
        wrap_bin.mkdir()
        log = self.tmp / "mktemp.log"
        created_dir = self.tmp / "created"
        created_dir.mkdir()
        wrapper = wrap_bin / "mktemp"
        wrapper.write_text(
            "#!/usr/bin/env python3\n"
            "import os, sys, tempfile\n"
            f"log = {str(log)!r}\n"
            f"fallback = {str(created_dir)!r}\n"
            "args = sys.argv[1:]\n"
            "template = next((a for a in args if not a.startswith('-')), '')\n"
            "fd, path = tempfile.mkstemp(prefix='tmp.', dir=fallback)\n"
            "os.close(fd)\n"
            "with open(log, 'a', encoding='utf-8') as fh:\n"
            "    fh.write((template or 'BARE') + '\\t' + path + '\\n')\n"
            "print(path)\n",
            encoding="utf-8",
        )
        wrapper.chmod(wrapper.stat().st_mode | 0o111)
        env = dict(os.environ)
        env.pop("TMPDIR", None)
        env["PATH"] = str(wrap_bin) + os.pathsep + env.get("PATH", "")
        result = subprocess.run(
            ["bash", str(ADAPTER)],
            capture_output=True,
            text=True,
            timeout=10,
            env=env,
        )
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertTrue(log.is_file(), "adapter made no temp file with TMPDIR unset")
        template, path = log.read_text(encoding="utf-8").splitlines()[0].split("\t")
        self.assertTrue(
            template.startswith("/tmp/"),
            f"TMPDIR unset must fall back to the system temp folder, got {template}",
        )
        self.assertTrue(Path(path).is_file(), path)
        self.assertTrue(_under(Path(path), self.tmp), path)


if __name__ == "__main__":
    unittest.main()
