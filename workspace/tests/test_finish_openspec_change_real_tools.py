#!/usr/bin/env python3
"""Guards #2633: archive with the real linter, OpenSpec CLI and repository config."""

from __future__ import annotations

import hashlib
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
SCRIPT = REPO_ROOT / "workspace" / "sdlc" / "finish_openspec_change.py"
LINTER = REPO_ROOT / "frontend" / "node_modules" / ".bin" / "markdownlint-cli2"
CONFIG = REPO_ROOT / ".markdownlint-cli2.jsonc"
SCHEMA = REPO_ROOT / "docs" / "openspec" / "schemas"
OPENPEC_CONFIG = REPO_ROOT / "docs" / "openspec" / "config.yaml"

for _var in [v for v in os.environ if v.startswith("GIT_")]:
    del os.environ[_var]


def missing_tool() -> str | None:
    if not LINTER.is_file():
        return (
            "markdownlint-cli2 is not installed at "
            f"{LINTER}; run `cd frontend && npm ci`"
        )
    if shutil.which("openspec") is None:
        return "openspec is not installed"
    return None


def write(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def git(root: Path, *args: str, check: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["git", "-C", str(root), *args],
        check=check,
        capture_output=True,
        text=True,
    )


def git_out(root: Path, *args: str) -> str:
    return git(root, *args).stdout


def digest(path: Path) -> str:
    if path.is_symlink():
        return "symlink:" + os.readlink(path)
    if not path.exists():
        return "missing"
    hasher = hashlib.sha256()
    hasher.update(path.read_bytes())
    return hasher.hexdigest()


def snapshot(root: Path) -> dict:
    files = {}
    for path in root.rglob("*"):
        if ".git" in path.parts:
            continue
        if path.is_symlink() or path.is_file():
            files[str(path.relative_to(root))] = digest(path)
    return {
        "files": files,
        "index": git_out(root, "ls-files", "-s"),
        "head": git_out(root, "rev-parse", "HEAD").strip(),
        "status": git_out(root, "status", "--porcelain", "-z", "--untracked-files=all"),
    }


def allowed(path: str, prefixes: tuple[str, ...]) -> bool:
    return any(path == prefix or path.startswith(prefix.rstrip("/") + "/") for prefix in prefixes)


def changed_outside(before: dict, after: dict, prefixes: tuple[str, ...]) -> list[str]:
    names = set(before["files"]) | set(after["files"])
    changed = []
    for name in sorted(names):
        if allowed(name, prefixes):
            continue
        if before["files"].get(name) != after["files"].get(name):
            changed.append(name)
    return changed


def index_map(text: str) -> dict[str, str]:
    entries = {}
    for line in text.splitlines():
        if not line:
            continue
        meta, name = line.split("\t", 1)
        entries[name] = meta
    return entries


PROPOSAL = """# Sample change

## Why

A sample finished change used only by the archive tests of issue 2633.

## What Changes

- Archive this sample.

## Capabilities

### New Capabilities

- (none)

### Modified Capabilities

- (none)

## Impact

- docs only
"""

DESIGN = """# Design

## Context

Scratch fixture.

## Goals / Non-Goals

- Archive the sample.

## Decisions

- Keep the fixture small.

## Risks / Trade-offs

- None.
"""

TASKS = """## 1. Work

- [x] 1.1 Done
"""

TRACE = """# Traceability

Scratch fixture.
"""

SPEC_BODY = """# {name} Specification

## Purpose

A capability used only by the archive tests of issue 2633.

## Requirements

### Requirement: {req}

The capability MUST hold.

#### Scenario: first

- **WHEN** a
- **THEN** b
"""

DELTA_MODIFIED = """## MODIFIED Requirements

### Requirement: {req}

The capability MUST hold after the change.

#### Scenario: first

- **WHEN** a
- **THEN** b
"""

DELTA_ADDED = """## Purpose

A capability created only by the archive tests of issue 2633.

## ADDED Requirements

### Requirement: {req}

The capability MUST hold.

#### Scenario: first

- **WHEN** a
- **THEN** b
"""


class RealToolsTest(unittest.TestCase):
    def setUp(self):
        reason = missing_tool()
        if reason:
            self.skipTest(reason)
        raw = tempfile.mkdtemp(prefix="finish-real-")
        self.addCleanup(shutil.rmtree, raw, ignore_errors=True)
        self.root = Path(raw)
        self._seed_repo(self.root)

    def _seed_repo(self, root: Path) -> None:
        git(root, "init", "-q", "-b", "main")
        git(root, "config", "user.email", "finish@example.invalid")
        git(root, "config", "user.name", "finish")
        git(root, "config", "commit.gpgsign", "false")
        git(root, "config", "core.hooksPath", "/dev/null")
        shutil.copy(CONFIG, root / ".markdownlint-cli2.jsonc")
        (root / "docs" / "openspec").mkdir(parents=True)
        shutil.copy(OPENPEC_CONFIG, root / "docs" / "openspec" / "config.yaml")
        shutil.copytree(SCHEMA, root / "docs" / "openspec" / "schemas")
        (root / "docs" / "openspec" / "changes").mkdir()
        (root / "docs" / "openspec" / "specs").mkdir()
        (root / "frontend" / "node_modules").parent.mkdir(parents=True, exist_ok=True)
        os.symlink(REPO_ROOT / "frontend" / "node_modules", root / "frontend" / "node_modules")
        write(root / "README.md", "# fixture\n")

    def plant_change(
        self,
        name: str = "sample-change",
        *,
        skip_specs: bool = True,
        trailing: bool = True,
        extra_files: dict[str, str] | None = None,
    ) -> Path:
        folder = self.root / "docs" / "openspec" / "changes" / name
        yaml = "schema: notaire-sdlc\ncreated: 2026-12-27\n"
        if skip_specs:
            yaml += "skip_specs: true\n"
        write(folder / ".openspec.yaml", yaml)
        proposal = PROPOSAL
        if trailing:
            proposal = proposal.replace("docs only\n", "docs only   \n")
        write(folder / "proposal.md", proposal)
        write(folder / "design.md", DESIGN)
        write(folder / "tasks.md", TASKS)
        write(folder / "traceability.md", TRACE)
        if extra_files:
            for rel, text in extra_files.items():
                write(folder / rel, text)
        return folder

    def plant_spec(self, rel: str, name: str, req: str) -> None:
        write(self.root / "docs" / "openspec" / "specs" / rel / "spec.md", SPEC_BODY.format(name=name, req=req))

    def commit_root(self) -> None:
        git(self.root, "add", "-A")
        git(self.root, "commit", "-q", "-m", "chore: root")

    def run_finish(self, change: str = "sample-change", issue: int = 2633) -> subprocess.CompletedProcess[str]:
        env = os.environ.copy()
        env["OPENSPEC_TELEMETRY"] = "0"
        return subprocess.run(
            [sys.executable, str(SCRIPT), change, "--issue", str(issue), "--repo", str(self.root)],
            cwd=self.root,
            capture_output=True,
            text=True,
            env=env,
        )

    def archive_dirs(self, change: str) -> list[Path]:
        folder = self.root / "docs" / "openspec" / "changes" / "archive"
        if not folder.is_dir():
            return []
        return sorted(path for path in folder.iterdir() if path.is_dir() and path.name.endswith("-" + change))

    def committed(self) -> list[str]:
        text = git_out(self.root, "show", "--name-only", "--no-renames", "--pretty=format:", "HEAD")
        return [line for line in text.splitlines() if line]

    def prefixes_for(self, change: str, specs: tuple[str, ...] = ()) -> tuple[str, ...]:
        found = [f"docs/openspec/changes/{change}", "docs/openspec/changes/archive"]
        found.extend(f"docs/openspec/specs/{spec}" for spec in specs)
        return tuple(found)

    def assert_invariants(self, before: dict, after: dict, prefixes: tuple[str, ...], *, success: bool) -> None:
        outside = changed_outside(before, after, prefixes)
        self.assertEqual([], outside, f"files outside the change and its specs changed: {outside}")
        before_index = index_map(before["index"])
        after_index = index_map(after["index"])
        for name, meta in before_index.items():
            if allowed(name, prefixes):
                continue
            self.assertEqual(meta, after_index.get(name), f"index entry changed for {name}")
        if not success:
            self.assertEqual(before["head"], after["head"])

    def lint_clean(self, *rels: str) -> None:
        cmd = [str(LINTER), "--no-globs", *[f":{rel}" for rel in rels]]
        result = subprocess.run(cmd, cwd=self.root, capture_output=True, text=True)
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def output(self, result: subprocess.CompletedProcess[str]) -> str:
        return result.stdout + result.stderr

    def _listed_after(self, text: str, heading: str) -> list[str]:
        lines = text.splitlines()
        start = None
        for index, line in enumerate(lines):
            if heading.lower() in line.lower() and line.strip().endswith(":"):
                start = index + 1
                break
        self.assertIsNotNone(start, f"missing {heading} list in:\n{text}")
        found = []
        for line in lines[start:]:
            stripped = line.strip()
            if not stripped:
                if found:
                    break
                continue
            if stripped.endswith(":") and not stripped.startswith("docs/"):
                break
            found.append(stripped.lstrip("-* ").strip())
        return found

    def test_2633_archive_does_not_rewrite_unrelated_markdown(self):
        self.plant_change()
        write(self.root / "docs" / "unrelated.md", "# Unrelated\n\n\nfinding\n")
        write(self.root / ".claude" / "skills" / "demo" / "SKILL.md", "# Skill\n\n\nfinding\n")
        nested = self.root / "framework" / "ai-sdlc"
        nested.mkdir(parents=True)
        git(nested, "init", "-q", "-b", "main")
        git(nested, "config", "user.email", "finish@example.invalid")
        git(nested, "config", "user.name", "finish")
        git(nested, "config", "commit.gpgsign", "false")
        write(nested / "README.md", "# Submodule\n\n\nfinding\n")
        git(nested, "add", "-A")
        git(nested, "commit", "-q", "-m", "chore: nested")
        self.commit_root()
        before = snapshot(self.root)
        result = self.run_finish()
        after = snapshot(self.root)
        self.assertEqual(0, result.returncode, self.output(result))
        self.assert_invariants(before, after, self.prefixes_for("sample-change"), success=True)
        self.assertEqual("# Unrelated\n\n\nfinding\n", (self.root / "docs" / "unrelated.md").read_text(encoding="utf-8"))
        self.assertEqual("# Skill\n\n\nfinding\n", (self.root / ".claude" / "skills" / "demo" / "SKILL.md").read_text(encoding="utf-8"))
        self.assertEqual("# Submodule\n\n\nfinding\n", (nested / "README.md").read_text(encoding="utf-8"))

    def test_modified_and_created_specs_have_no_findings_left(self):
        self.plant_spec("kept-cap", "kept-cap", "Kept holds")
        self.plant_spec("area/nested-cap", "nested-cap", "Nested holds")
        folder = self.plant_change(skip_specs=False)
        write(folder / "specs" / "kept-cap" / "spec.md", DELTA_MODIFIED.format(req="Kept holds") + "\n")
        write(
            folder / "specs" / "area" / "nested-cap" / "spec.md",
            DELTA_MODIFIED.format(req="Nested holds").replace("after the change.", "after the change.   "),
        )
        write(folder / "specs" / "brand-new" / "spec.md", DELTA_ADDED.format(req="New holds") + "\n")
        write(self.root / "docs" / "unrelated.md", "# Unrelated\n\n\nfinding\n")
        self.commit_root()
        before = snapshot(self.root)
        result = self.run_finish()
        after = snapshot(self.root)
        self.assertEqual(0, result.returncode, self.output(result))
        archives = self.archive_dirs("sample-change")
        self.assertEqual(1, len(archives))
        archive_rel = str(archives[0].relative_to(self.root))
        specs = (
            "kept-cap/spec.md",
            "area/nested-cap/spec.md",
            "brand-new/spec.md",
        )
        self.lint_clean(
            *[str(path.relative_to(self.root)) for path in archives[0].rglob("*.md")],
            *[f"docs/openspec/specs/{spec}" for spec in specs],
        )
        committed = self.committed()
        for spec in specs:
            self.assertIn(f"docs/openspec/specs/{spec}", committed)
        self.assert_invariants(
            before,
            after,
            self.prefixes_for("sample-change", ("kept-cap", "area/nested-cap", "brand-new")),
            success=True,
        )

    def test_change_without_specs_commits_only_its_documents(self):
        self.plant_change()
        write(self.root / "docs" / "unrelated.md", "# Unrelated\n\n\nfinding\n")
        self.commit_root()
        before = snapshot(self.root)
        result = self.run_finish()
        after = snapshot(self.root)
        self.assertEqual(0, result.returncode, self.output(result))
        committed = self.committed()
        self.assertTrue(committed)
        for path in committed:
            self.assertTrue(
                path.startswith("docs/openspec/changes/sample-change")
                or path.startswith("docs/openspec/changes/archive/"),
                path,
            )
        self.assert_invariants(before, after, self.prefixes_for("sample-change"), success=True)
        archive = self.archive_dirs("sample-change")[0]
        self.assertNotIn("   \n", (archive / "proposal.md").read_text(encoding="utf-8"))

    def test_pattern_characters_in_a_name_are_literal(self):
        extras = {
            "x*.md": "# Star\n\ntrailing   \n",
            "xother.md": "# Other in change\n\nclean\n",
            "n[o]te (1) {a,b}.md": "# Note\n\ntrailing   \n",
            "!neg.md": "# Neg\n\ntrailing   \n",
        }
        self.plant_change(extra_files=extras)
        write(self.root / "docs" / "xother.md", "# Decoy other\n\ntrailing   \n")
        write(self.root / "docs" / "note (1) {a,b}.md", "# Decoy note\n\ntrailing   \n")
        write(self.root / "docs" / "neg.md", "# Decoy neg\n\ntrailing   \n")
        self.commit_root()
        before = snapshot(self.root)
        result = self.run_finish()
        after = snapshot(self.root)
        self.assertEqual(0, result.returncode, self.output(result))
        archive = self.archive_dirs("sample-change")[0]
        self.assertEqual("# Star\n\ntrailing\n", (archive / "x*.md").read_text(encoding="utf-8"))
        self.assertEqual("# Note\n\ntrailing\n", (archive / "n[o]te (1) {a,b}.md").read_text(encoding="utf-8"))
        self.assertEqual("# Neg\n\ntrailing\n", (archive / "!neg.md").read_text(encoding="utf-8"))
        self.assertEqual("# Other in change\n\nclean\n", (archive / "xother.md").read_text(encoding="utf-8"))
        self.assertEqual("# Decoy other\n\ntrailing   \n", (self.root / "docs" / "xother.md").read_text(encoding="utf-8"))
        self.assert_invariants(before, after, self.prefixes_for("sample-change"), success=True)

    def test_pending_edits_stay_out_of_the_commit(self):
        self.plant_change()
        write(self.root / "docs/openspec/changes/other-change/proposal.md", "# other\n")
        write(
            self.root / "docs/openspec/specs/other-spec/spec.md",
            SPEC_BODY.format(name="other-spec", req="Other holds"),
        )
        write(self.root / "src.py", "print('src')\n")
        self.commit_root()
        write(self.root / "docs/openspec/changes/other-change/proposal.md", "# other staged\n")
        git(self.root, "add", "docs/openspec/changes/other-change/proposal.md")
        write(
            self.root / "docs/openspec/specs/other-spec/spec.md",
            SPEC_BODY.format(name="other-spec", req="Other holds").replace(
                "A capability used only by the archive tests of issue 2633.",
                "A capability used only by the archive tests of issue 2633, edited.",
            ),
        )
        write(self.root / "src.py", "print('src staged then edited')\n")
        git(self.root, "add", "src.py")
        write(self.root / "src.py", "print('src staged then edited again')\n")
        before = snapshot(self.root)
        before_other = (self.root / "docs/openspec/changes/other-change/proposal.md").read_bytes()
        before_spec = (self.root / "docs/openspec/specs/other-spec/spec.md").read_bytes()
        before_src = (self.root / "src.py").read_bytes()
        before_index = index_map(before["index"])
        result = self.run_finish()
        after = snapshot(self.root)
        self.assertEqual(0, result.returncode, self.output(result))
        committed = self.committed()
        self.assertNotIn("docs/openspec/changes/other-change/proposal.md", committed)
        self.assertNotIn("docs/openspec/specs/other-spec/spec.md", committed)
        self.assertNotIn("src.py", committed)
        self.assertEqual(before_other, (self.root / "docs/openspec/changes/other-change/proposal.md").read_bytes())
        self.assertEqual(before_spec, (self.root / "docs/openspec/specs/other-spec/spec.md").read_bytes())
        self.assertEqual(before_src, (self.root / "src.py").read_bytes())
        after_index = index_map(after["index"])
        for name in (
            "docs/openspec/changes/other-change/proposal.md",
            "docs/openspec/specs/other-spec/spec.md",
            "src.py",
        ):
            self.assertEqual(before_index.get(name), after_index.get(name), name)
        self.assert_invariants(before, after, self.prefixes_for("sample-change"), success=True)

    def test_printed_lists_match_the_commit(self):
        self.plant_change()
        self.commit_root()
        before_proposal = (self.root / "docs/openspec/changes/sample-change/proposal.md").read_text(encoding="utf-8")
        result = self.run_finish()
        self.assertEqual(0, result.returncode, self.output(result))
        text = self.output(result)
        committed = self.committed()
        self.assertTrue(committed)
        self.assertIn("Committed", text)
        self.assertIn("Corrected", text)
        printed_committed = self._listed_after(text, "Committed")
        printed_corrected = self._listed_after(text, "Corrected")
        self.assertEqual(sorted(committed), sorted(printed_committed))
        archive = self.archive_dirs("sample-change")[0]
        after_proposal = (archive / "proposal.md").read_text(encoding="utf-8")
        self.assertNotEqual(before_proposal, after_proposal)
        corrected_rel = str((archive / "proposal.md").relative_to(self.root))
        self.assertIn(corrected_rel, printed_corrected)
        for path in printed_corrected:
            self.assertTrue(
                path.startswith("docs/openspec/changes/archive/") or path.startswith("docs/openspec/specs/"),
                path,
            )

    def _failing_fence_repo(self) -> None:
        self.plant_change(extra_files={"fence.md": "# Fence\n\n```\nno language\n```\n"})
        write(self.root / "docs" / "unrelated.md", "# Unrelated\n\n\nfinding\n")
        self.commit_root()

    def test_uncorrectable_finding_fails_and_commits_nothing(self):
        self._failing_fence_repo()
        before = snapshot(self.root)
        result = self.run_finish()
        after = snapshot(self.root)
        text = self.output(result)
        self.assertNotEqual(0, result.returncode, text)
        self.assertIn("fence.md", text)
        self.assertIn("MD040", text)
        self.assertEqual(before["head"], after["head"])
        self.assertEqual("# Unrelated\n\n\nfinding\n", (self.root / "docs" / "unrelated.md").read_text(encoding="utf-8"))
        self.assert_invariants(before, after, self.prefixes_for("sample-change"), success=False)

    def test_rerun_after_manual_correction_makes_one_commit(self):
        self._failing_fence_repo()
        original = snapshot(self.root)
        first = self.run_finish()
        self.assertNotEqual(0, first.returncode, self.output(first))
        archives = self.archive_dirs("sample-change")
        self.assertEqual(1, len(archives))
        write(archives[0] / "fence.md", "# Fence\n\n```text\nno language\n```\n")
        before = snapshot(self.root)
        second = self.run_finish()
        after = snapshot(self.root)
        self.assertEqual(0, second.returncode, self.output(second))
        self.assertEqual(1, int(git_out(self.root, "rev-list", "--count", f"{before['head']}..HEAD").strip()))
        self.assertEqual(1, len(self.archive_dirs("sample-change")))
        self.assert_invariants(original, after, self.prefixes_for("sample-change"), success=True)
        third = self.run_finish()
        self.assertEqual(0, third.returncode, self.output(third))
        self.assertEqual(after["head"], git_out(self.root, "rev-parse", "HEAD").strip())
        self.assertEqual(1, len(self.archive_dirs("sample-change")))

    def test_rerun_after_the_correction_was_staged_makes_one_commit(self):
        self._failing_fence_repo()
        original = snapshot(self.root)
        first = self.run_finish()
        self.assertNotEqual(0, first.returncode, self.output(first))
        archives = self.archive_dirs("sample-change")
        write(archives[0] / "fence.md", "# Fence\n\n```text\nno language\n```\n")
        git(self.root, "add", "-A")
        before_head = git_out(self.root, "rev-parse", "HEAD").strip()
        result = self.run_finish()
        after = snapshot(self.root)
        self.assertEqual(0, result.returncode, self.output(result))
        self.assertEqual(1, int(git_out(self.root, "rev-list", "--count", f"{before_head}..HEAD").strip()))
        committed = self.committed()
        self.assertTrue(any(path.startswith("docs/openspec/changes/sample-change/") for path in committed))
        self.assertTrue(any(path.startswith("docs/openspec/changes/archive/") for path in committed))
        self.assertEqual(1, len(self.archive_dirs("sample-change")))
        self.assertFalse((self.root / "docs/openspec/changes/sample-change").exists())
        self.assert_invariants(original, after, self.prefixes_for("sample-change"), success=True)

    def test_rerun_after_a_refused_commit_makes_one_commit(self):
        self.plant_change()
        write(self.root / "docs" / "unrelated.md", "# Unrelated\n\n\nfinding\n")
        self.commit_root()
        hook = self.root / ".git" / "hooks" / "pre-commit"
        write(hook, "#!/bin/sh\necho refused >&2\nexit 1\n")
        hook.chmod(0o755)
        git(self.root, "config", "--unset", "core.hooksPath")
        before_head = git_out(self.root, "rev-parse", "HEAD").strip()
        original = snapshot(self.root)
        first = self.run_finish()
        self.assertNotEqual(0, first.returncode, self.output(first))
        self.assertEqual(before_head, git_out(self.root, "rev-parse", "HEAD").strip())
        hook.unlink()
        result = self.run_finish()
        after = snapshot(self.root)
        self.assertEqual(0, result.returncode, self.output(result))
        self.assertEqual(1, int(git_out(self.root, "rev-list", "--count", f"{before_head}..HEAD").strip()))
        committed = self.committed()
        self.assertTrue(any(path.startswith("docs/openspec/changes/sample-change/") for path in committed))
        self.assertTrue(any(path.startswith("docs/openspec/changes/archive/") for path in committed))
        self.assertEqual(1, len(self.archive_dirs("sample-change")))
        self.assert_invariants(original, after, self.prefixes_for("sample-change"), success=True)

    def test_link_to_the_old_place_stops_and_leaves_the_document(self):
        self.plant_change()
        link_doc = self.root / "docs" / "200-architecture" / "202-ADR" / "ADR-033.md"
        write(
            link_doc,
            "# ADR\n\n\n[change](../../openspec/changes/sample-change/proposal.md)\n",
        )
        self.commit_root()
        before = snapshot(self.root)
        before_doc = link_doc.read_bytes()
        result = self.run_finish()
        after = snapshot(self.root)
        text = self.output(result)
        self.assertNotEqual(0, result.returncode, text)
        self.assertIn("ADR-033.md", text)
        self.assertEqual(before_doc, link_doc.read_bytes())
        self.assertEqual(before["head"], after["head"])
        self.assert_invariants(before, after, self.prefixes_for("sample-change"), success=False)

    def test_full_copy_of_the_repository(self):
        dest = Path(tempfile.mkdtemp(prefix="finish-clone-"))
        self.addCleanup(shutil.rmtree, dest, ignore_errors=True)
        clone = dest / "notaire"
        subprocess.run(
            ["git", "clone", "--shared", str(REPO_ROOT), str(clone)],
            check=True,
            capture_output=True,
            text=True,
        )
        git(clone, "config", "user.email", "finish@example.invalid")
        git(clone, "config", "user.name", "finish")
        git(clone, "config", "commit.gpgsign", "false")
        git(clone, "config", "core.hooksPath", "/dev/null")
        node_modules = clone / "frontend" / "node_modules"
        if node_modules.exists() or node_modules.is_symlink():
            if node_modules.is_symlink() or node_modules.is_file():
                node_modules.unlink()
            else:
                shutil.rmtree(node_modules)
        node_modules.parent.mkdir(parents=True, exist_ok=True)
        os.symlink(REPO_ROOT / "frontend" / "node_modules", node_modules)
        self.root = clone
        self.plant_spec("kept-cap", "kept-cap", "Kept holds")
        folder = self.plant_change("sample-full-copy", skip_specs=False)
        write(folder / "specs" / "kept-cap" / "spec.md", DELTA_MODIFIED.format(req="Kept holds"))
        write(folder / "specs" / "brand-new" / "spec.md", DELTA_ADDED.format(req="New holds"))
        git(clone, "add", "--", "docs/openspec/changes/sample-full-copy", "docs/openspec/specs/kept-cap")
        git(clone, "commit", "-q", "-m", "chore: sample change")
        before = snapshot(clone)
        result = self.run_finish("sample-full-copy")
        after = snapshot(clone)
        self.assertEqual(0, result.returncode, self.output(result))
        prefixes = self.prefixes_for("sample-full-copy", ("kept-cap", "brand-new"))
        self.assert_invariants(before, after, prefixes, success=True)
        status = git_out(clone, "status", "--porcelain")
        leftover = [
            line
            for line in status.splitlines()
            if line and "frontend/node_modules" not in line and "node_modules" not in line
        ]
        self.assertEqual([], leftover, leftover)
        committed = self.committed()
        self.assertTrue(committed)
        for path in committed:
            self.assertTrue(allowed(path, prefixes), path)

    def test_symbolic_link_in_the_change_stops_and_is_named(self):
        folder = self.plant_change()
        target = self.root / "outside-target.md"
        write(target, "# Target\n\ntrailing   \n")
        os.symlink("../../../../outside-target.md", folder / "link.md")
        self.commit_root()
        before_target = target.read_bytes()
        before = snapshot(self.root)
        result = self.run_finish()
        after = snapshot(self.root)
        text = self.output(result)
        self.assertNotEqual(0, result.returncode, text)
        self.assertIn("link.md", text)
        self.assertEqual(before_target, target.read_bytes())
        self.assertTrue((self.root / "docs/openspec/changes/sample-change").is_dir())
        self.assertEqual(before["head"], after["head"])
        self.assertEqual([], self.archive_dirs("sample-change"))
        self.assert_invariants(before, after, (), success=False)

    def test_archived_links_open_from_the_archive(self):
        write(self.root / "CONSTITUTION.md", "# Constitution\n")
        write(self.root / "docs" / "openspec" / "specs" / "docs-quality" / "spec.md", "# Spec\n")
        folder = self.plant_change()
        write(
            folder / "proposal.md",
            PROPOSAL
            + "\n> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n"
            + "See [spec](../../specs/docs-quality/spec.md) and [design](design.md).\n",
        )
        self.commit_root()
        before = snapshot(self.root)
        result = self.run_finish()
        after = snapshot(self.root)
        self.assertEqual(0, result.returncode, self.output(result))
        archives = self.archive_dirs("sample-change")
        self.assertEqual(1, len(archives))
        proposal = archives[0] / "proposal.md"
        text = proposal.read_text(encoding="utf-8")
        for target in (
            match.group(1)
            for match in __import__("re").finditer(r"\[[^\]]*\]\(([^)]+)\)", text)
        ):
            if "://" in target or target.startswith("#"):
                continue
            opened = (proposal.parent / target).resolve()
            self.assertTrue(opened.exists(), f"{proposal}: {target}")
        self.assert_invariants(before, after, self.prefixes_for("sample-change"), success=True)


if __name__ == "__main__":
    unittest.main()
