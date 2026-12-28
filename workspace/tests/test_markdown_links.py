#!/usr/bin/env python3
"""Guards #2628: every relative Markdown link opens a tracked file, and repair keeps it so.

The module under test is workspace/sdlc/markdown_links.py. These tests fail until
that module exists and implements the check, the repair and the plain-text step.
"""

from __future__ import annotations

import importlib.util
import io
import os
import random
import re
import shutil
import subprocess
import sys
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path
from urllib.parse import unquote

REPO_ROOT = Path(__file__).resolve().parents[2]
MODULE = REPO_ROOT / "workspace" / "sdlc" / "markdown_links.py"
CHECK = REPO_ROOT / "docs" / "tests" / "test_docs_links.py"

for _var in [v for v in os.environ if v.startswith("GIT_")]:
    del os.environ[_var]


def load_links():
    if not MODULE.is_file():
        raise AssertionError(
            "workspace/sdlc/markdown_links.py is missing; the check, the repair "
            "and the two commands cannot share one reader until it exists"
        )
    spec = importlib.util.spec_from_file_location("markdown_links", MODULE)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


def write(path: Path, text: str | bytes) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    if isinstance(text, bytes):
        path.write_bytes(text)
    else:
        path.write_text(text, encoding="utf-8")


def git(root: Path, *args: str, check: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["git", "-C", str(root), *args],
        check=check,
        capture_output=True,
        text=True,
    )


def init_repo(root: Path) -> None:
    git(root, "init", "-q", "-b", "main")
    git(root, "config", "user.email", "links@example.invalid")
    git(root, "config", "user.name", "links")
    git(root, "config", "commit.gpgsign", "false")
    git(root, "config", "core.hooksPath", "/dev/null")


def commit_all(root: Path, message: str = "chore: root") -> None:
    git(root, "add", "-A")
    git(root, "commit", "-q", "-m", message)


def tracked_paths(root: Path) -> set[str]:
    raw = git(root, "ls-files", "-z").stdout
    return {item for item in raw.split("\0") if item}


def resolve_from(document: str, target: str) -> str | None:
    cleaned = unquote(target.split("#", 1)[0].split("?", 1)[0])
    if cleaned.startswith("<") and cleaned.endswith(">"):
        cleaned = cleaned[1:-1]
    if not cleaned or cleaned.startswith("#"):
        return None
    if re.match(r"^[A-Za-z][A-Za-z0-9+.-]*:", cleaned) or cleaned.startswith("//"):
        return None
    parts: list[str] = []
    start = Path(document).parent.as_posix()
    combined = cleaned if cleaned.startswith("/") else f"{start}/{cleaned}" if start != "." else cleaned
    for part in combined.split("/"):
        if part in ("", "."):
            continue
        if part == "..":
            if not parts:
                return ""
            parts.pop()
            continue
        parts.append(part)
    return "/".join(parts)


def target_opens(root: Path, document: str, target: str, tracked: set[str] | None = None) -> bool:
    resolved = resolve_from(document, target)
    if resolved is None:
        return True
    if resolved == "":
        return False
    names = tracked if tracked is not None else tracked_paths(root)
    if resolved in names:
        return True
    prefix = resolved.rstrip("/") + "/"
    return any(name.startswith(prefix) for name in names)


def strip_targets(text: str) -> str:
    text = re.sub(r"(!?\[[^\]]*\]\()([^)]+)(\))", r"\1\3", text)
    text = re.sub(r"(?m)^(\s*\[[^\]]+\]:\s*)\S+", r"\1", text)
    text = re.sub(r"""(?i)(\s(?:href|src)\s*=\s*["'])([^"']+)(["'])""", r"\1\3", text)
    return text


class MarkdownLinksTest(unittest.TestCase):
    def setUp(self):
        raw = tempfile.mkdtemp(prefix="markdown-links-")
        self.addCleanup(shutil.rmtree, raw, ignore_errors=True)
        self.root = Path(raw)
        init_repo(self.root)
        write(self.root / "CONSTITUTION.md", "# Constitution\n")
        write(self.root / "docs" / "README.md", "# Docs\n")

    def module(self):
        return load_links()

    def finish_repo(self) -> None:
        commit_all(self.root)

    def check(self, **kwargs):
        return self.module().check(self.root, **kwargs)

    def repair(self, *paths: str, dry_run: bool = False):
        return self.module().repair(self.root, paths=list(paths) or None, dry_run=dry_run)

    def run_cli(self, *args: str) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            [sys.executable, str(MODULE), *args],
            cwd=self.root,
            capture_output=True,
            text=True,
        )

    def archive_doc(self, change: str, name: str, body: str, stamp: str = "2026-11-06") -> Path:
        path = self.root / "docs" / "openspec" / "changes" / "archive" / f"{stamp}-{change}" / name
        write(path, body)
        return path

    def test_constitution_links_one_or_two_folders_short_open_the_root_file(self):
        one_short = self.archive_doc(
            "one-short",
            "proposal.md",
            "> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n",
        )
        two_short = self.archive_doc(
            "two-short",
            "proposal.md",
            "> Governed by [CONSTITUTION.md](../../../CONSTITUTION.md).\n",
            stamp="2026-10-01",
        )
        already = self.archive_doc(
            "already-right",
            "proposal.md",
            "> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md).\n",
            stamp="2026-12-27",
        )
        before_right = already.read_text(encoding="utf-8")
        self.finish_repo()
        self.repair()
        tracked = tracked_paths(self.root)
        for path in (one_short, two_short, already):
            text = path.read_text(encoding="utf-8")
            match = re.search(r"\[CONSTITUTION\.md\]\(([^)]+)\)", text)
            self.assertIsNotNone(match, path)
            rel = path.relative_to(self.root).as_posix()
            self.assertTrue(
                target_opens(self.root, rel, match.group(1), tracked),
                f"{rel} -> {match.group(1)}",
            )
            resolved = resolve_from(rel, match.group(1))
            self.assertEqual("CONSTITUTION.md", resolved)
        self.assertEqual(before_right, already.read_text(encoding="utf-8"))

    def test_a_link_that_opens_is_never_changed(self):
        rng = random.Random(2628)
        documents = []
        for depth in range(0, 6):
            folder = self.root.joinpath(*(["docs"] + [f"d{i}" for i in range(depth)]))
            target = "../" * (depth + 1) + "CONSTITUTION.md" if depth else "../CONSTITUTION.md"
            if depth == 0:
                target = "../CONSTITUTION.md"
            body = f"See [CONSTITUTION.md]({target}) and [docs]({'../' * depth}README.md).\n"
            path = folder / f"note-{depth}.md"
            write(path, body)
            documents.append((path, body))
        self.finish_repo()
        self.repair()
        for path, body in documents:
            self.assertEqual(body, path.read_text(encoding="utf-8"), path)

    def test_plain_text_keeps_the_words_and_prints_document_and_old_target(self):
        document = "docs/gone.md"
        write(
            self.root / document,
            "Read [TEST_STRATEGY.md](missing/TEST_STRATEGY.md) for the current version.\n",
        )
        self.finish_repo()
        result = self.module().plain_text(self.root, document, 1, "missing/TEST_STRATEGY.md")
        text = (self.root / document).read_text(encoding="utf-8")
        self.assertIn("TEST_STRATEGY.md", text)
        self.assertNotIn("](missing/TEST_STRATEGY.md)", text)
        printed = result if isinstance(result, str) else str(result)
        self.assertIn(document, printed)
        self.assertIn("missing/TEST_STRATEGY.md", printed)

    def test_plain_text_refuses_a_link_that_opens(self):
        document = "docs/open.md"
        write(document_path := self.root / document, "See [CONSTITUTION.md](../CONSTITUTION.md).\n")
        self.finish_repo()
        before = document_path.read_text(encoding="utf-8")
        module = self.module()
        with self.assertRaises(Exception):
            module.plain_text(self.root, document, 1, "../CONSTITUTION.md")
        self.assertEqual(before, document_path.read_text(encoding="utf-8"))

    def test_repair_changes_only_link_targets(self):
        rng = random.Random(18)
        paths = []
        for depth in range(1, 5):
            folder = self.root / "docs" / "openspec" / "changes" / "archive" / f"2026-01-0{depth}-gen"
            short = "../" * (3 + rng.randint(0, 1)) + "CONSTITUTION.md"
            body = (
                f"# Title {depth}\n\n"
                f"Keep this sentence. [CONSTITUTION.md]({short}) stays named.\n"
                f"A working link: [docs]({'../' * 4}README.md).\n"
            )
            path = folder / "proposal.md"
            write(path, body)
            paths.append(path)
        self.finish_repo()
        before = {path: path.read_text(encoding="utf-8") for path in paths}
        self.repair()
        for path in paths:
            after = path.read_text(encoding="utf-8")
            self.assertEqual(strip_targets(before[path]), strip_targets(after), path)

    def test_dry_run_shows_the_changes_and_writes_nothing(self):
        path = self.archive_doc(
            "dry",
            "proposal.md",
            "> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n",
        )
        self.finish_repo()
        before = path.read_bytes()
        result = self.repair(dry_run=True)
        self.assertEqual(before, path.read_bytes())
        shown = result if isinstance(result, str) else str(result)
        self.assertIn("CONSTITUTION.md", shown)

    def test_a_second_repair_changes_no_file(self):
        path = self.archive_doc(
            "twice",
            "proposal.md",
            "> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n"
            "See [docs](../../../../README.md).\n",
        )
        self.finish_repo()
        self.repair()
        after_first = path.read_bytes()
        self.repair()
        self.assertEqual(after_first, path.read_bytes())

    def test_no_match_is_left_and_listed(self):
        path = self.root / "docs" / "orphan.md"
        write(path, "See [gone](nowhere/gone-file.md).\n")
        self.finish_repo()
        before = path.read_text(encoding="utf-8")
        result = self.repair()
        self.assertEqual(before, path.read_text(encoding="utf-8"))
        listed = result if isinstance(result, str) else str(result)
        self.assertIn("docs/orphan.md", listed)
        self.assertIn("nowhere/gone-file.md", listed)

    def test_several_matches_are_left_and_listed_with_candidates(self):
        write(self.root / "docs" / "a" / "shared" / "note.md", "# A\n")
        write(self.root / "docs" / "b" / "shared" / "note.md", "# B\n")
        path = self.root / "docs" / "from.md"
        write(path, "See [note](shared/note.md).\n")
        self.finish_repo()
        before = path.read_text(encoding="utf-8")
        result = self.repair()
        self.assertEqual(before, path.read_text(encoding="utf-8"))
        listed = result if isinstance(result, str) else str(result)
        self.assertIn("docs/from.md", listed)
        self.assertIn("docs/a/shared/note.md", listed)
        self.assertIn("docs/b/shared/note.md", listed)

    def test_a_same_name_match_is_only_a_candidate(self):
        path = self.root / "docs" / "name-only.md"
        write(path, "See [constitution](old/CONSTITUTION.md).\n")
        self.finish_repo()
        before = path.read_text(encoding="utf-8")
        result = self.repair()
        self.assertEqual(before, path.read_text(encoding="utf-8"))
        listed = result if isinstance(result, str) else str(result)
        self.assertIn("CONSTITUTION.md", listed)
        self.assertIn("docs/name-only.md", listed)

    def test_moving_or_deleting_a_linked_file_breaks_the_link(self):
        write(self.root / "docs" / "target.md", "# Target\n")
        write(self.root / "docs" / "reader.md", "See [target](target.md).\n")
        write(self.root / "docs" / "other.md", "# Other\n")
        write(self.root / "docs" / "reader-del.md", "See [other](other.md).\n")
        self.finish_repo()
        git(self.root, "mv", "docs/target.md", "docs/moved.md")
        git(self.root, "rm", "-q", "docs/other.md")
        commit_all(self.root, "chore: move and delete")
        result = self.check()
        broken = getattr(result, "broken", result)
        listed = str(broken)
        self.assertIn("docs/reader.md", listed)
        self.assertIn("docs/reader-del.md", listed)

    def test_case_difference_outside_and_untracked_targets_are_broken(self):
        write(self.root / "docs" / "ReadMe.md", "# Mixed\n")
        write(self.root / "docs" / "case.md", "See [readme](readme.md).\n")
        write(self.root / "docs" / "outside.md", "See [out](../../outside.md).\n")
        write(self.root / "docs" / "untracked.md", "See [ghost](ghost.md).\n")
        write(self.root / "docs" / "ghost.md", "# Ghost\n")
        git(self.root, "add", "CONSTITUTION.md", "docs/README.md", "docs/ReadMe.md",
            "docs/case.md", "docs/outside.md", "docs/untracked.md")
        git(self.root, "commit", "-q", "-m", "chore: tracked")
        result = self.check()
        listed = str(getattr(result, "broken", result))
        with self.subTest("case"):
            self.assertIn("docs/case.md", listed)
        with self.subTest("outside"):
            self.assertIn("docs/outside.md", listed)
        with self.subTest("untracked"):
            self.assertIn("docs/untracked.md", listed)

    def test_addresses_anchors_and_code_are_not_links(self):
        write(
            self.root / "docs" / "skip.md",
            "Web [site](https://example.invalid/x) and [mail](mailto:a@example.invalid).\n"
            "Same page [here](#section).\n"
            "Protocol [rel](//example.invalid/x).\n"
            "Inline `[example](missing-inline.md)`.\n"
            "<!-- [comment](missing-comment.md) -->\n"
            "```\n[fence](missing-fence.md)\n```\n",
        )
        self.finish_repo()
        result = self.check()
        broken = list(getattr(result, "broken", []))
        self.assertEqual([], broken)

    def test_spaces_accents_titles_and_parentheses_resolve(self):
        write(self.root / "docs" / "my file.md", "# Space\n")
        write(self.root / "docs" / "café.md", "# Accent\n")
        write(self.root / "docs" / "paren(1).md", "# Paren\n")
        write(
            self.root / "docs" / "names.md",
            "See [space](my file.md) and [encoded](my%20file.md).\n"
            "See [accent](café.md).\n"
            "See [paren](paren(1).md).\n"
            'See [titled](my file.md "a title").\n'
            "See [angled](<my file.md>).\n",
        )
        self.finish_repo()
        result = self.check()
        self.assertEqual([], list(getattr(result, "broken", [])))

    def test_html_and_reference_links_are_read(self):
        write(self.root / "docs" / "ok.md", "# Ok\n")
        write(
            self.root / "docs" / "html.md",
            'Open <a href="ok.md">ok</a> and <img src="missing.png">.\n'
            "Also [ref][r].\n\n"
            "[r]: missing-ref.md\n",
        )
        self.finish_repo()
        listed = str(getattr(self.check(), "broken", []))
        self.assertIn("missing.png", listed)
        self.assertIn("missing-ref.md", listed)
        self.assertNotIn("ok.md", listed)

    def test_no_document_fails(self):
        empty = Path(tempfile.mkdtemp(prefix="markdown-empty-"))
        self.addCleanup(shutil.rmtree, empty, ignore_errors=True)
        init_repo(empty)
        write(empty / "README.txt", "no markdown\n")
        commit_all(empty)
        result = self.module().check(empty)
        self.assertFalse(getattr(result, "ok", True))
        message = str(result)
        self.assertRegex(message.lower(), r"no document|no markdown|empty")

    def test_an_unreadable_document_fails_by_name(self):
        write(self.root / "docs" / "binary.md", b"\xff\xfe not utf-8")
        write(self.root / "docs" / "present.md", "# Present\n")
        self.finish_repo()
        (self.root / "docs" / "present.md").unlink()
        result = self.check()
        self.assertFalse(getattr(result, "ok", True))
        message = str(result)
        with self.subTest("utf-8"):
            self.assertIn("docs/binary.md", message)
        with self.subTest("missing"):
            self.assertIn("docs/present.md", message)

    def test_the_named_repair_command_corrects_a_change_archived_by_hand(self):
        for committed in (False, True):
            with self.subTest(committed=committed):
                raw = tempfile.mkdtemp(prefix="markdown-hand-")
                self.addCleanup(shutil.rmtree, raw, ignore_errors=True)
                root = Path(raw)
                init_repo(root)
                write(root / "CONSTITUTION.md", "# Constitution\n")
                folder = root / "docs" / "openspec" / "changes" / "archive" / "2026-12-28-hand"
                write(
                    folder / "proposal.md",
                    "> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n",
                )
                git(root, "add", "CONSTITUTION.md")
                git(root, "commit", "-q", "-m", "chore: root")
                if committed:
                    commit_all(root, "chore: archive by hand")
                module = self.module()
                failed = module.check(root)
                self.assertFalse(getattr(failed, "ok", True), str(failed))
                message = str(failed)
                self.assertIn("proposal.md", message)
                self.assertIn("markdown_links.py repair", message)
                command = None
                for line in message.splitlines():
                    if "markdown_links.py repair" in line:
                        command = line.strip()
                        break
                self.assertIsNotNone(command, message)
                parts = command.split()
                if parts[0] == "python3":
                    parts[0] = sys.executable
                repaired = subprocess.run(
                    parts,
                    cwd=root,
                    capture_output=True,
                    text=True,
                )
                self.assertEqual(0, repaired.returncode, repaired.stdout + repaired.stderr)
                text = (folder / "proposal.md").read_text(encoding="utf-8")
                self.assertIn("../../../../../CONSTITUTION.md", text)
                self.assertTrue(getattr(module.check(root), "ok", False))

    def test_links_into_a_missing_submodule_are_not_verified(self):
        sub = Path(tempfile.mkdtemp(prefix="markdown-sub-"))
        self.addCleanup(shutil.rmtree, sub, ignore_errors=True)
        init_repo(sub)
        write(sub / "README.md", "# Sub\n")
        commit_all(sub)
        git(self.root, "-c", "protocol.file.allow=always", "submodule", "add", str(sub), "vendor")
        write(self.root / "docs" / "into-sub.md", "See [sub](../vendor/README.md).\n")
        self.finish_repo()
        git(self.root, "submodule", "deinit", "-f", "vendor")
        result = self.check()
        listed = str(getattr(result, "not_verified", result))
        self.assertIn("docs/into-sub.md", listed)
        self.assertNotIn("docs/into-sub.md", str(getattr(result, "broken", [])))

    def test_the_verdict_is_the_same_with_and_without_submodules(self):
        write(self.root / "docs" / "broken.md", "See [gone](gone.md).\n")
        sub = Path(tempfile.mkdtemp(prefix="markdown-sub2-"))
        self.addCleanup(shutil.rmtree, sub, ignore_errors=True)
        init_repo(sub)
        write(sub / "README.md", "# Sub\n")
        commit_all(sub)
        git(self.root, "-c", "protocol.file.allow=always", "submodule", "add", str(sub), "vendor")
        write(self.root / "docs" / "into-sub.md", "See [sub](../vendor/README.md).\n")
        self.finish_repo()
        with_sub = self.check()
        git(self.root, "submodule", "deinit", "-f", "vendor")
        without = self.check()
        self.assertEqual(
            [item for item in getattr(with_sub, "broken", []) if "into-sub" not in str(item)],
            [item for item in getattr(without, "broken", []) if "into-sub" not in str(item)],
        )
        self.assertIn("docs/broken.md", str(getattr(without, "broken", [])))

    def test_repair_never_writes_through_a_symbolic_link(self):
        outside = Path(tempfile.mkdtemp(prefix="markdown-outside-"))
        self.addCleanup(shutil.rmtree, outside, ignore_errors=True)
        victim = outside / "victim.md"
        write(victim, "> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n")
        before = victim.read_bytes()
        link = self.root / "docs" / "openspec" / "changes" / "archive" / "2026-11-06-link" / "proposal.md"
        link.parent.mkdir(parents=True, exist_ok=True)
        link.symlink_to(victim)
        write(self.root / "CONSTITUTION.md", "# Constitution\n")
        git(self.root, "add", "-A")
        git(self.root, "commit", "-q", "-m", "chore: symlink")
        self.repair()
        self.assertEqual(before, victim.read_bytes())

    def test_unusual_file_names_are_literal(self):
        write(self.root / "docs" / "-dash.md", "See [c](../CONSTITUTION.md).\n")
        write(self.root / "docs" / "file with spaces.md", "See [c](../CONSTITUTION.md).\n")
        self.finish_repo()
        result = self.check()
        self.assertTrue(getattr(result, "ok", False), str(result))
        broken_link = self.root / "docs" / "-also.md"
        write(broken_link, "See [gone](missing.md).\n")
        git(self.root, "add", "--", "docs/-also.md")
        listed = str(getattr(self.check(), "broken", []))
        self.assertIn("docs/-also.md", listed)

    def test_archives_skipped_is_the_bug(self):
        self.archive_doc(
            "skipped",
            "proposal.md",
            "> Governed by [CONSTITUTION.md](../../../../CONSTITUTION.md).\n",
        )
        self.finish_repo()
        result = self.check()
        self.assertFalse(getattr(result, "ok", True), str(result))
        self.assertIn("archive", str(getattr(result, "broken", result)))

    def test_a_file_name_with_a_space_cut_short_is_the_bug(self):
        write(self.root / "docs" / "my file.md", "# Space\n")
        write(self.root / "docs" / "space-link.md", "See [space](my file.md).\n")
        self.finish_repo()
        result = self.check()
        self.assertEqual([], list(getattr(result, "broken", [])))
        self.assertGreaterEqual(getattr(result, "links_read", 0), 1)

    def test_inline_code_read_as_a_link_is_the_bug(self):
        write(self.root / "docs" / "code.md", "Use `[text](missing.md)` as the example.\n")
        self.finish_repo()
        result = self.check()
        self.assertEqual([], list(getattr(result, "broken", [])))

    def test_undecodable_bytes_ignored_is_the_bug(self):
        write(self.root / "docs" / "bad.md", b"\xff\xfe")
        self.finish_repo()
        result = self.check()
        self.assertFalse(getattr(result, "ok", True))
        self.assertIn("docs/bad.md", str(result))

    def test_check_counts_match_invariants_i1_and_i2(self):
        write(self.root / "docs" / "ok.md", "See [c](../CONSTITUTION.md).\n")
        write(self.root / "docs" / "bad.md", "See [g](gone.md).\n")
        self.finish_repo()
        result = self.check()
        listed = [name for name in tracked_paths(self.root) if name.endswith(".md")]
        markdown_symlinks = [
            name for name in listed if (self.root / name).is_symlink()
        ]
        self.assertEqual(
            getattr(result, "documents_read") + len(markdown_symlinks),
            len(listed),
        )
        self.assertEqual(
            getattr(result, "links_read"),
            getattr(result, "links_open")
            + len(getattr(result, "broken"))
            + len(getattr(result, "exempt"))
            + len(getattr(result, "not_verified")),
        )


if __name__ == "__main__":
    unittest.main()
