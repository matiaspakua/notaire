#!/usr/bin/env python3
"""Guards #2503 and #2633: archive one change and touch only that change and its specs."""

from __future__ import annotations

import importlib.util
import io
import os
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[2] / "workspace" / "sdlc" / "finish_openspec_change.py"
REAL_TESTS = Path(__file__).resolve().with_name("test_finish_openspec_change_real_tools.py")

for _var in [v for v in os.environ if v.startswith("GIT_")]:
    del os.environ[_var]


def load():
    spec = importlib.util.spec_from_file_location("finish_openspec_change", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def load_real():
    spec = importlib.util.spec_from_file_location(
        "test_finish_openspec_change_real_tools", REAL_TESTS
    )
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def write(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def git(root: Path, *args: str) -> str:
    result = subprocess.run(
        ["git", "-C", str(root), *args],
        check=True,
        capture_output=True,
        text=True,
    )
    return result.stdout


def init_repo(root: Path) -> None:
    git(root, "init", "-q", "-b", "main")
    git(root, "config", "user.email", "finish@example.invalid")
    git(root, "config", "user.name", "finish")
    git(root, "config", "commit.gpgsign", "false")
    git(root, "config", "core.hooksPath", "/dev/null")


def commit_all(root: Path, message: str = "chore: root") -> None:
    git(root, "add", "-A")
    git(root, "commit", "-q", "-m", message)


def plant_linter(root: Path) -> Path:
    linter = root / "frontend" / "node_modules" / ".bin" / "markdownlint-cli2"
    write(linter, "#!/bin/sh\nexit 0\n")
    linter.chmod(0o755)
    return linter


def archive_in_place(root: Path, change: str, stamp: str = "2026-12-10") -> None:
    src = root / "docs/openspec/changes" / change
    dest = root / "docs/openspec/changes/archive" / f"{stamp}-{change}"
    dest.parent.mkdir(parents=True, exist_ok=True)
    src.rename(dest)


class FinishChangeTest(unittest.TestCase):
    def setUp(self):
        self.mod = load()

    def _repo(self) -> Path:
        raw = tempfile.mkdtemp(prefix="finish-standin-")
        self.addCleanup(shutil.rmtree, raw, ignore_errors=True)
        root = Path(raw)
        init_repo(root)
        return root

    def test_a_link_to_the_active_folder_fails_after_archive_and_does_not_commit(self):
        root = self._repo()
        plant_linter(root)
        write(root / "docs/openspec/changes/my-change/proposal.md", "# change\n")
        write(
            root / "docs/200-architecture/202-ADR/ADR-033.md",
            "[change](../../openspec/changes/my-change/proposal.md)\n",
        )
        commit_all(root)
        calls = []

        def run(cmd, cwd):
            calls.append(list(cmd))
            if cmd[:2] == ["openspec", "archive"]:
                archive_in_place(root, "my-change")
            if cmd[:3] == ["git", "diff", "--cached"]:
                return 1
            return 0

        code = self.mod.finish(root, "my-change", issue=2503, test="test_finish", run=run)
        self.assertEqual(1, code)
        self.assertTrue(any(cmd[:2] == ["openspec", "validate"] for cmd in calls))
        self.assertTrue(any(cmd[:2] == ["openspec", "archive"] for cmd in calls))
        self.assertFalse(any(cmd[:2] == ["git", "commit"] for cmd in calls))

    def test_a_resolved_archive_link_is_committed_with_closes(self):
        root = self._repo()
        plant_linter(root)
        write(
            root / "docs/200-architecture/202-ADR/ADR-033.md",
            "[change](../../openspec/changes/archive/2026-12-10-my-change/proposal.md)\n",
        )
        commit_all(root)
        write(
            root / "docs/openspec/changes/archive/2026-12-10-my-change/proposal.md",
            "# change\n",
        )
        calls = []

        def run(cmd, cwd):
            calls.append((list(cmd), cwd))
            if cmd[:3] == ["git", "diff", "--cached"]:
                return 1
            return 0

        code = self.mod.finish(root, "my-change", issue=2503, test="test_finish", run=run)
        self.assertEqual(0, code)
        commits = [cmd for cmd, _cwd in calls if cmd[:2] == ["git", "commit"]]
        self.assertEqual(1, len(commits))
        self.assertIn("Closes #2503", commits[0][3])
        self.assertIn("test_finish", commits[0][3])
        self.assertTrue(any("--fix" in cmd for cmd, _cwd in calls))
        self.assertFalse(any(cmd[:2] == ["openspec", "archive"] for cmd, _cwd in calls))

    def test_a_missing_change_does_not_archive(self):
        root = self._repo()
        write(root / "README.md", "# repo\n")
        commit_all(root)
        calls = []
        code = self.mod.finish(root, "my-change", issue=2503, run=lambda cmd, cwd: calls.append(cmd) or 0)
        self.assertEqual(2, code)
        self.assertEqual([], calls)

    def test_commit_holds_only_the_change_and_its_specs(self):
        root = self._repo()
        plant_linter(root)
        write(root / "docs/openspec/changes/my-change/proposal.md", "# change\n")
        write(
            root / "docs/openspec/changes/my-change/specs/kept-cap/spec.md",
            "## MODIFIED Requirements\n\n### Requirement: Kept holds\n\nThe kept capability MUST hold.\n\n#### Scenario: first\n\n- **WHEN** a\n- **THEN** b\n",
        )
        write(
            root / "docs/openspec/specs/kept-cap/spec.md",
            "# kept-cap Specification\n\n## Purpose\n\nKept.\n\n## Requirements\n\n### Requirement: Kept holds\n\nThe kept capability MUST hold.\n\n#### Scenario: first\n\n- **WHEN** a\n- **THEN** b\n",
        )
        write(root / "docs/openspec/changes/other-change/proposal.md", "# other\n")
        write(
            root / "docs/openspec/specs/other-spec/spec.md",
            "# other-spec Specification\n\n## Purpose\n\nOther.\n\n## Requirements\n\n### Requirement: Other holds\n\nHolds.\n\n#### Scenario: first\n\n- **WHEN** a\n- **THEN** b\n",
        )
        write(root / "src.py", "print('src')\n")
        commit_all(root)

        write(root / "docs/openspec/changes/other-change/proposal.md", "# other staged\n")
        git(root, "add", "docs/openspec/changes/other-change/proposal.md")
        write(
            root / "docs/openspec/specs/other-spec/spec.md",
            "# other-spec Specification\n\n## Purpose\n\nOther edited.\n\n## Requirements\n\n### Requirement: Other holds\n\nHolds.\n\n#### Scenario: first\n\n- **WHEN** a\n- **THEN** b\n",
        )
        write(root / "src.py", "print('src edited')\n")
        before_index = git(root, "ls-files", "-s")
        before_other = (root / "docs/openspec/changes/other-change/proposal.md").read_text(encoding="utf-8")
        before_spec = (root / "docs/openspec/specs/other-spec/spec.md").read_text(encoding="utf-8")
        before_src = (root / "src.py").read_text(encoding="utf-8")

        def run(cmd, cwd):
            if cmd[:2] == ["openspec", "validate"]:
                return 0
            if cmd[:2] == ["openspec", "archive"]:
                archive_in_place(root, "my-change")
                write(
                    root / "docs/openspec/specs/kept-cap/spec.md",
                    "# kept-cap Specification\n\n## Purpose\n\nKept.\n\n## Requirements\n\n### Requirement: Kept holds\n\nThe kept capability MUST hold after archive.\n\n#### Scenario: first\n\n- **WHEN** a\n- **THEN** b\n",
                )
                return 0
            if cmd and "markdownlint-cli2" in str(cmd[0]):
                return 0
            return self.mod.default_run(cmd, cwd)

        code = self.mod.finish(root, "my-change", issue=2633, run=run)
        self.assertEqual(0, code)
        committed = git(root, "show", "--name-only", "--no-renames", "--pretty=format:", "HEAD").splitlines()
        committed = [line for line in committed if line]
        self.assertTrue(any(path.startswith("docs/openspec/changes/archive/") for path in committed))
        self.assertIn("docs/openspec/specs/kept-cap/spec.md", committed)
        self.assertNotIn("docs/openspec/changes/other-change/proposal.md", committed)
        self.assertNotIn("docs/openspec/specs/other-spec/spec.md", committed)
        self.assertNotIn("src.py", committed)
        self.assertEqual(before_other, (root / "docs/openspec/changes/other-change/proposal.md").read_text(encoding="utf-8"))
        self.assertEqual(before_spec, (root / "docs/openspec/specs/other-spec/spec.md").read_text(encoding="utf-8"))
        self.assertEqual(before_src, (root / "src.py").read_text(encoding="utf-8"))
        after_index = git(root, "ls-files", "-s")
        self.assertIn("docs/openspec/changes/other-change/proposal.md", git(root, "diff", "--cached", "--name-only"))
        self.assertNotEqual(before_index, after_index)
        status = git(root, "status", "--porcelain")
        self.assertIn("docs/openspec/specs/other-spec/spec.md", status)
        self.assertIn("src.py", status)

    def test_missing_linter_stops_before_the_archive(self):
        root = self._repo()
        write(root / "docs/openspec/changes/my-change/proposal.md", "# change\n")
        commit_all(root)
        calls = []
        err = io.StringIO()
        out = io.StringIO()

        def run(cmd, cwd):
            calls.append(list(cmd))
            if cmd[:2] == ["openspec", "archive"]:
                archive_in_place(root, "my-change")
            return 0

        with redirect_stderr(err), redirect_stdout(out):
            code = self.mod.finish(root, "my-change", issue=2633, run=run)
        message = err.getvalue() + out.getvalue()
        self.assertEqual([], calls)
        self.assertNotEqual(0, code)
        self.assertTrue((root / "docs/openspec/changes/my-change").is_dir())
        self.assertIn("frontend/node_modules/.bin/markdownlint-cli2", message)
        self.assertIn("cd frontend && npm ci", message)
        self.assertEqual("chore: root", git(root, "log", "-1", "--pretty=%s").strip())

    def test_linter_gets_no_globs_and_literal_paths_only(self):
        root = self._repo()
        plant_linter(root)
        write(root / "docs/openspec/changes/my-change/proposal.md", "# change\n")
        write(root / "docs/openspec/changes/my-change/x*.md", "# star\n")
        commit_all(root)
        lint_cmds = []

        def run(cmd, cwd):
            if cmd[:2] == ["openspec", "validate"]:
                return 0
            if cmd[:2] == ["openspec", "archive"]:
                archive_in_place(root, "my-change")
                return 0
            if cmd and "markdownlint-cli2" in str(cmd[0]):
                lint_cmds.append(list(cmd))
                return 0
            if cmd[:3] == ["git", "diff", "--cached"]:
                return 1
            return 0

        code = self.mod.finish(root, "my-change", issue=2633, run=run)
        self.assertEqual(0, code)
        self.assertEqual(1, len(lint_cmds))
        cmd = lint_cmds[0]
        self.assertIn("--no-globs", cmd)
        self.assertIn("--fix", cmd)
        paths = [part for part in cmd[1:] if part not in {"--fix", "--no-globs"}]
        self.assertTrue(paths)
        self.assertTrue(all(part.startswith(":") for part in paths), paths)
        self.assertTrue(any(part.endswith("proposal.md") or part.endswith(":docs/openspec/changes/archive/2026-12-10-my-change/proposal.md") or "proposal.md" in part for part in paths))

    def test_real_tool_tests_are_skipped_with_a_reason_without_the_linter(self):
        real = load_real()
        original = real.LINTER
        real.LINTER = Path("/no/such/markdownlint-cli2")
        try:
            suite = unittest.defaultTestLoader.loadTestsFromModule(real)
            result = unittest.TestResult()
            suite.run(result)
        finally:
            real.LINTER = original
        self.assertGreater(result.testsRun, 0)
        self.assertEqual([], result.failures)
        self.assertEqual([], result.errors)
        self.assertEqual(result.testsRun, len(result.skipped))
        passed = result.testsRun - len(result.skipped) - len(result.failures) - len(result.errors)
        self.assertEqual(0, passed)
        for _test, reason in result.skipped:
            self.assertTrue(reason)
            self.assertIn("markdownlint-cli2", reason)

    def test_change_name_does_not_match_a_longer_archive_name(self):
        root = self._repo()
        plant_linter(root)
        write(
            root / "docs/openspec/changes/archive/2026-12-10-bar-foo/proposal.md",
            "# longer archive\n",
        )
        commit_all(root)
        calls = []
        err = io.StringIO()

        def run(cmd, cwd):
            calls.append(list(cmd))
            return 0

        with redirect_stderr(err):
            code = self.mod.finish(root, "foo", issue=2633, run=run)
        self.assertEqual(2, code)
        self.assertEqual([], calls)
        self.assertIn("foo", err.getvalue())
        self.assertTrue((root / "docs/openspec/changes/archive/2026-12-10-bar-foo").is_dir())

    def test_pending_edits_in_a_spec_the_change_updates_stop_before_the_archive(self):
        root = self._repo()
        plant_linter(root)
        write(root / "docs/openspec/changes/my-change/proposal.md", "# change\n")
        write(
            root / "docs/openspec/changes/my-change/specs/kept-cap/spec.md",
            "## MODIFIED Requirements\n\n### Requirement: Kept holds\n\nThe kept capability MUST hold.\n\n#### Scenario: first\n\n- **WHEN** a\n- **THEN** b\n",
        )
        write(
            root / "docs/openspec/specs/kept-cap/spec.md",
            "# kept-cap Specification\n\n## Purpose\n\nKept.\n\n## Requirements\n\n### Requirement: Kept holds\n\nThe kept capability MUST hold.\n\n#### Scenario: first\n\n- **WHEN** a\n- **THEN** b\n",
        )
        commit_all(root)
        write(
            root / "docs/openspec/specs/kept-cap/spec.md",
            "# kept-cap Specification\n\n## Purpose\n\nKept pending edit.\n\n## Requirements\n\n### Requirement: Kept holds\n\nThe kept capability MUST hold.\n\n#### Scenario: first\n\n- **WHEN** a\n- **THEN** b\n",
        )
        pending = (root / "docs/openspec/specs/kept-cap/spec.md").read_text(encoding="utf-8")
        calls = []
        err = io.StringIO()

        def run(cmd, cwd):
            calls.append(list(cmd))
            if cmd[:2] == ["openspec", "archive"]:
                archive_in_place(root, "my-change")
            return 0

        with redirect_stderr(err):
            code = self.mod.finish(root, "my-change", issue=2633, run=run)
        self.assertNotEqual(0, code)
        self.assertFalse(any(cmd[:2] == ["openspec", "archive"] for cmd in calls))
        self.assertTrue((root / "docs/openspec/changes/my-change").is_dir())
        self.assertEqual(pending, (root / "docs/openspec/specs/kept-cap/spec.md").read_text(encoding="utf-8"))
        self.assertIn("kept-cap", err.getvalue())
        self.assertEqual("chore: root", git(root, "log", "-1", "--pretty=%s").strip())

    def test_injected_runner_archives_when_openspec_is_absent_from_path(self):
        root = self._repo()
        plant_linter(root)
        write(root / "docs/openspec/changes/my-change/proposal.md", "# change\n")
        commit_all(root)
        calls = []
        err = io.StringIO()

        def run(cmd, cwd):
            calls.append(list(cmd))
            if cmd[:2] == ["openspec", "archive"]:
                archive_in_place(root, "my-change")
            return 0

        previous = os.environ.get("PATH", "")
        os.environ["PATH"] = "/usr/bin:/bin:/usr/sbin:/sbin"
        try:
            with redirect_stderr(err):
                code = self.mod.finish(root, "my-change", issue=2633, run=run)
        finally:
            os.environ["PATH"] = previous
        self.assertEqual(0, code, err.getvalue())
        self.assertTrue(any(cmd[:2] == ["openspec", "validate"] for cmd in calls))
        self.assertTrue(any(cmd[:2] == ["openspec", "archive"] for cmd in calls))
        self.assertNotIn("openspec is not installed", err.getvalue())

    def test_missing_openspec_stops_a_real_run_before_the_archive(self):
        root = self._repo()
        plant_linter(root)
        write(root / "docs/openspec/changes/my-change/proposal.md", "# change\n")
        commit_all(root)
        err = io.StringIO()
        previous = os.environ.get("PATH", "")
        os.environ["PATH"] = "/usr/bin:/bin:/usr/sbin:/sbin"
        try:
            with redirect_stderr(err):
                code = self.mod.finish(root, "my-change", issue=2633)
        finally:
            os.environ["PATH"] = previous
        self.assertNotEqual(0, code)
        self.assertIn("openspec is not installed", err.getvalue())
        self.assertTrue((root / "docs/openspec/changes/my-change").is_dir())
        self.assertEqual("chore: root", git(root, "log", "-1", "--pretty=%s").strip())

    def _archive_run(self, root: Path):
        def run(cmd, cwd):
            if cmd[:2] == ["openspec", "validate"]:
                return 0
            if cmd[:2] == ["openspec", "archive"]:
                archive_in_place(root, "my-change")
                return 0
            if cmd and "markdownlint-cli2" in str(cmd[0]):
                return 0
            return self.mod.default_run(cmd, cwd)

        return run

    def _link_opens(self, root: Path, document: Path, target: str) -> bool:
        resolved = (document.parent / target).resolve()
        try:
            resolved.relative_to(root.resolve())
        except ValueError:
            return False
        return resolved.exists()

    def test_archived_links_open_from_the_archive(self):
        root = self._repo()
        plant_linter(root)
        write(root / "CONSTITUTION.md", "# Constitution\n")
        write(root / "docs" / "openspec" / "specs" / "docs-quality" / "spec.md", "# Spec\n")
        write(
            root / "docs/openspec/changes/my-change/proposal.md",
            "> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n"
            "See [spec](../../specs/docs-quality/spec.md) and [design](design.md).\n",
        )
        write(root / "docs/openspec/changes/my-change/design.md", "# Design\n")
        commit_all(root)
        code = self.mod.finish(root, "my-change", issue=2628, run=self._archive_run(root))
        self.assertEqual(0, code)
        archive = root / "docs/openspec/changes/archive/2026-12-10-my-change"
        proposal = archive / "proposal.md"
        text = proposal.read_text(encoding="utf-8")
        for target in re.findall(r"\[[^\]]*\]\(([^)]+)\)", text):
            self.assertTrue(self._link_opens(root, proposal, target), target)
        self.assertIn("design.md", text)

    def test_a_rerun_corrects_an_archived_change(self):
        root = self._repo()
        plant_linter(root)
        write(root / "CONSTITUTION.md", "# Constitution\n")
        archive = root / "docs/openspec/changes/archive/2026-12-10-my-change"
        write(
            archive / "proposal.md",
            "> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n",
        )
        commit_all(root)
        code = self.mod.finish(root, "my-change", issue=2628, run=self._archive_run(root))
        self.assertEqual(0, code)
        proposal = archive / "proposal.md"
        target = re.search(r"\[CONSTITUTION\.md\]\(([^)]+)\)", proposal.read_text(encoding="utf-8")).group(1)
        self.assertTrue(self._link_opens(root, proposal, target), target)

    def test_a_broken_link_stops_before_archiving(self):
        root = self._repo()
        plant_linter(root)
        write(root / "CONSTITUTION.md", "# Constitution\n")
        write(
            root / "docs/openspec/changes/my-change/proposal.md",
            "> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).\n",
        )
        commit_all(root)
        calls = []

        def run(cmd, cwd):
            calls.append(list(cmd))
            if cmd[:2] == ["openspec", "archive"]:
                archive_in_place(root, "my-change")
            return 0

        err = io.StringIO()
        with redirect_stderr(err):
            code = self.mod.finish(root, "my-change", issue=2628, run=run)
        self.assertNotEqual(0, code)
        self.assertFalse(any(cmd[:2] == ["openspec", "archive"] for cmd in calls))
        self.assertTrue((root / "docs/openspec/changes/my-change").is_dir())
        self.assertIn("CONSTITUTION.md", err.getvalue())


if __name__ == "__main__":
    unittest.main()
