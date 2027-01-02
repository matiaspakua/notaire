#!/usr/bin/env python3
"""Gates that need an empty database ask for the reset themselves (#2612, CU76)."""

from __future__ import annotations

import os
import shutil
import stat
import subprocess
import tempfile
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]


class GatesResetStackTest(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="nota2-gate-"))
        self.addCleanup(lambda: shutil.rmtree(self.root, ignore_errors=True))
        self.log = self.root / "calls.log"
        self._layout()

    def _copy(self, relative: str) -> None:
        src = REPO / relative
        dest = self.root / relative
        dest.parent.mkdir(parents=True, exist_ok=True)
        if src.is_file():
            shutil.copy2(src, dest)

    def _stub(self, relative: str, body: str) -> None:
        path = self.root / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(body, encoding="utf-8")
        path.chmod(path.stat().st_mode | stat.S_IEXEC)

    def _layout(self) -> None:
        for relative in (
            "workspace/sdlc/preflight.sh",
            "workspace/sdlc/run_pipeline.sh",
            "workspace/sdlc/rewrite_preflight_github_summary.py",
            "workspace/sdlc/stack_lock.sh",
            "workspace/sdlc/preflight_affected.py",
            "workspace/sdlc/empty_stack.sh",
            "workspace/stack/start.sh",
            "workspace/stack/installation.sh",
            "framework/ai-sdlc/gates/stack_lock.sh",
        ):
            self._copy(relative)
        self._stub(
            "framework/ai-sdlc/gates/pipeline_run.sh",
            "#!/bin/bash\necho kit-pipeline \"$@\" >> \"$GATE_LOG\"\nexit 0\n",
        )
        self._stub(
            "framework/ai-sdlc/gates/preflight_run.sh",
            "#!/bin/bash\necho kit-preflight \"$@\" >> \"$GATE_LOG\"\nexit 0\n",
        )
        self._stub(
            "workspace/ci/enforce-quality-ratchet.py",
            "#!/usr/bin/env python3\nraise SystemExit(0)\n",
        )
        self._stub(
            "workspace/stack/start.sh",
            "#!/bin/bash\necho start \"$@\" >> \"$GATE_LOG\"\n"
            "if [ \"${START_REFUSE:-}\" = 1 ]; then echo refused; exit 1; fi\n"
            "exit 0\n",
        )
        (self.root / ".env").write_text("POSTGRES_PASSWORD=admin\n", encoding="utf-8")
        self._standins(stack_answers=False)

    def _standins(self, stack_answers: bool) -> None:
        bin_dir = self.root / "bin"
        bin_dir.mkdir(exist_ok=True)
        docker = bin_dir / "docker"
        docker.write_text(
            "#!/bin/sh\n"
            "echo docker \"$@\" >> \"${GATE_LOG:-/dev/null}\"\n"
            "if [ \"$1\" = info ]; then exit 0; fi\n"
            "if [ \"$1\" = compose ] && [ \"$2\" = version ]; then echo 'Docker Compose version v2'; exit 0; fi\n"
            "exit 0\n",
            encoding="utf-8",
        )
        docker.chmod(0o755)
        curl = bin_dir / "curl"
        curl.write_text(
            "#!/bin/sh\nexit 0\n" if stack_answers else "#!/bin/sh\nexit 1\n",
            encoding="utf-8",
        )
        curl.chmod(0o755)

    def run_shim(self, script: str, args: list[str], extra: dict | None = None, cwd: Path | None = None):
        root = cwd or self.root
        env = os.environ.copy()
        env["GATE_LOG"] = str((cwd / "calls.log") if cwd else self.log)
        env["AISDLC_REPO_ROOT"] = str(root)
        env["PATH"] = str(root / "bin") + os.pathsep + env.get("PATH", "")
        if extra:
            env.update(extra)
        return subprocess.run(
            ["bash", str(root / script), *args],
            cwd=root,
            env=env,
            capture_output=True,
            text=True,
            timeout=30,
        )

    def calls(self) -> str:
        return self.log.read_text(encoding="utf-8") if self.log.is_file() else ""

    def test_pipeline_asks_for_reset_once_before_the_kit(self):
        result = self.run_shim("workspace/sdlc/run_pipeline.sh", [])
        text = self.calls()
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertIn("start --reset", text)
        self.assertLess(text.index("start --reset"), text.index("kit-pipeline"))
        self.assertEqual(1, text.count("start --reset"))

    def test_pipeline_does_not_reset_with_fast_fix_or_help(self):
        for args in (["--fast"], ["--fix"], ["--help"]):
            with self.subTest(args=args):
                if self.log.is_file():
                    self.log.unlink()
                self.run_shim("workspace/sdlc/run_pipeline.sh", args)
                self.assertNotIn("start --reset", self.calls())

    def test_preflight_resets_only_when_full_and_stack_is_down(self):
        result = self.run_shim("workspace/sdlc/preflight.sh", ["--full"])
        text = self.calls()
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertIn("start --reset", text)
        self.assertLess(text.index("start --reset"), text.index("kit-preflight"))

    def test_preflight_does_not_reset_when_the_stack_answers(self):
        self._standins(stack_answers=True)
        result = self.run_shim(
            "workspace/sdlc/preflight.sh",
            ["--full"],
        )
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertNotIn("start --reset", self.calls())

    def test_refusal_stops_the_shim_before_the_kit(self):
        result = self.run_shim("workspace/sdlc/run_pipeline.sh", [], extra={"START_REFUSE": "1"})
        self.assertNotEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertNotIn("kit-pipeline", self.calls())

    def test_second_full_preflight_in_another_folder_is_not_refused(self):
        clone = self.root / "notaire-0.12.0"
        shutil.copytree(self.root, clone, ignore=shutil.ignore_patterns("calls.log"))
        env_log = clone / "calls.log"
        for _ in range(2):
            if env_log.is_file():
                env_log.unlink()
            result = self.run_shim(
                "workspace/sdlc/preflight.sh",
                ["--full"],
                cwd=clone,
            )
            self.assertEqual(0, result.returncode, result.stdout + result.stderr)
            self.assertIn("start --reset", env_log.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
