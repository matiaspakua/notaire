#!/usr/bin/env python3
"""
Guards issue #921 / CU76 and #2628: every relative Markdown link in every tracked
document opens a file that exists.

External URLs are not fetched (slow and flaky in CI). Every exemption covers one
link and carries a reason and an issue.

Run with: python3 docs/tests/test_docs_links.py
"""
import importlib.util
import re
import subprocess
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
MODULE = REPO_ROOT / "workspace" / "sdlc" / "markdown_links.py"
PREFLIGHT = REPO_ROOT / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh"
EXEMPTIONS = [
    {
        "document": "docs/openspec/changes/archive/2026-11-06-docs-2033-multipr-changelog-no-auto-close/design.md",
        "target": "url",
        "reason": "The sentence explains how a link of that form is written; archived text is not rewritten.",
        "issue": 2628,
    },
]


def load_links():
    if not MODULE.is_file():
        raise AssertionError(
            "workspace/sdlc/markdown_links.py is missing; the check cannot read "
            "every tracked document until that module exists"
        )
    spec = importlib.util.spec_from_file_location("markdown_links", MODULE)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


def git_markdown_paths() -> list[str]:
    raw = subprocess.check_output(["git", "-C", str(REPO_ROOT), "ls-files", "-z", "--", "*.md"])
    return [item.decode("utf-8") for item in raw.split(b"\0") if item]


def scan_broken_links() -> list[tuple[str, int, str]]:
    module = load_links()
    result = module.check(REPO_ROOT)
    broken = []
    for item in result.broken:
        match = re.match(r"^(.*):(\d+) -> (.*)$", str(item))
        if match:
            broken.append((match.group(1), int(match.group(2)), match.group(3)))
        else:
            broken.append((str(item), 0, str(item)))
    return broken


class DocumentationLinksTest(unittest.TestCase):
    def test_relative_links_resolve(self):
        module = load_links()
        result = module.check(REPO_ROOT)
        self.assertTrue(result.ok, str(result))
        self.assertEqual([], list(result.broken))

    def test_exemptions_are_still_needed_and_explained(self):
        module = load_links()
        result = module.check(REPO_ROOT, exemptions=EXEMPTIONS)
        self.assertTrue(result.ok, str(result))
        self.assertEqual(len(EXEMPTIONS), len(result.exempt))
        for exemption in EXEMPTIONS:
            with self.subTest(exemption=exemption["document"]):
                self.assertTrue(str(exemption.get("reason") or "").strip())
                self.assertTrue(exemption.get("issue"))
                self.assertTrue(
                    any(exemption["document"] in item and exemption["target"] in item for item in result.exempt),
                    exemption,
                )

    def test_audit_reports_exist_and_are_linked_from_the_development_index(self):
        # The current audit (#2067) and the one it re-checks (#921) both stay reachable.
        index = (REPO_ROOT / "docs" / "README.md").read_text(encoding="utf-8")
        for name in ("DOCUMENTATION-AUDIT-2026-11.md", "DOCUMENTATION-AUDIT-2026-10.md"):
            self.assertTrue((REPO_ROOT / "docs" / "300-development" / name).is_file(), name)
            self.assertIn(name, index)


class EveryTrackedDocumentTest(unittest.TestCase):
    def test_every_tracked_document_is_read_and_no_link_is_broken(self):
        broken = scan_broken_links()
        listing = "\n".join(f"{doc}:{line} -> {target}" for doc, line, target in broken)
        self.assertEqual(
            [],
            broken,
            "broken relative links (archives included):\n" + listing,
        )
        module = load_links()
        result = module.check(REPO_ROOT)
        listed = git_markdown_paths()
        markdown_symlinks = [name for name in listed if (REPO_ROOT / name).is_symlink()]
        self.assertEqual(
            result.documents_read + len(markdown_symlinks),
            len(listed),
            "I1: documents read plus Markdown symbolic links equal the Markdown paths git lists",
        )
        self.assertEqual(
            result.links_read,
            result.links_open + len(result.broken) + len(result.exempt) + len(result.not_verified),
            "I2: links read equal those that open plus broken plus exempt plus not verified",
        )
        self.assertEqual([], list(result.broken))
        self.assertGreater(result.documents_read, 0)

    def test_a_failure_names_document_line_target_and_repair_command(self):
        module = load_links()
        import tempfile
        import shutil

        for kind, folder in (
            ("active", "docs/openspec/changes/live-change"),
            ("archived", "docs/openspec/changes/archive/2026-12-28-live-change"),
        ):
            with self.subTest(kind=kind):
                raw = tempfile.mkdtemp(prefix="docs-links-")
                self.addCleanup(shutil.rmtree, raw, ignore_errors=True)
                root = Path(raw)
                subprocess.run(["git", "-C", str(root), "init", "-q", "-b", "main"], check=True)
                subprocess.run(["git", "-C", str(root), "config", "user.email", "t@example.invalid"], check=True)
                subprocess.run(["git", "-C", str(root), "config", "user.name", "t"], check=True)
                subprocess.run(["git", "-C", str(root), "config", "commit.gpgsign", "false"], check=True)
                (root / "CONSTITUTION.md").write_text("# C\n", encoding="utf-8")
                doc = root / folder / "proposal.md"
                doc.parent.mkdir(parents=True, exist_ok=True)
                doc.write_text("See [missing](no-such-file.md).\n", encoding="utf-8")
                subprocess.run(["git", "-C", str(root), "add", "-A"], check=True)
                subprocess.run(["git", "-C", str(root), "commit", "-q", "-m", "chore: root"], check=True)
                result = module.check(root)
                message = str(result)
                self.assertFalse(getattr(result, "ok", True), message)
                self.assertIn("proposal.md", message)
                self.assertRegex(message, r":1\b|line 1")
                self.assertIn("no-such-file.md", message)
                self.assertIn("markdown_links.py repair", message)

    def test_the_gate_runs_this_check_in_every_mode(self):
        text = PREFLIGHT.read_text(encoding="utf-8")
        self.assertIn("docs/tests", text)
        self.assertIn("lane scripts lane_scripts", text)
        start = text.index("lane_scripts() {")
        end = text.index("\n}", start)
        lane = text[start:end]
        self.assertIn("docs/tests", lane)
        self.assertNotIn("MODE_FAST", lane)
        self.assertNotIn("touches", lane)
        self.assertIn("lane scripts lane_scripts", text)

    def test_an_exemption_covers_one_needed_link_with_reason_and_issue(self):
        module = load_links()
        import tempfile
        import shutil

        def repo_with_broken():
            raw = tempfile.mkdtemp(prefix="docs-exempt-")
            self.addCleanup(shutil.rmtree, raw, ignore_errors=True)
            root = Path(raw)
            subprocess.run(["git", "-C", str(root), "init", "-q", "-b", "main"], check=True)
            subprocess.run(["git", "-C", str(root), "config", "user.email", "t@example.invalid"], check=True)
            subprocess.run(["git", "-C", str(root), "config", "user.name", "t"], check=True)
            subprocess.run(["git", "-C", str(root), "config", "commit.gpgsign", "false"], check=True)
            (root / "docs").mkdir()
            (root / "docs" / "note.md").write_text(
                "See [one](missing.md) and [two](missing.md).\n", encoding="utf-8"
            )
            subprocess.run(["git", "-C", str(root), "add", "-A"], check=True)
            subprocess.run(["git", "-C", str(root), "commit", "-q", "-m", "chore: root"], check=True)
            return root

        faults = {
            "folder": {"document": "docs", "target": "missing.md", "reason": "example", "issue": 2628},
            "pattern": {"document": "docs/*.md", "target": "missing.md", "reason": "example", "issue": 2628},
            "untracked": {"document": "docs/ghost.md", "target": "missing.md", "reason": "example", "issue": 2628},
            "no-reason": {"document": "docs/note.md", "target": "missing.md", "reason": "", "issue": 2628},
            "no-issue": {"document": "docs/note.md", "target": "missing.md", "reason": "example", "issue": None},
            "several": {"document": "docs/note.md", "target": "missing.md", "reason": "example", "issue": 2628},
        }
        for name, exemption in faults.items():
            with self.subTest(name=name):
                root = repo_with_broken()
                result = module.check(root, exemptions=[exemption])
                self.assertFalse(getattr(result, "ok", True), str(result))
                self.assertIn(str(exemption["document"]), str(result))

        with self.subTest("opens"):
            root = repo_with_broken()
            (root / "docs" / "missing.md").write_text("# now here\n", encoding="utf-8")
            subprocess.run(["git", "-C", str(root), "add", "-A"], check=True)
            subprocess.run(["git", "-C", str(root), "commit", "-q", "-m", "chore: target"], check=True)
            result = module.check(
                root,
                exemptions=[{"document": "docs/note.md", "target": "missing.md", "reason": "example", "issue": 2628}],
            )
            self.assertFalse(getattr(result, "ok", True), str(result))

        with self.subTest("gone"):
            root = repo_with_broken()
            (root / "docs" / "note.md").write_text("No link left.\n", encoding="utf-8")
            subprocess.run(["git", "-C", str(root), "add", "-A"], check=True)
            subprocess.run(["git", "-C", str(root), "commit", "-q", "-m", "chore: gone"], check=True)
            result = module.check(
                root,
                exemptions=[{"document": "docs/note.md", "target": "missing.md", "reason": "example", "issue": 2628}],
            )
            self.assertFalse(getattr(result, "ok", True), str(result))


if __name__ == "__main__":
    unittest.main()
