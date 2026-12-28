#!/usr/bin/env python3
"""Read, resolve and repair relative Markdown links (#2628, CU-76).

Targets resolve against git's tracked paths, so macOS and Linux agree.
A missing submodule is listed as not verified. Repair rewrites a broken
link only when exactly one candidate is found.

    python3 workspace/sdlc/markdown_links.py check
    python3 workspace/sdlc/markdown_links.py repair [--dry-run] [PATH ...]
    python3 workspace/sdlc/markdown_links.py plain-text DOCUMENT:LINE TARGET
    python3 workspace/sdlc/markdown_links.py correct-seeded CHANGE
"""
from __future__ import annotations

import argparse
import os
import re
import subprocess
import sys
import unicodedata
from pathlib import Path
from urllib.parse import quote, unquote

SCHEME = re.compile(r"^[A-Za-z][A-Za-z0-9+.-]*:")
ARCHIVE_DIR = re.compile(
    r"^docs/openspec/changes/archive/(\d{4}-\d{2}-\d{2})-(.+)$"
)
FENCE = re.compile(r"```.*?```", re.DOTALL)
INLINE_CODE = re.compile(r"`[^`]*`")
HTML_COMMENT = re.compile(r"<!--.*?-->", re.DOTALL)
HTML_ATTR = re.compile(
    r"""(?is)\b(?:href|src)\s*=\s*(?:"([^"]*)"|'([^']*)')"""
)
REF_DEF = re.compile(
    r"""(?m)^[ \t]{0,3}\[([^\]]+)\]:[ \t]*(<[^>\n]+>|[^ \t\n]+)"""
)
MODULE_PATH = Path(__file__).resolve()


def nfc(text: str) -> str:
    return unicodedata.normalize("NFC", text)


def posix(path: str | Path) -> str:
    return nfc(str(path).replace("\\", "/"))


class Link:
    def __init__(
        self,
        line: int,
        start: int,
        end: int,
        raw: str,
        dest_start: int,
        dest_end: int,
        words: str,
        kind: str,
    ):
        self.line = line
        self.start = start
        self.end = end
        self.raw = raw
        self.dest_start = dest_start
        self.dest_end = dest_end
        self.words = words
        self.kind = kind


class Broken:
    def __init__(self, document: str, line: int, target: str):
        self.document = document
        self.line = line
        self.target = target

    def __str__(self) -> str:
        return f"{self.document}:{self.line} -> {self.target}"

    def __repr__(self) -> str:
        return str(self)

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, Broken):
            return NotImplemented
        return (self.document, self.line, self.target) == (
            other.document,
            other.line,
            other.target,
        )


class CheckResult:
    def __init__(self) -> None:
        self.documents_read = 0
        self.links_read = 0
        self.links_open = 0
        self.broken: list[str] = []
        self.exempt: list[str] = []
        self.not_verified: list[str] = []
        self.problems: list[str] = []
        self.ok = True
        self.repair_command = ""

    def __str__(self) -> str:
        lines = [
            f"documents read: {self.documents_read}",
            f"links read: {self.links_read}",
            f"links open: {self.links_open}",
            f"broken: {len(self.broken)}",
            f"exempt: {len(self.exempt)}",
            f"not verified: {len(self.not_verified)}",
        ]
        for item in self.problems:
            lines.append(item)
        for item in self.broken:
            lines.append(str(item))
        for item in self.exempt:
            lines.append(f"exempt {item}")
        for item in self.not_verified:
            lines.append(f"not verified {item}")
        if self.repair_command:
            lines.append(self.repair_command)
        return "\n".join(lines)


class RepairResult:
    def __init__(self, dry_run: bool = False) -> None:
        self.changed: list[str] = []
        self.left: list[str] = []
        self.dry_run = dry_run

    def __str__(self) -> str:
        lines = []
        heading = "would change" if self.dry_run else "changed"
        for item in self.changed:
            lines.append(f"{heading}: {item}")
        for item in self.left:
            lines.append(f"left: {item}")
        if not lines:
            lines.append("no change")
        return "\n".join(lines)


def git(root: Path, *args: str) -> subprocess.CompletedProcess[bytes]:
    return subprocess.run(
        ["git", "-C", str(root), *args],
        capture_output=True,
    )


def git_z(root: Path, *args: str) -> list[str]:
    result = git(root, *args)
    if result.returncode != 0:
        err = result.stderr.decode("utf-8", "replace").strip() or "git failed"
        raise RuntimeError(err)
    return [nfc(item.decode("utf-8")) for item in result.stdout.split(b"\0") if item]


def tracked_files(root: Path) -> set[str]:
    return set(git_z(root, "ls-files", "-z"))


def untracked_files(root: Path) -> set[str]:
    return set(git_z(root, "ls-files", "-z", "--others", "--exclude-standard"))


def markdown_documents(root: Path) -> tuple[list[str], list[str]]:
    tracked = [p for p in git_z(root, "ls-files", "-z", "--", "*.md")]
    extra = [
        p
        for p in git_z(root, "ls-files", "-z", "--others", "--exclude-standard", "--", "*.md")
        if p not in tracked
    ]
    return tracked, extra


def folder_prefixes(files: set[str]) -> set[str]:
    folders: set[str] = set()
    for name in files:
        parts = name.split("/")
        for index in range(1, len(parts)):
            folders.add("/".join(parts[:index]))
    return folders


def gitlinks(root: Path) -> list[str]:
    result = git(root, "ls-files", "-s", "-z")
    if result.returncode != 0:
        err = result.stderr.decode("utf-8", "replace").strip() or "git failed"
        raise RuntimeError(err)
    found = []
    for item in result.stdout.split(b"\0"):
        if not item:
            continue
        meta, _, name = item.partition(b"\t")
        if meta.startswith(b"160000"):
            found.append(nfc(name.decode("utf-8")))
    return found


def submodule_checked_out(root: Path, marker: str) -> bool:
    return (root / marker / ".git").exists()


def submodule_files(root: Path, marker: str) -> set[str] | None:
    if not submodule_checked_out(root, marker):
        return None
    names = git_z(root / marker, "ls-files", "-z")
    files = {f"{marker}/{name}" for name in names}
    files.add(marker)
    return files


def mask_ignored(text: str) -> str:
    def blank(match: re.Match[str]) -> str:
        return "".join("\n" if char == "\n" else " " for char in match.group(0))

    masked = FENCE.sub(blank, text)
    masked = HTML_COMMENT.sub(blank, masked)
    masked = INLINE_CODE.sub(blank, masked)
    return masked


def line_of(text: str, index: int) -> int:
    return text.count("\n", 0, index) + 1


def parse_destination(text: str, start: int) -> tuple[str, int, int, int] | None:
    i = start
    n = len(text)
    while i < n and text[i] in " \t":
        i += 1
    if i >= n:
        return None
    dest_start = i
    if text[i] == "<":
        close = text.find(">", i + 1)
        if close == -1:
            return None
        dest = text[i + 1 : close]
        i = close + 1
        dest_end = close
    else:
        depth = 0
        while i < n:
            char = text[i]
            if char == "\\" and i + 1 < n:
                i += 2
                continue
            if char == "(":
                depth += 1
            elif char == ")":
                if depth == 0:
                    break
                depth -= 1
            elif char == "\n" and depth == 0:
                break
            i += 1
        dest = text[dest_start:i].rstrip()
        dest_end = dest_start + len(dest)
        # A title starts at whitespace followed by a quote; spaces inside the
        # file name stay part of the destination.
        title_at = None
        for marker in (' "', " '", " ("):
            pos = dest.find(marker)
            if pos != -1:
                title_at = pos if title_at is None else min(title_at, pos)
        if title_at is not None:
            dest = dest[:title_at]
            dest_end = dest_start + len(dest)
            i = dest_end
    while i < n and text[i] in " \t":
        i += 1
    if i < n and text[i] in "\"'":
        quote_char = text[i]
        i += 1
        while i < n and text[i] != quote_char:
            if text[i] == "\\" and i + 1 < n:
                i += 2
                continue
            i += 1
        if i < n:
            i += 1
    elif i < n and text[i] == "(":
        i += 1
        while i < n and text[i] != ")":
            i += 1
        if i < n:
            i += 1
    while i < n and text[i] in " \t":
        i += 1
    if i >= n or text[i] != ")":
        return None
    return dest, dest_start, dest_end, i + 1


def find_links(text: str) -> list[Link]:
    masked = mask_ignored(text)
    found: list[Link] = []
    i = 0
    n = len(masked)
    while i < n:
        bang = masked[i] == "!" and i + 1 < n and masked[i + 1] == "["
        if masked[i] == "[" or bang:
            open_at = i + 1 if bang else i
            close = masked.find("]", open_at + 1)
            if close != -1 and close + 1 < n and masked[close + 1] == "(":
                parsed = parse_destination(text, close + 2)
                if parsed:
                    dest, dest_start, dest_end, end = parsed
                    words = text[open_at + 1 : close]
                    found.append(
                        Link(
                            line=line_of(text, i),
                            start=i,
                            end=end,
                            raw=dest,
                            dest_start=dest_start if text[dest_start] != "<" else dest_start + 1,
                            dest_end=dest_end,
                            words=words,
                            kind="inline",
                        )
                    )
                    i = end
                    continue
        i += 1
    for match in REF_DEF.finditer(masked):
        raw = match.group(2)
        dest = raw[1:-1] if raw.startswith("<") and raw.endswith(">") else raw
        dest_start = match.start(2) + (1 if raw.startswith("<") else 0)
        dest_end = match.end(2) - (1 if raw.endswith(">") else 0)
        found.append(
            Link(
                line=line_of(text, match.start()),
                start=match.start(),
                end=match.end(),
                raw=dest,
                dest_start=dest_start,
                dest_end=dest_end,
                words=match.group(1),
                kind="ref",
            )
        )
    for match in HTML_ATTR.finditer(masked):
        raw = match.group(1) if match.group(1) is not None else match.group(2)
        found.append(
            Link(
                line=line_of(text, match.start()),
                start=match.start(),
                end=match.end(),
                raw=raw,
                dest_start=match.start(1) if match.group(1) is not None else match.start(2),
                dest_end=match.end(1) if match.group(1) is not None else match.end(2),
                words=raw,
                kind="html",
            )
        )
    found.sort(key=lambda item: (item.line, item.start))
    return found


def split_target(raw: str) -> tuple[str, str]:
    text = raw.strip()
    if text.startswith("<") and text.endswith(">"):
        text = text[1:-1]
    cut = len(text)
    for marker in ("#", "?"):
        pos = text.find(marker)
        if pos != -1:
            cut = min(cut, pos)
    return text[:cut], text[cut:]


def is_external(path: str) -> bool:
    return (not path) or path.startswith("#") or path.startswith("//") or bool(SCHEME.match(path))


def resolve_from(document: str, target: str) -> str | None:
    path, _suffix = split_target(target)
    cleaned = nfc(unquote(path.strip()))
    if is_external(cleaned):
        return None
    parts: list[str] = []
    parent = posix(Path(document).parent)
    combined = cleaned if parent == "." else f"{parent}/{cleaned}"
    if cleaned.startswith("/"):
        combined = cleaned.lstrip("/")
        parts = []
    for part in combined.split("/"):
        if part in ("", "."):
            continue
        if part == "..":
            if not parts:
                return ""
            parts.pop()
            continue
        parts.append(nfc(part))
    return "/".join(parts)


def relative_to(document: str, target: str) -> str:
    start = posix(Path(document).parent)
    if start == ".":
        rel = target
    else:
        rel = posix(os.path.relpath(target, start))
    if " " in rel or any(ord(char) > 127 for char in rel):
        rel = quote(rel, safe="/")
    return rel


class Index:
    def __init__(self, root: Path, extra_existing: set[str] | None = None):
        self.root = root
        self.files = tracked_files(root)
        if extra_existing:
            self.files |= {nfc(item) for item in extra_existing}
        self.folders = folder_prefixes(self.files)
        self.submodules = gitlinks(root)
        self._rebuild_names()

    def drop_missing(self) -> None:
        kept = set()
        for name in self.files:
            path = self.root / name
            if path.exists() or path.is_symlink():
                kept.add(name)
        self.files = kept
        self.folders = folder_prefixes(self.files)
        self._rebuild_names()

    def _rebuild_names(self) -> None:
        self.sub_files: dict[str, set[str] | None] = {}
        self.by_name: dict[str, list[str]] = {}
        for name in self.files:
            self.by_name.setdefault(Path(name).name, []).append(name)
            self.by_name.setdefault(Path(name).name.lower(), []).append(name)

    def submodule_for(self, resolved: str) -> str | None:
        for marker in self.submodules:
            if resolved == marker or resolved.startswith(marker + "/"):
                return marker
        return None

    def names_for(self, marker: str) -> set[str] | None:
        if marker not in self.sub_files:
            loaded = submodule_files(self.root, marker)
            if loaded is None:
                self.sub_files[marker] = None
            else:
                self.sub_files[marker] = loaded | folder_prefixes(loaded)
        return self.sub_files[marker]

    def exists(self, resolved: str) -> str:
        if resolved == "":
            return "broken"
        marker = self.submodule_for(resolved)
        if marker and resolved != marker:
            names = self.names_for(marker)
            if names is None:
                return "not_verified"
            if resolved in names or resolved.rstrip("/") in names:
                return "open"
            return "broken"
        if resolved in self.files or resolved in self.folders:
            return "open"
        return "broken"


def load_exemptions(root: Path) -> list[dict]:
    path = root / "docs" / "tests" / "test_docs_links.py"
    if not path.is_file():
        return []
    namespace: dict = {}
    source = path.read_text(encoding="utf-8")
    match = re.search(r"^EXEMPTIONS\s*=\s*(\[.*?\n\])", source, re.M | re.S)
    if not match:
        return []
    exec(match.group(0), namespace)  # noqa: S102 — the check file owns the list
    value = namespace.get("EXEMPTIONS", [])
    return list(value) if isinstance(value, list) else []


def exemption_problems(
    root: Path,
    exemptions: list[dict],
    documents: dict[str, list[Link]],
    index: Index,
) -> tuple[list[str], set[tuple[str, str]]]:
    problems = []
    accepted: set[tuple[str, str]] = set()
    tracked = tracked_files(root)
    for exemption in exemptions:
        document = str(exemption.get("document") or "")
        target = str(exemption.get("target") or "")
        reason = exemption.get("reason")
        issue = exemption.get("issue")
        label = document or "<exemption>"
        if (
            not document
            or document.endswith("/")
            or any(char in document for char in "*?[")
            or document not in tracked
        ):
            problems.append(f"exemption {label}: document must be one tracked file")
            continue
        if not str(reason or "").strip():
            problems.append(f"exemption {label}: reason is missing")
            continue
        if issue in (None, "", 0):
            problems.append(f"exemption {label}: issue is missing")
            continue
        links = [
            link
            for link in documents.get(document, [])
            if split_target(link.raw)[0] == target or link.raw == target
        ]
        if len(links) != 1:
            problems.append(
                f"exemption {label}: matches {len(links)} links for target {target}"
            )
            continue
        resolved = resolve_from(document, links[0].raw)
        status = "broken" if resolved is None else index.exists(resolved or "")
        if status == "open":
            problems.append(f"exemption {label}: the link now opens")
            continue
        accepted.add((document, target))
    return problems, accepted


def read_document(root: Path, document: str) -> tuple[str | None, str | None]:
    path = root / document
    if path.is_symlink():
        return None, None
    if not path.is_file():
        return None, f"{document}: missing on disk"
    try:
        return path.read_text(encoding="utf-8"), None
    except UnicodeDecodeError:
        return None, f"{document}: cannot read as UTF-8"
    except OSError as exc:
        return None, f"{document}: cannot read ({exc})"


def check(
    root: Path | str,
    exemptions: list[dict] | None = None,
    extra_existing: set[str] | None = None,
) -> CheckResult:
    root = Path(root)
    result = CheckResult()
    result.repair_command = f"python3 {MODULE_PATH} repair"
    try:
        tracked_md, extra_md = markdown_documents(root)
        index = Index(root, extra_existing=extra_existing)
    except RuntimeError as exc:
        result.ok = False
        result.problems.append(f"git error: {exc}")
        return result
    documents = tracked_md + extra_md
    if not tracked_md:
        result.ok = False
        result.problems.append("no document to read")
        return result
    loaded: dict[str, list[Link]] = {}
    texts: dict[str, str] = {}
    for document in documents:
        path = root / document
        if path.is_symlink():
            continue
        text, problem = read_document(root, document)
        if problem:
            result.problems.append(problem)
            continue
        assert text is not None
        if document in tracked_md:
            result.documents_read += 1
        texts[document] = text
        loaded[document] = find_links(text)
    if exemptions is None:
        exemptions = load_exemptions(root)
    exempt_problems, accepted = exemption_problems(root, exemptions, loaded, index)
    result.problems.extend(exempt_problems)
    for document, links in loaded.items():
        for link in links:
            resolved = resolve_from(document, link.raw)
            if resolved is None:
                continue
            result.links_read += 1
            item = Broken(document, link.line, split_target(link.raw)[0] or link.raw)
            key = (document, split_target(link.raw)[0])
            status = index.exists(resolved)
            if key in accepted or (document, link.raw) in accepted:
                result.exempt.append(str(item))
            elif status == "open":
                result.links_open += 1
            elif status == "not_verified":
                result.not_verified.append(str(item))
            else:
                result.broken.append(str(item))
    if result.problems or result.broken:
        result.ok = False
    return result


def origin_document(document: str) -> str | None:
    folder = posix(Path(document).parent)
    match = ARCHIVE_DIR.match(folder)
    if not match:
        # Nested file inside the archive folder.
        parts = folder.split("/")
        if len(parts) >= 5 and parts[:4] == ["docs", "openspec", "changes", "archive"]:
            match = ARCHIVE_DIR.match("/".join(parts[:5]))
            if match:
                rest = "/".join(parts[5:])
                origin = f"docs/openspec/changes/{match.group(2)}"
                if rest:
                    origin = f"{origin}/{rest}"
                name = Path(document).name
                return f"{origin}/{name}"
        return None
    return f"docs/openspec/changes/{match.group(2)}/{Path(document).name}"


def drop_parents(target: str) -> str:
    path, _suffix = split_target(target)
    cleaned = nfc(unquote(path.strip()))
    parts = [part for part in cleaned.split("/") if part not in ("", ".")]
    while parts and parts[0] == "..":
        parts.pop(0)
    return "/".join(parts)


def candidates_for(document: str, target: str, index: Index) -> tuple[str, list[str]]:
    origin = origin_document(document)
    if origin:
        resolved = resolve_from(origin, target)
        if resolved and index.exists(resolved) == "open":
            return "origin", [resolved]
    rest = drop_parents(target)
    if rest:
        ancestors = []
        folder = posix(Path(document).parent)
        while True:
            trial = rest if folder == "." else f"{folder}/{rest}"
            resolved = resolve_from(
                "x.md" if folder == "." else f"{folder}/x.md",
                rest,
            )
            if resolved and index.exists(resolved) == "open" and resolved not in ancestors:
                ancestors.append(resolved)
            if folder == ".":
                break
            folder = posix(Path(folder).parent)
        if ancestors:
            return "ancestors", ancestors
        ending = [
            name
            for name in index.files
            if name == rest or name.endswith("/" + rest)
        ]
        ending = [name for name in ending if index.exists(name) == "open"]
        if ending:
            return "ending", sorted(set(ending))
    name = Path(rest).name if rest else Path(split_target(target)[0]).name
    same = []
    if name:
        same.extend(index.by_name.get(name, []))
        same.extend(index.by_name.get(name.lower(), []))
        # Case-insensitive unique preserve
        seen = []
        for item in same:
            if item not in seen:
                seen.append(item)
        same = seen
    return "same-name", same


def inside_repo(root: Path, path: Path) -> bool:
    try:
        path.resolve().relative_to(root.resolve())
        return True
    except ValueError:
        return False


def writable_document(root: Path, document: str) -> Path | None:
    path = root / document
    if path.is_symlink() or not path.is_file():
        return None
    if not inside_repo(root, path):
        return None
    current = path.parent
    while True:
        if current.is_symlink():
            return None
        if current == root or current.parent == current:
            break
        current = current.parent
    return path


def strip_targets(text: str) -> str:
    pieces = []
    last = 0
    for link in find_links(text):
        pieces.append(text[last : link.dest_start])
        last = link.dest_end
    pieces.append(text[last:])
    return "".join(pieces)


def apply_replacements(text: str, replacements: list[tuple[int, int, str]]) -> str:
    out = text
    for start, end, new in sorted(replacements, key=lambda item: item[0], reverse=True):
        out = out[:start] + new + out[end:]
    return out


def document_filter(paths: list[str] | None, document: str) -> bool:
    if not paths:
        return True
    for item in paths:
        cleaned = item.rstrip("/")
        if document == cleaned or document.startswith(cleaned + "/"):
            return True
    return False


def repair(
    root: Path | str,
    paths: list[str] | None = None,
    dry_run: bool = False,
    extra_existing: set[str] | None = None,
) -> RepairResult:
    root = Path(root)
    result = RepairResult(dry_run=dry_run)
    tracked_md, extra_md = markdown_documents(root)
    index = Index(root, extra_existing=extra_existing)
    for document in tracked_md + extra_md:
        if not document_filter(paths, document):
            continue
        path = writable_document(root, document)
        if path is None:
            continue
        text, problem = read_document(root, document)
        if problem or text is None:
            continue
        replacements: list[tuple[int, int, str]] = []
        for link in find_links(text):
            resolved = resolve_from(document, link.raw)
            if resolved is None:
                continue
            status = index.exists(resolved)
            if status in ("open", "not_verified"):
                continue
            _rule, found = candidates_for(document, link.raw, index)
            if _rule == "same-name" or len(found) != 1:
                listed = ", ".join(found) if found else "none"
                result.left.append(
                    f"{document}:{link.line} {split_target(link.raw)[0]} candidates: {listed}"
                )
                continue
            _path, suffix = split_target(link.raw)
            new_target = relative_to(document, found[0]) + suffix
            replacements.append((link.dest_start, link.dest_end, new_target))
            result.changed.append(
                f"{document}:{link.line} {split_target(link.raw)[0]} -> {new_target}"
            )
        if not replacements:
            continue
        new_text = apply_replacements(text, replacements)
        if strip_targets(text) != strip_targets(new_text):
            raise RuntimeError(f"{document}: repair would change bytes outside a link target")
        if not dry_run:
            path.write_text(new_text, encoding="utf-8")
    return result


def plain_text(root: Path | str, document: str, line: int, target: str) -> str:
    root = Path(root)
    path = writable_document(root, document)
    if path is None:
        raise RuntimeError(f"{document}: cannot write")
    text, problem = read_document(root, document)
    if problem or text is None:
        raise RuntimeError(problem or f"{document}: cannot read")
    index = Index(root)
    matches = [
        link
        for link in find_links(text)
        if link.line == line
        and (split_target(link.raw)[0] == target or link.raw == target)
    ]
    if len(matches) != 1:
        raise RuntimeError(f"{document}:{line} {target}: expected one link")
    link = matches[0]
    resolved = resolve_from(document, link.raw)
    if resolved is not None and index.exists(resolved) == "open":
        raise RuntimeError(f"{document}:{line} {target}: the link opens")
    if link.kind == "inline":
        new_text = text[: link.start] + link.words + text[link.end :]
    else:
        new_text = text[: link.start] + text[link.end :]
    path.write_text(new_text, encoding="utf-8")
    return f"{document} {target}"


def correct_seeded(root: Path | str, change: str, schema: str = "notaire-sdlc") -> list[str]:
    root = Path(root)
    templates = root / "docs" / "openspec" / "schemas" / schema / "templates"
    folder = root / "docs" / "openspec" / "changes" / change
    if not folder.is_dir():
        return []
    index = Index(root)
    changed = []
    for path in sorted(folder.rglob("*.md")):
        if path.is_symlink() or not path.is_file():
            continue
        document = posix(path.relative_to(root))
        relative = path.relative_to(folder).as_posix()
        template = templates / relative
        if not template.is_file():
            template = templates / path.name
        if not template.is_file():
            continue
        template_doc = posix(template.relative_to(root))
        text = path.read_text(encoding="utf-8")
        replacements = []
        for link in find_links(text):
            resolved_here = resolve_from(document, link.raw)
            if resolved_here is not None and index.exists(resolved_here) == "open":
                continue
            resolved_template = resolve_from(template_doc, link.raw)
            if not resolved_template or index.exists(resolved_template) != "open":
                continue
            _path, suffix = split_target(link.raw)
            new_target = relative_to(document, resolved_template) + suffix
            replacements.append((link.dest_start, link.dest_end, new_target))
        if replacements:
            path.write_text(apply_replacements(text, replacements), encoding="utf-8")
            changed.append(document)
    return changed


def rewrite_moved_links(
    root: Path,
    old_folder: str,
    new_folder: str,
    extra_existing: set[str] | None = None,
) -> list[str]:
    index = Index(root, extra_existing=extra_existing)
    index.drop_missing()
    changed = []
    new_root = root / new_folder
    for path in sorted(new_root.rglob("*.md")):
        if path.is_symlink() or not path.is_file():
            continue
        new_doc = posix(path.relative_to(root))
        old_doc = old_folder.rstrip("/") + new_doc[len(new_folder.rstrip("/")) :]
        text = path.read_text(encoding="utf-8")
        replacements = []
        for link in find_links(text):
            resolved_new = resolve_from(new_doc, link.raw)
            if resolved_new is not None and index.exists(resolved_new) == "open":
                continue
            resolved_old = resolve_from(old_doc, link.raw)
            if not resolved_old:
                continue
            if resolved_old == old_folder or resolved_old.startswith(old_folder.rstrip("/") + "/"):
                continue
            if index.exists(resolved_old) != "open":
                continue
            _path, suffix = split_target(link.raw)
            new_target = relative_to(new_doc, resolved_old) + suffix
            replacements.append((link.dest_start, link.dest_end, new_target))
        if replacements:
            path.write_text(apply_replacements(text, replacements), encoding="utf-8")
            changed.append(new_doc)
    return changed


def broken_in_folder(root: Path, folder: Path, extra_existing: set[str] | None = None) -> list[str]:
    index = Index(root, extra_existing=extra_existing)
    index.drop_missing()
    problems = []
    if not folder.is_dir():
        return problems
    for path in sorted(folder.rglob("*.md")):
        if path.is_symlink() or not path.is_file():
            continue
        document = posix(path.relative_to(root))
        text = path.read_text(encoding="utf-8")
        for link in find_links(text):
            resolved = resolve_from(document, link.raw)
            if resolved is None:
                continue
            if index.exists(resolved) != "open":
                problems.append(f"{document}:{link.line} -> {split_target(link.raw)[0]}")
    return problems


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    check_p = sub.add_parser("check")
    check_p.add_argument("--repo", type=Path, default=Path.cwd())
    repair_p = sub.add_parser("repair")
    repair_p.add_argument("--dry-run", action="store_true")
    repair_p.add_argument("--repo", type=Path, default=Path.cwd())
    repair_p.add_argument("paths", nargs="*")
    plain_p = sub.add_parser("plain-text")
    plain_p.add_argument("document_line")
    plain_p.add_argument("target")
    plain_p.add_argument("--repo", type=Path, default=Path.cwd())
    seed_p = sub.add_parser("correct-seeded")
    seed_p.add_argument("change")
    seed_p.add_argument("--repo", type=Path, default=Path.cwd())
    args = parser.parse_args(argv)
    repo = Path(getattr(args, "repo", Path.cwd()))
    if args.command == "check":
        result = check(repo)
        print(result)
        return 0 if result.ok else 1
    if args.command == "repair":
        result = repair(repo, paths=args.paths or None, dry_run=args.dry_run)
        print(result)
        return 0
    if args.command == "plain-text":
        document, _, line = args.document_line.partition(":")
        print(plain_text(repo, document, int(line), args.target))
        return 0
    if args.command == "correct-seeded":
        for item in correct_seeded(repo, args.change):
            print(item)
        return 0
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
