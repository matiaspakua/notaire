#!/usr/bin/env python3
"""Gate 2 tests for OpenSpec archive hygiene (#1252, CU76).

Covers every `#### Scenario:` in
`docs/openspec/changes/chore-1252-openspec-archive-hygiene/specs/ai-sdlc-enforcement/spec.md`.

Run: python3 -m unittest workspace.tests.test_openspec_archive_hygiene
"""

from __future__ import annotations

from pathlib import Path

import importlib.util
import os
import shutil
import subprocess
import tempfile
import textwrap
import unittest

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CHECKER = os.path.join(REPO_ROOT, "workspace", "sdlc", "check-openspec-archive-hygiene.py")
CHECKER_REL = "workspace/sdlc/check-openspec-archive-hygiene.py"
PREFLIGHT = os.path.join(REPO_ROOT, "framework", "ai-sdlc", "gates", "preflight_run.sh")
SDLC_PROCESS = os.path.join(REPO_ROOT, ".github", "workflows", "sdlc-process.yml")
MERGE_GATE = os.path.join(
    REPO_ROOT, "docs", "300-development", "304-ai-sdlc-cloud", "CI-MERGE-GATE.md"
)

# Clear outer-repo git env so temp repos are isolated (same as test_pr_checks).
for _var in [v for v in os.environ if v.startswith("GIT_")]:
    del os.environ[_var]


def load_checker():
    spec = importlib.util.spec_from_file_location("check_openspec_archive_hygiene", CHECKER)
    mod = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(mod)
    return mod


TASKS_TEMPLATE = textwrap.dedent(
    """\
    ## 1. Gate 1 — Prerequisites

    - [x] 1.1 Issue exists

    ## 2. Create branch

    - [x] 2.1 Branch created

    ## 3. Gate 2 — Write tests

    - [{g3}] 3.1 Test case

    ## 4. Implementation

    - [{g4}] 4.1 Implement checker

    ## 5. Update existing tests

    - [{g5}] 5.1 Regression

    ## 6. Run regression

    - [{g6}] 6.1 Suite green

    ## 7. Run Playwright

    - [{g7}] 7.1 n/a

    ## 8. Gate 3 — Update permanent documentation

    - [{g8}] 8.1 Docs updated

    ## 9. Atomic commits

    - [ ] 9.1 Conventional commits

    ## 10. Pull Request and CI validation

    - [ ] 10.1 Open PR

    ## 11. Deploy

    - [ ] 11.1 Merge via PR

    ## 12. Gate 5 — Smoke and close

    - [ ] 12.1 Close issue
    """
)


def write_change(repo: str, name: str, issue: int, *, impl_ticked: bool, multi_pr: bool = False) -> None:
    root = os.path.join(repo, "docs", "openspec", "changes", name)
    os.makedirs(root, exist_ok=True)
    with open(os.path.join(root, ".openspec.yaml"), "w", encoding="utf-8") as fh:
        fh.write("schema: notaire-sdlc\n" + ("multi_pr: true\n" if multi_pr else ""))
    mark = "x" if impl_ticked else " "
    with open(os.path.join(root, "proposal.md"), "w", encoding="utf-8") as fh:
        fh.write(
            textwrap.dedent(
                f"""\
                | Field | Value |
                |-------|-------|
                | GitHub Issue | #{issue} |
                | Use Case | CU76 |
                """
            )
        )
    with open(os.path.join(root, "tasks.md"), "w", encoding="utf-8") as fh:
        fh.write(
            TASKS_TEMPLATE.format(
                g3=mark, g4=mark, g5=mark, g6=mark, g7=mark, g8=mark
            )
        )


def git(repo: str, *args: str) -> str:
    return subprocess.run(
        ["git", "-C", repo, *args],
        check=True,
        capture_output=True,
        text=True,
    ).stdout.strip()


def new_repo() -> tuple[str, str]:
    repo = tempfile.mkdtemp(prefix="openspec-hygiene-")
    git(repo, "init", "-q", "-b", "main")
    git(repo, "config", "user.email", "t@example.com")
    git(repo, "config", "user.name", "t")
    git(repo, "commit", "-q", "--allow-empty", "-m", "chore: root")
    return repo, git(repo, "rev-parse", "HEAD")


def commit_all(repo: str, message: str) -> str:
    git(repo, "add", "-A")
    git(repo, "commit", "-q", "-m", message)
    return git(repo, "rev-parse", "HEAD")


def run_checker(repo: str, base: str, *, labels: str = "", extra: list[str] | None = None):
    env = {**os.environ, "PR_LABELS": labels, "PR_AUTHOR": "someone"}
    cmd = ["python3", CHECKER, base]
    if extra:
        cmd.extend(extra)
    return subprocess.run(cmd, cwd=repo, capture_output=True, text=True, env=env)


class InventoryHygieneTest(unittest.TestCase):
    """Scenarios: closed leftover / archived / open WIP."""

    def test_closed_issue_still_active_fails(self):
        mod = load_checker()
        errors = mod.check_inventory(
            active={"feat-shipped": 99},
            issue_states={99: "CLOSED"},
            archived_names=set(),
        )
        self.assertTrue(errors)
        self.assertTrue(any("feat-shipped" in e and "#99" in e for e in errors))

    def test_archived_after_merge_passes(self):
        mod = load_checker()
        errors = mod.check_inventory(
            active={},
            issue_states={99: "CLOSED"},
            archived_names={"2026-10-11-feat-shipped"},
        )
        self.assertEqual(errors, [])

    def test_open_issue_wip_stays_active(self):
        mod = load_checker()
        errors = mod.check_inventory(
            active={"feat-wip": 42},
            issue_states={42: "OPEN"},
            archived_names=set(),
        )
        self.assertEqual(errors, [])


class TaskCompletionGateTest(unittest.TestCase):
    """Scenarios: unticked fail / ticked pass / sdlc-exception bypass."""

    def test_unticked_implementation_task_fails_the_gate(self):
        repo, base = new_repo()
        try:
            write_change(repo, "foo", 1252, impl_ticked=False)
            commit_all(repo, "docs(openspec): plan foo")
            result = run_checker(repo, base)
            self.assertNotEqual(result.returncode, 0, result.stdout + result.stderr)
            combined = result.stdout + result.stderr
            self.assertIn("foo", combined)
            self.assertRegex(combined, r"3\.\d|4\.\d|group")
        finally:
            shutil.rmtree(repo, ignore_errors=True)

    def test_implementation_groups_complete(self):
        repo, base = new_repo()
        try:
            write_change(repo, "foo", 1252, impl_ticked=True, multi_pr=True)
            commit_all(repo, "docs(openspec): plan foo")
            result = run_checker(repo, base)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        finally:
            shutil.rmtree(repo, ignore_errors=True)

    def test_exception_label_bypass(self):
        repo, base = new_repo()
        try:
            write_change(repo, "foo", 1252, impl_ticked=False)
            commit_all(repo, "docs(openspec): plan foo")
            result = run_checker(repo, base, labels="sdlc-exception")
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        finally:
            shutil.rmtree(repo, ignore_errors=True)


class ArchiveInPullRequestTest(unittest.TestCase):
    """#1623: the PR that implements a change archives it, so no leftover outlives the merge."""

    def test_touched_change_left_active_fails(self):
        repo, base = new_repo()
        try:
            write_change(repo, "foo", 1252, impl_ticked=True)
            commit_all(repo, "docs(openspec): plan foo")
            result = run_checker(repo, base, extra=["--skip-inventory"])
            self.assertNotEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("archive it in this PR", result.stdout)
        finally:
            shutil.rmtree(repo, ignore_errors=True)

    def test_change_archived_in_pr_passes(self):
        repo, _ = new_repo()
        try:
            write_change(repo, "foo", 1252, impl_ticked=True, multi_pr=True)
            base = commit_all(repo, "docs(openspec): plan foo")
            archive = os.path.join(repo, "docs", "openspec", "changes", "archive")
            os.makedirs(archive)
            git(repo, "mv", "docs/openspec/changes/foo", "docs/openspec/changes/archive/2026-10-13-foo")
            commit_all(repo, "chore(openspec): archive foo")
            result = run_checker(repo, base, extra=["--skip-inventory"])
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        finally:
            shutil.rmtree(repo, ignore_errors=True)

    def test_multi_pr_change_may_stay_active(self):
        repo, base = new_repo()
        try:
            write_change(repo, "foo", 1252, impl_ticked=True, multi_pr=True)
            commit_all(repo, "docs(openspec): plan foo")
            result = run_checker(repo, base, extra=["--skip-inventory"])
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        finally:
            shutil.rmtree(repo, ignore_errors=True)

    def test_a_repair_of_many_archived_changes_reopens_none(self):
        repo, _ = new_repo()
        try:
            archive = os.path.join(repo, "docs", "openspec", "changes", "archive")
            os.makedirs(archive)
            for index in range(2700):
                folder = os.path.join(archive, f"2026-01-01-change-{index:04d}")
                os.makedirs(folder)
                with open(os.path.join(folder, "proposal.md"), "w", encoding="utf-8") as fh:
                    fh.write(
                        "> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n"
                    )
            base = commit_all(repo, "chore: archived changes")
            for index in range(2700):
                path = os.path.join(
                    archive, f"2026-01-01-change-{index:04d}", "proposal.md"
                )
                with open(path, "w", encoding="utf-8") as fh:
                    fh.write(
                        "> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).\n"
                    )
            commit_all(repo, "docs: repair archived links")
            result = run_checker(repo, base, extra=["--skip-inventory"])
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertNotIn("still active", result.stdout)
            exception = subprocess.run(
                ["bash", os.path.join(REPO_ROOT, "workspace", "sdlc", "check-sdlc-exception.sh"), base],
                cwd=repo,
                capture_output=True,
                text=True,
                env={**os.environ, "PR_LABELS": "", "PR_AUTHOR": "someone"},
            )
            self.assertEqual(0, exception.returncode, exception.stdout + exception.stderr)
            self.assertNotIn("sdlc-exception", exception.stdout)
        finally:
            shutil.rmtree(repo, ignore_errors=True)


class InventoryBlastRadiusTest(unittest.TestCase):
    """#1623/#1622: another change's leftover warns on a PR and fails only in inventory mode."""

    def _run(self, argv):
        repo, base = new_repo()
        cwd = os.getcwd()
        mod = load_checker()
        try:
            write_change(repo, "shipped", 99, impl_ticked=True)
            base = commit_all(repo, "docs(openspec): shipped change")
            Path(repo, "README.md").write_text("x\n", encoding="utf-8")
            commit_all(repo, "docs: unrelated")
            mod.resolve_issue_states = lambda issues: {99: "CLOSED"}
            os.chdir(repo)
            return mod.main([base] if argv is None else argv)
        finally:
            os.chdir(cwd)
            shutil.rmtree(repo, ignore_errors=True)

    def test_leftover_only_warns_on_a_pull_request(self):
        self.assertEqual(self._run(None), 0)

    def test_leftover_fails_in_inventory_mode(self):
        self.assertEqual(self._run(["--inventory-only"]), 1)


class MergeGateDocGuardTest(unittest.TestCase):
    """Scenarios: merge-gate names archive verification / missing fails guard."""

    def test_merge_gate_document_names_archive_verification(self):
        mod = load_checker()
        self.assertTrue(os.path.isfile(MERGE_GATE), MERGE_GATE)
        text = Path(MERGE_GATE).read_text(encoding="utf-8")
        errors = mod.check_merge_gate_doc(text)
        self.assertEqual(errors, [], errors)

    def test_missing_instruction_fails_the_doc_guard(self):
        mod = load_checker()
        errors = mod.check_merge_gate_doc("# CI merge gate\n\nHeavy CI only.\n")
        self.assertTrue(errors)


class WiringTest(unittest.TestCase):
    def test_checker_file_exists(self):
        self.assertTrue(os.path.isfile(CHECKER), CHECKER)

    def test_sdlc_process_invokes_checker(self):
        text = Path(SDLC_PROCESS).read_text(encoding="utf-8")
        self.assertIn(CHECKER_REL, text)

    def test_preflight_lists_and_runs_checker(self):
        text = Path(PREFLIGHT).read_text(encoding="utf-8")
        self.assertIn("check-openspec-archive-hygiene.py", text)
        self.assertIn("openspec archive hygiene", text.lower())


class SpecScenarioCoverageTest(unittest.TestCase):
    """Every delta-spec Scenario maps to at least one test method name."""

    EXPECTED = {
        "Closed issue still has an active change": "test_closed_issue_still_active_fails",
        "Archived after merge": "test_archived_after_merge_passes",
        "Open issue WIP stays active": "test_open_issue_wip_stays_active",
        "Unticked implementation task fails the gate": "test_unticked_implementation_task_fails_the_gate",
        "Implementation groups complete": "test_implementation_groups_complete",
        "Exception label bypass": "test_exception_label_bypass",
        "Merge-gate document names archive verification": "test_merge_gate_document_names_archive_verification",
        "Missing instruction fails the doc guard": "test_missing_instruction_fails_the_doc_guard",
        "Touched change left active fails": "test_touched_change_left_active_fails",
        "Change archived in the PR passes": "test_change_archived_in_pr_passes",
        "Multi-PR change may stay active": "test_multi_pr_change_may_stay_active",
        "Leftover only warns on a pull request": "test_leftover_only_warns_on_a_pull_request",
        "Leftover fails in inventory mode": "test_leftover_fails_in_inventory_mode",
    }

    def test_every_scenario_has_a_named_test(self):
        methods = {name for name in dir(self) if name.startswith("test_")}
        # Collect from sibling classes
        for cls in (
            InventoryHygieneTest,
            TaskCompletionGateTest,
            ArchiveInPullRequestTest,
            InventoryBlastRadiusTest,
            MergeGateDocGuardTest,
        ):
            methods |= {n for n in dir(cls) if n.startswith("test_")}
        for scenario, method in self.EXPECTED.items():
            self.assertIn(method, methods, f"missing test for scenario: {scenario}")


if __name__ == "__main__":
    unittest.main()
