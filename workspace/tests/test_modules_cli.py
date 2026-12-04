#!/usr/bin/env python3
"""
Guards issue #1292 (ADR-026): the Foreman reads workspace/modules.yaml through workspace/modules.py
to list modules in dependency order, find the modules a change affects, and run each verify command.

Run with: python3 workspace/tests/test_modules_cli.py
"""
import subprocess
import sys
import importlib.util
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
CLI = REPO_ROOT / "workspace" / "modules.py"


def run(*args):
    return subprocess.run([sys.executable, str(CLI), *args], cwd=REPO_ROOT, capture_output=True, text=True)


def load_cli():
    spec = importlib.util.spec_from_file_location("modules_cli", CLI)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


class ModulesCliTest(unittest.TestCase):
    def test_list_puts_dependencies_before_dependents(self):
        names = run("list").stdout.split()
        self.assertLess(names.index("backend-api"), names.index("frontend"))
        self.assertLess(names.index("frontend"), names.index("testing"))
        self.assertLess(names.index("contracts"), names.index("workspace"))

    def test_affected_by_a_backend_change_includes_its_dependents(self):
        names = run("affected", "backend-api/src/main/java/A.java").stdout.split()
        self.assertEqual({"backend-api", "frontend", "infra", "testing", "workspace"}, set(names))

    def test_affected_by_a_docs_change_is_docs_and_workspace(self):
        names = run("affected", "docs/200-architecture/README.md").stdout.split()
        self.assertEqual({"docs", "workspace"}, set(names))

    def test_affected_ignores_paths_outside_every_module(self):
        self.assertEqual("", run("affected", "README.md").stdout.strip())

    def test_verify_dry_run_prints_the_module_command(self):
        out = run("verify", "contracts", "--dry-run").stdout
        self.assertIn("bash contracts/verify.sh", out)

    def test_unknown_module_fails(self):
        self.assertNotEqual(0, run("verify", "nope", "--dry-run").returncode)

    def test_verify_skips_uninitialised_submodule_with_reason(self):
        mod = load_cli()
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "infra").mkdir()
            mod.REPO_ROOT = root
            modules = {"infra": {"path": "infra", "verify": "false", "depends_on": []}}
            result = mod.verify(modules, ["infra"], dry_run=False, jobs=1)
        self.assertEqual(0, result)

    def test_verify_runs_every_module_after_a_failure(self):
        mod = load_cli()
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "marker").write_text("", encoding="utf-8")
            mod.REPO_ROOT = root
            modules = {
                "bad": {"path": ".", "verify": "false", "depends_on": []},
                "after": {"path": ".", "verify": "touch marker/ran", "depends_on": []},
            }
            result = mod.verify(modules, ["bad", "after"], dry_run=False, jobs=1)
            self.assertTrue((root / "marker" / "ran").exists(), "a failure must not stop later modules")
        self.assertEqual(1, result)

    def test_skip_is_never_counted_as_passed(self):
        mod = load_cli()
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "ready").mkdir()
            (root / "ready" / ".git").mkdir()
            (root / "absent").mkdir()
            mod.REPO_ROOT = root
            modules = {
                "passed": {"path": "ready", "verify": "true", "depends_on": []},
                "skipped": {"path": "absent", "verify": "true", "depends_on": []},
                "failed": {"path": "ready", "verify": "false", "depends_on": []},
            }
            with self.assertLogs(level="INFO") as logs:
                mod.verify(modules, list(modules), dry_run=False, jobs=1)
        self.assertIn("verify: 1 passed, 1 skipped, 1 failed", "\n".join(logs.output))

    def test_parallel_verify_matches_serial_verdicts(self):
        mod = load_cli()
        modules = {
            "pass": {"path": ".", "verify": "true", "depends_on": []},
            "fail": {"path": ".", "verify": "false", "depends_on": []},
            "slow": {"path": ".", "verify": "sleep 0.01", "depends_on": []},
        }
        self.assertEqual(
            mod.verify(modules, list(modules), dry_run=False, jobs=1),
            mod.verify(modules, list(modules), dry_run=False, jobs=3),
        )


if __name__ == "__main__":
    unittest.main()
