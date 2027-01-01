#!/usr/bin/env python3
"""Every gate temp file honours TMPDIR (#2611, NOTA-1)."""

from __future__ import annotations

import concurrent.futures
import os
import platform
import re
import shutil
import stat
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GATE_SCRIPTS = (
    ROOT / "workspace" / "sdlc" / "preflight.sh",
    ROOT / "workspace" / "sdlc" / "fleet-token.sh",
    ROOT / "workspace" / "sdlc" / "seed-openspec-change.sh",
    ROOT / "workspace" / "sdlc" / "preflight_group_cache.py",
    ROOT / "backend-api" / "tools" / "spotless-fallback.sh",
    ROOT / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh",
    ROOT / "framework" / "ai-sdlc" / "gates" / "fleet_token.sh",
    ROOT / "framework" / "ai-sdlc" / "plugins" / "openspec" / "seed_change.sh",
)
SHIMS = (
    ROOT / "workspace" / "sdlc" / "preflight.sh",
    ROOT / "workspace" / "sdlc" / "fleet-token.sh",
    ROOT / "workspace" / "sdlc" / "seed-openspec-change.sh",
)
MKTEMP_CALL = re.compile(r"\bmktemp\b")
TMPDIR_TEMPLATE = re.compile(r"\$\{TMPDIR:-/tmp\}|\$TMPDIR|\$\{TMPDIR\}")
HARDCODED_TMP = re.compile(r"(^|[\s\"'=])/tmp/")
PY_TEMPFILE = re.compile(r"\btempfile\.(mkstemp|mkdtemp|NamedTemporaryFile|TemporaryDirectory)\(")


def _violations(path: Path) -> list[str]:
    found: list[str] = []
    for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), start=1):
        stripped = line.strip()
        if not stripped or stripped.startswith("#"):
            continue
        if HARDCODED_TMP.search(line) and "tempfile" not in line:
            found.append(f"{path}:{number}: hard-coded /tmp path: {stripped}")
        if MKTEMP_CALL.search(line) and not TMPDIR_TEMPLATE.search(line):
            # Kit-owned bare mktemp is accepted only when the Notaire shim puts the adapter on PATH.
            if "framework/ai-sdlc" in str(path) and _shims_install_adapter():
                continue
            found.append(f"{path}:{number}: mktemp ignores TMPDIR: {stripped}")
        if path.suffix == ".py" and PY_TEMPFILE.search(line) and "dir=" not in line:
            found.append(f"{path}:{number}: tempfile without dir=: {stripped}")
    return found


def _shims_install_adapter() -> bool:
    adapter = ROOT / "workspace" / "sdlc" / "bin" / "mktemp"
    if not adapter.is_file():
        return False
    return all("bin/mktemp" in path.read_text(encoding="utf-8") or "sdlc/bin" in path.read_text(encoding="utf-8") for path in SHIMS)


class MktempWrap:
    def __init__(self, work: Path, helper_tmpdir: str | None = None):
        self.work = work
        self.helper_tmpdir = helper_tmpdir
        self.log = work / "mktemp.log"
        self.bin = work / "bin"
        self.created = work / "created"
        self.bin.mkdir()
        self.created.mkdir()
        wrapper = self.bin / "mktemp"
        allowed = [str(self.created), str(self.work)]
        if helper_tmpdir:
            allowed.append(helper_tmpdir)
        wrapper.write_text(
            "#!/usr/bin/env python3\n"
            "import os, sys, tempfile\n"
            f"log = {str(self.log)!r}\n"
            f"fallback = {str(self.created)!r}\n"
            f"allowed = {allowed!r}\n"
            "os.makedirs(fallback, exist_ok=True)\n"
            "args = sys.argv[1:]\n"
            "template = next((a for a in args if not a.startswith('-')), '')\n"
            "directory = '-d' in args\n"
            "parent = fallback\n"
            "prefix = 'tmp.'\n"
            "if template and ('XXXXXX' in template or '/' in template):\n"
            "    wanted = os.path.dirname(template) or fallback\n"
            "    prefix = os.path.basename(template).replace('X', '') or 'tmp.'\n"
            "    if any(os.path.abspath(wanted).startswith(os.path.abspath(root)) for root in allowed if root):\n"
            "        parent = wanted\n"
            "        os.makedirs(parent, exist_ok=True)\n"
            "if directory:\n"
            "    path = tempfile.mkdtemp(prefix=prefix, dir=parent)\n"
            "else:\n"
            "    fd, path = tempfile.mkstemp(prefix=prefix, dir=parent)\n"
            "    os.close(fd)\n"
            "with open(log, 'a', encoding='utf-8') as fh:\n"
            "    fh.write((template or 'BARE') + '\\t' + path + '\\n')\n"
            "print(path)\n",
            encoding="utf-8",
        )
        wrapper.chmod(wrapper.stat().st_mode | stat.S_IEXEC)

    def env(self, tmpdir: str | None) -> dict[str, str]:
        env = dict(os.environ)
        env["PATH"] = str(self.bin) + os.pathsep + env.get("PATH", "")
        if tmpdir is None:
            env.pop("TMPDIR", None)
        else:
            env["TMPDIR"] = tmpdir
        return env

    def records(self) -> list[tuple[str, str]]:
        if not self.log.is_file():
            return []
        rows = []
        for line in self.log.read_text(encoding="utf-8").splitlines():
            template, path = line.split("\t")
            rows.append((template, path))
        return rows


class GateScriptsHonourTmpdirTest(unittest.TestCase):
    def setUp(self):
        self.work = Path(tempfile.mkdtemp(prefix="gate-scripts-"))
        self.addCleanup(shutil.rmtree, self.work, True)

    def test_bare_mktemp_ignores_tmpdir_on_macos(self):
        if platform.system() != "Darwin":
            self.skipTest("bare mktemp ignoring TMPDIR is the Darwin behaviour this change works around")
        source = (ROOT / "framework" / "ai-sdlc" / "gates" / "fleet_token.sh").read_text(encoding="utf-8")
        self.assertIn("key_file=$(mktemp)", source)
        adapter = ROOT / "workspace" / "sdlc" / "bin" / "mktemp"
        self.assertTrue(
            adapter.is_file(),
            "bare mktemp ignores TMPDIR on macOS; the Notaire adapter workspace/sdlc/bin/mktemp is missing",
        )

    def test_the_kit_preflight_honours_tmpdir_without_the_adapter(self):
        path = ROOT / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh"
        found: list[str] = []
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), start=1):
            stripped = line.strip()
            if not stripped or stripped.startswith("#"):
                continue
            if MKTEMP_CALL.search(line) and not TMPDIR_TEMPLATE.search(line):
                found.append(f"{path}:{number}: mktemp ignores TMPDIR: {stripped}")
        self.assertEqual([], found, "\n".join(found))

    def test_every_gate_script_temp_file_honours_tmpdir(self):
        problems: list[str] = []
        for path in GATE_SCRIPTS:
            self.assertTrue(path.is_file(), path)
            problems.extend(_violations(path))
        self.assertEqual([], problems, "\n".join(problems))

    def _fleet_key(self) -> str:
        key = self.work / "fleet.pem"
        if not key.is_file():
            subprocess.run(
                ["openssl", "genrsa", "-out", str(key), "2048"],
                check=True,
                capture_output=True,
                timeout=20,
            )
        return key.read_text(encoding="utf-8")

    def _run_fleet_token(self, wrap: MktempWrap, tmpdir: str | None) -> subprocess.CompletedProcess[str]:
        env = wrap.env(tmpdir)
        env["FLEET_APP_ID"] = "12345"
        env["FLEET_APP_PRIVATE_KEY"] = self._fleet_key()
        return subprocess.run(
            ["bash", str(ROOT / "workspace" / "sdlc" / "fleet-token.sh"), "--jwt-only"],
            capture_output=True,
            text=True,
            timeout=20,
            env=env,
        )

    def test_helpers_write_only_in_tmpdir(self):
        tmpdir = self.work / "helper-tmp"
        tmpdir.mkdir()
        wrap = MktempWrap(self.work, str(tmpdir))
        completed = self._run_fleet_token(wrap, str(tmpdir))
        self.assertEqual(0, completed.returncode, completed.stdout + completed.stderr)
        self._assert_helper_honours_tmpdir(wrap.records(), tmpdir, "fleet-token helper")

    def test_two_runs_with_own_tmpdir_do_not_share_files(self):
        self._fleet_key()
        jobs = []
        for name in ("a", "b"):
            work = self.work / name
            work.mkdir()
            tmpdir = work / "tmp"
            tmpdir.mkdir()
            wrap = MktempWrap(work, str(tmpdir))
            jobs.append((name, wrap, tmpdir))

        def run_one(job):
            name, wrap, tmpdir = job
            completed = self._run_fleet_token(wrap, str(tmpdir))
            return name, completed, wrap.records(), tmpdir

        with concurrent.futures.ThreadPoolExecutor(max_workers=2) as pool:
            outcomes = list(pool.map(run_one, jobs))
        results = []
        paths = []
        for name, completed, records, tmpdir in outcomes:
            self.assertEqual(0, completed.returncode, completed.stdout + completed.stderr)
            results.append(completed.returncode)
            self._assert_helper_honours_tmpdir(records, tmpdir, f"fleet-token run {name}")
            paths.append({path for _template, path in records})
        self.assertEqual(results[0], results[1])
        self.assertTrue(paths[0], "first parallel run recorded no temp file")
        self.assertTrue(paths[1], "second parallel run recorded no temp file")
        self.assertTrue(paths[0].isdisjoint(paths[1]), paths)

    def test_helpers_work_with_tmpdir_unset(self):
        wrap = MktempWrap(self.work, helper_tmpdir=None)
        completed = self._run_fleet_token(wrap, None)
        self.assertEqual(0, completed.returncode, completed.stdout + completed.stderr)
        records = wrap.records()
        self.assertTrue(records, "helper made no temp file with TMPDIR unset")
        for template, _path in records:
            self.assertNotEqual("BARE", template, "bare mktemp with TMPDIR unset")
            self.assertTrue(
                template.startswith("/tmp/") or "${TMPDIR:-/tmp}" in template,
                f"TMPDIR unset must fall back to the system temp folder, got {template}",
            )
        adapter = ROOT / "workspace" / "sdlc" / "bin" / "mktemp"
        self.assertTrue(adapter.is_file(), "TMPDIR unset still needs the adapter or an explicit fallback")
        self.assertIn("${TMPDIR:-/tmp}", adapter.read_text(encoding="utf-8"))

    def test_fleet_token_mktemp_ignores_tmpdir(self):
        tmpdir = self.work / "fleet-tmp"
        tmpdir.mkdir()
        wrap = MktempWrap(self.work, str(tmpdir))
        completed = self._run_fleet_token(wrap, str(tmpdir))
        self.assertEqual(0, completed.returncode, completed.stdout + completed.stderr)
        self._assert_helper_honours_tmpdir(
            wrap.records(),
            tmpdir,
            "fleet_token.sh bare mktemp ignores TMPDIR",
        )

    def _assert_helper_honours_tmpdir(self, records, tmpdir: Path, label: str) -> None:
        self.assertTrue(records, f"{label}: helper made no temp file the wrapper could see")
        for template, path in records:
            self.assertNotEqual("BARE", template, f"{label}: bare mktemp ignores TMPDIR")
            self.assertTrue(
                Path(path).resolve().is_relative_to(tmpdir.resolve())
                if hasattr(Path, "is_relative_to")
                else str(Path(path).resolve()).startswith(str(tmpdir.resolve())),
                path,
            )

    def test_seed_change_mktemp_ignores_tmpdir(self):
        shim = (ROOT / "workspace" / "sdlc" / "seed-openspec-change.sh").read_text(encoding="utf-8")
        kit = (ROOT / "framework" / "ai-sdlc" / "plugins" / "openspec" / "seed_change.sh").read_text(encoding="utf-8")
        self.assertIn('tmp="$(mktemp)"', kit)
        self.assertTrue(
            "bin/mktemp" in shim or "sdlc/bin" in shim,
            "seed-openspec-change.sh does not put the mktemp adapter on PATH; kit seed_change.sh uses bare mktemp",
        )


if __name__ == "__main__":
    unittest.main()
