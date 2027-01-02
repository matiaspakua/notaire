#!/usr/bin/env python3
"""A GitHub-needing check is listed as not checked, never as passed (#2611)."""

from __future__ import annotations

import os
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RUNNER = ROOT / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh"
SHIM = ROOT / "workspace" / "sdlc" / "preflight.sh"
BOARD = ROOT / "workspace" / "sdlc" / "check-board-status-label-coherence.py"
REWRITE = ROOT / "workspace" / "sdlc" / "rewrite_preflight_github_summary.py"
PHRASE = "not checked (GitHub not reachable)"
GITHUB_CHECKS = (
    "CHANGELOG Unreleased fence",
    "sdlc exception label",
    "board Status/label coherence",
)

# What the kit runner prints today when GitHub cannot be reached: board
# coherence exits 0 and is counted as passed; the other two are skipped with a
# reason that does not say the check was not verified.
RUNNER_SUMMARY_WITHOUT_GITHUB = """\
\033[0;32m✓\033[0m board Status/label coherence (0s)
\033[1;33m-\033[0m CHANGELOG Unreleased fence (skipped: no open PR for this tip)
\033[1;33m-\033[0m sdlc exception label (skipped: no PR yet — re-run after the PR exists; GitHub will not run this on the pull request)
\033[0;34m================ PREFLIGHT SUMMARY ================\033[0m
\033[0;32mpassed:\033[0m  1
\033[1;33mskipped:\033[0m 2
  - CHANGELOG Unreleased fence
  - sdlc exception label

\033[0;32mPREFLIGHT PASSED\033[0m
"""


def _github_unavailable_env() -> dict[str, str]:
    env = dict(os.environ)
    env.pop("GH_TOKEN", None)
    env.pop("GITHUB_TOKEN", None)
    env["PATH"] = "/usr/bin:/bin"
    return env


def _plain(text: str) -> str:
    return re.sub(r"\033\[[0-9;]*m", "", text)


def _summary_block(summary: str) -> str:
    plain = _plain(summary)
    start = plain.find("PREFLIGHT SUMMARY")
    return plain[start:] if start >= 0 else plain


def _section(summary: str, heading: str) -> str:
    block = _summary_block(summary)
    start = block.find(heading)
    if start < 0:
        return ""
    rest = block[start + len(heading) :]
    nxt = re.search(r"\n(?:passed:|warn:|skipped:|failed:|PREFLIGHT )", rest)
    return rest[: nxt.start()] if nxt else rest


class PreflightGithubChecksTest(unittest.TestCase):
    def test_github_check_is_skipped_not_passed_without_gh(self):
        env = _github_unavailable_env()
        # A temp folder of its own: Linux sets no TMPDIR, and a gate running beside this test keeps its marker in the shared one.
        own = tempfile.TemporaryDirectory()
        self.addCleanup(own.cleanup)
        env["TMPDIR"] = own.name
        board = subprocess.run(
            [sys.executable, str(BOARD), "--scope", "pr"],
            capture_output=True,
            text=True,
            env=env,
            cwd=ROOT,
            timeout=30,
        )
        self.assertEqual(0, board.returncode, board.stdout + board.stderr)
        self.assertIn(PHRASE, board.stdout, board.stdout)

        self.assertTrue(REWRITE.is_file(), "the gate has no summary rewriter for GitHub checks")
        rewritten = subprocess.run(
            [sys.executable, str(REWRITE)],
            input=RUNNER_SUMMARY_WITHOUT_GITHUB,
            capture_output=True,
            text=True,
            env=env,
            cwd=ROOT,
            timeout=10,
        )
        self.assertEqual(0, rewritten.returncode, rewritten.stdout + rewritten.stderr)
        summary = rewritten.stdout
        passed = _section(summary, "passed:")
        skipped = _section(summary, "skipped:")
        self.assertTrue(skipped, summary)
        for label in GITHUB_CHECKS:
            self.assertNotIn(
                label,
                passed,
                f"{label} is listed as passed when GitHub cannot be reached:\n{summary}",
            )
            self.assertIn(label, skipped, f"{label} is not listed under skipped:\n{summary}")
            self.assertIn(PHRASE, skipped, summary)
        self.assertNotRegex(
            _plain(summary),
            r"✓ board Status/label coherence",
            summary,
        )

        shim = SHIM.read_text(encoding="utf-8")
        self.assertIn(
            "rewrite_preflight_github_summary.py",
            shim,
            "preflight.sh does not rewrite the runner summary when GitHub cannot be reached",
        )

        available = dict(env)
        available["NOTAIRE_GITHUB_UNAVAILABLE"] = "0"
        (Path(own.name) / "notaire-github-not-checked").unlink()
        passed_through = subprocess.run(
            [sys.executable, str(REWRITE)],
            input="✓ board Status/label coherence (0s)\n================ PREFLIGHT SUMMARY ================\npassed:  1\n\nPREFLIGHT PASSED\n",
            capture_output=True,
            text=True,
            env=available,
            cwd=ROOT,
            timeout=10,
        )
        self.assertEqual(0, passed_through.returncode, passed_through.stderr)
        self.assertIn("✓ board Status/label coherence", _plain(passed_through.stdout))
        self.assertIn("passed:  1", _plain(passed_through.stdout))

    def test_skipped_check_is_never_in_passed(self):
        runner = RUNNER.read_text(encoding="utf-8")
        skip_body = runner.split("skip()")[1].split("fail()")[0]
        self.assertIn("SKIPPED+=", skip_body)
        self.assertNotIn("PASSED+=", skip_body)
        passed_body = runner.split("pass()")[1].split("warn()")[0]
        self.assertIn("PASSED+=", passed_body)
        self.assertNotIn("SKIPPED+=", passed_body)
        skip_reasons = re.findall(r'skip\s+"([^"]+)"\s+"([^"]+)"', runner)
        self.assertTrue(skip_reasons, "the runner prints no skip reasons")
        for _label, reason in skip_reasons:
            self.assertNotEqual("passed", reason.lower())

    def test_architecture_not_checked_is_listed_as_skipped(self):
        """#2626: a trace or finding the check could not verify is skipped, never passed."""
        rewrite = REWRITE.read_text(encoding="utf-8")
        self.assertIn("architecture", rewrite.lower())
        summary = (
            "================ PREFLIGHT SUMMARY ================\n"
            "passed:  1\n"
            "skipped: 0\n"
            "\n"
            "PREFLIGHT PASSED\n"
        )
        own = tempfile.TemporaryDirectory()
        self.addCleanup(own.cleanup)
        marker = Path(own.name) / "architecture-not-checked"
        marker.write_text("infra/observability/docker-compose.yml\n", encoding="utf-8")
        env = dict(os.environ)
        env["TMPDIR"] = own.name
        rewritten = subprocess.run(
            [sys.executable, str(REWRITE)],
            input=summary,
            capture_output=True,
            text=True,
            env=env,
            cwd=ROOT,
            timeout=10,
        )
        self.assertEqual(0, rewritten.returncode, rewritten.stdout + rewritten.stderr)
        skipped = _section(rewritten.stdout, "skipped:")
        passed = _section(rewritten.stdout, "passed:")
        self.assertIn("architecture", skipped.lower(), rewritten.stdout)
        self.assertNotIn("architecture", passed.lower(), rewritten.stdout)

    def test_the_shim_passes_the_mode_of_each_command(self):
        tree = Path(tempfile.mkdtemp(prefix="shim-mode-", dir=os.environ.get("TMPDIR") or None))
        self.addCleanup(lambda: __import__("shutil").rmtree(tree, ignore_errors=True))
        log = tree / "mode.log"

        def copy(relative: str) -> None:
            src = ROOT / relative
            dest = tree / relative
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(src.read_bytes())
            dest.chmod(src.stat().st_mode)

        def stub(relative: str, body: str) -> None:
            path = tree / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(body, encoding="utf-8")
            path.chmod(path.stat().st_mode | 0o111)

        copy("workspace/sdlc/preflight.sh")
        copy("workspace/sdlc/rewrite_preflight_github_summary.py")
        stub(
            "framework/ai-sdlc/gates/preflight_run.sh",
            "#!/bin/bash\n"
            "printf 'mode=%s\\nreport=%s\\n' \"${NOTAIRE_INFRA_SELECTION:-}\" "
            "\"${NOTAIRE_INFRA_SELECTION_REPORT:-}\" >> \"$MODE_LOG\"\n"
            "echo '================ PREFLIGHT SUMMARY ================'\n"
            "echo 'passed:  1'\n"
            "echo\n"
            "echo 'PREFLIGHT PASSED'\n",
        )
        stub("workspace/ci/enforce-quality-ratchet.py", "#!/usr/bin/env python3\nraise SystemExit(0)\n")
        stub("workspace/sdlc/empty_stack.sh", "#!/bin/bash\nexit 0\n")
        stub("workspace/stack/start.sh", "#!/bin/bash\nexit 0\n")

        expected = {
            (): "affected",
            ("--full",): "affected",
            ("--all",): "all",
            ("--full", "--all"): "all",
            ("--fast",): "all",
            ("--fix",): "all",
            ("--list",): "affected",
        }
        for args, mode in expected.items():
            with self.subTest(args=args):
                if log.is_file():
                    log.unlink()
                env = dict(os.environ)
                env["MODE_LOG"] = str(log)
                env["TMPDIR"] = str(tree)
                env["NOTAIRE_GITHUB_UNAVAILABLE"] = "0"
                result = subprocess.run(
                    ["bash", str(tree / "workspace" / "sdlc" / "preflight.sh"), *args],
                    cwd=tree,
                    env=env,
                    capture_output=True,
                    text=True,
                    timeout=20,
                )
                self.assertEqual(0, result.returncode, result.stdout + result.stderr)
                recorded = log.read_text(encoding="utf-8")
                self.assertIn(f"mode={mode}", recorded, recorded)
                self.assertRegex(recorded, r"report=.+", recorded)

    def test_left_out_infrastructure_tests_are_named_and_counted_apart(self):
        own = tempfile.TemporaryDirectory(dir=os.environ.get("TMPDIR") or None)
        self.addCleanup(own.cleanup)
        report = Path(own.name) / "infra-selection"
        report.write_text("left-out\ntest_resilience_copies.py\ntest_alertmanager.py\n", encoding="utf-8")
        env = dict(os.environ)
        env["TMPDIR"] = own.name
        env["NOTAIRE_GITHUB_UNAVAILABLE"] = "0"
        env["NOTAIRE_INFRA_SELECTION_REPORT"] = str(report)

        without_skipped = (
            "================ PREFLIGHT SUMMARY ================\n"
            "passed:  3\n"
            "\n"
            "PREFLIGHT PASSED\n"
        )
        rewritten = subprocess.run(
            [sys.executable, str(REWRITE)],
            input=without_skipped,
            capture_output=True,
            text=True,
            env=env,
            cwd=ROOT,
            timeout=10,
        )
        self.assertEqual(0, rewritten.returncode, rewritten.stdout + rewritten.stderr)
        plain = _plain(rewritten.stdout)
        self.assertIn("not affected by the change: 2 infrastructure tests", plain)
        self.assertIn("test_resilience_copies.py", plain)
        self.assertIn("test_alertmanager.py", plain)
        passed_line = next(line for line in plain.splitlines() if line.startswith("passed:"))
        self.assertEqual("passed:  3", passed_line)
        self.assertNotIn("test_resilience_copies.py", passed_line)
        self.assertIn("passed:  3", plain)
        self.assertLess(plain.find("not affected by the change"), plain.find("PREFLIGHT PASSED"))

        with_skipped = (
            "================ PREFLIGHT SUMMARY ================\n"
            "passed:  3\n"
            "skipped: 1\n"
            "  - pages playwright + axe\n"
            "\n"
            "PREFLIGHT PASSED\n"
        )
        rewritten = subprocess.run(
            [sys.executable, str(REWRITE)],
            input=with_skipped,
            capture_output=True,
            text=True,
            env=env,
            cwd=ROOT,
            timeout=10,
        )
        self.assertEqual(0, rewritten.returncode, rewritten.stdout + rewritten.stderr)
        plain = _plain(rewritten.stdout)
        self.assertIn("not affected by the change: 2 infrastructure tests", plain)
        skipped = _section(rewritten.stdout, "skipped:")
        self.assertNotIn("  - test_resilience_copies.py", skipped)
        self.assertIn("pages playwright + axe", skipped)

        report.write_text("all\nmode asks for every infrastructure test\n", encoding="utf-8")
        rewritten = subprocess.run(
            [sys.executable, str(REWRITE)],
            input=without_skipped,
            capture_output=True,
            text=True,
            env=env,
            cwd=ROOT,
            timeout=10,
        )
        self.assertEqual(0, rewritten.returncode, rewritten.stdout + rewritten.stderr)
        self.assertIn(
            "infrastructure tests: all run (mode asks for every infrastructure test)",
            _plain(rewritten.stdout),
        )


if __name__ == "__main__":
    unittest.main()
