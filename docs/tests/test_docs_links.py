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
import unicodedata
import unittest
from pathlib import Path
from urllib.parse import unquote

REPO_ROOT = Path(__file__).resolve().parents[2]
ROOT_DOCS = ("README.md", "AGENTS.md", "CLAUDE.md", "CONSTITUTION.md", "CHANGELOG.md")
SKIPPED_DIRS = ("docs/000-archive", "docs/openspec/changes/archive", "docs/openspec/schemas")
LINK = re.compile(r"\[[^\]]*\]\(([^)\s]+)")
FENCE = re.compile(r"```.*?```", re.DOTALL)
EXEMPT_REASONS = {}


def active_documents():
    docs = [p for p in (REPO_ROOT / "docs").rglob("*.md")
            if not any(p.relative_to(REPO_ROOT).as_posix().startswith(s) for s in SKIPPED_DIRS)
            and "node_modules" not in p.parts]
    return sorted(docs + [REPO_ROOT / name for name in ROOT_DOCS])


def broken_links():
    broken = []
    for path in active_documents():
        text = FENCE.sub("", path.read_text(encoding="utf-8", errors="ignore"))
        for target in LINK.findall(text):
            if re.match(r"(https?:|mailto:|#)", target):
                continue
            relative = unquote(target.split("#")[0])
            if not relative:
                continue
            if not (path.parent / relative).resolve().exists():
                broken.append((path.relative_to(REPO_ROOT).as_posix(), target))
    return broken


class DocumentationLinksTest(unittest.TestCase):
    def test_relative_links_resolve(self):
        unexpected = [b for b in broken_links() if b not in EXEMPT_REASONS]
        self.assertEqual([], unexpected)

    def test_exemptions_are_still_needed_and_explained(self):
        current = set(broken_links())
        for exemption, reason in EXEMPT_REASONS.items():
            with self.subTest(exemption=exemption):
                self.assertIn(exemption, current, "stale exemption: the link now resolves, remove it")
                self.assertTrue(reason.strip())

    def test_audit_reports_exist_and_are_linked_from_the_development_index(self):
        # The current audit (#2067) and the one it re-checks (#921) both stay reachable.
        index = (REPO_ROOT / "docs" / "README.md").read_text(encoding="utf-8")
        for name in ("DOCUMENTATION-AUDIT-2026-11.md", "DOCUMENTATION-AUDIT-2026-10.md"):
            self.assertTrue((REPO_ROOT / "docs" / "300-development" / name).is_file(), name)
            self.assertIn(name, index)


MODULE = REPO_ROOT / "workspace" / "sdlc" / "markdown_links.py"
PREFLIGHT = REPO_ROOT / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh"
SUBMODULE_PREFIXES = (
    "framework/repolens/",
    "framework/ai-sdlc/",
    "infra/",
    "security/",
)
FENCE_BLOCK = re.compile(r"```.*?```", re.DOTALL)
INLINE_CODE = re.compile(r"`[^`]*`")
HTML_COMMENT = re.compile(r"<!--.*?-->", re.DOTALL)
MD_LINK = re.compile(r"!?\[[^\]]*\]\((<[^>\n]+>|[^)\n]+?)\)")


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


def nfc(name: str) -> str:
    return unicodedata.normalize("NFC", name)


def git_tracked() -> set[str]:
    raw = subprocess.check_output(["git", "-C", str(REPO_ROOT), "ls-files", "-z"])
    return {nfc(item.decode("utf-8")) for item in raw.split(b"\0") if item}


def destination(target: str) -> str:
    text = target.strip()
    if text.startswith("<"):
        end = text.find(">")
        return text[1:end] if end != -1 else text[1:]
    for marker in (' "', " '", " ("):
        cut = text.find(marker)
        if cut != -1:
            return text[:cut]
    return text


def resolve_target(document: str, target: str) -> str | None:
    cleaned = nfc(unquote(destination(target).split("#", 1)[0].split("?", 1)[0].strip()))
    if not cleaned or cleaned.startswith("#"):
        return None
    if re.match(r"^[A-Za-z][A-Za-z0-9+.-]*:", cleaned) or cleaned.startswith("//"):
        return None
    parts: list[str] = []
    parent = str(Path(document).parent).replace("\\", "/")
    combined = cleaned if parent == "." else f"{parent}/{cleaned}"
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


def submodule_marker(resolved: str) -> str | None:
    for prefix in SUBMODULE_PREFIXES:
        marker = prefix[:-1]
        if resolved == marker or resolved.startswith(prefix):
            return marker
    return None


def submodule_tracked(marker: str) -> set[str] | None:
    marker_path = REPO_ROOT / marker
    if not (marker_path / ".git").exists():
        return None
    raw = subprocess.check_output(["git", "-C", str(marker_path), "ls-files", "-z"])
    names = {nfc(item.decode("utf-8")) for item in raw.split(b"\0") if item}
    return {f"{marker}/{name}" for name in names} | {marker}


def scan_broken_links() -> list[tuple[str, int, str]]:
    tracked = git_tracked()
    submodule_cache: dict[str, set[str] | None] = {}
    broken = []
    for document in git_markdown_paths():
        path = REPO_ROOT / document
        if path.is_symlink() or not path.is_file():
            continue
        text = path.read_text(encoding="utf-8")
        stripped = HTML_COMMENT.sub("", FENCE_BLOCK.sub("", text))
        stripped = INLINE_CODE.sub("", stripped)
        for number, line in enumerate(stripped.splitlines(), 1):
            for match in MD_LINK.finditer(line):
                target = match.group(1)
                resolved = resolve_target(document, target)
                if resolved is None:
                    continue
                if resolved == "":
                    broken.append((document, number, target))
                    continue
                marker = submodule_marker(resolved)
                names = tracked
                if marker:
                    if marker not in submodule_cache:
                        submodule_cache[marker] = submodule_tracked(marker)
                    extra = submodule_cache[marker]
                    if extra is None:
                        continue
                    names = extra
                if resolved in names or any(name.startswith(resolved.rstrip("/") + "/") for name in names):
                    continue
                broken.append((document, number, target))
    return broken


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
