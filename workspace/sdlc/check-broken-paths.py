#!/usr/bin/env python3
"""Report repository-local path references that do not resolve.

Run from a repository: python3 workspace/sdlc/check-broken-paths.py
"""
import argparse
import json
import posixpath
import re
import subprocess
import sys
from pathlib import Path, PurePosixPath


MARKDOWN_LINK = re.compile(r"(?<!!)\[[^]]*\]\(([^)\s]+)(?:\s+[^)]*)?\)")
CALL = re.compile(r"\b(?:bash|sh|python3)\s+([A-Za-z0-9_./-]+)")
KEY_VALUE = re.compile(r"^\s*(working-directory|path|verify|extra_paths|context|dockerfile|env_file)\s*:\s*['\"]?([^'\"#\[\],\s]+)")
USES = re.compile(r"^\s*uses:\s*(\./\S+)")
GITMODULE_PATH = re.compile(r"^\s*path\s*=\s*(\S+)")


def run(root, *args):
    return subprocess.run(["git", "-C", str(root), *args], text=True, capture_output=True)


def index_files(lines):
    files = {line for line in lines if line}
    directories = set()
    for file in files:
        parts = PurePosixPath(file).parts
        directories.update("/".join(parts[:index]) for index in range(1, len(parts)))
    return files, directories


def tracked(root):
    result = run(root, "ls-files")
    if result.returncode:
        raise ValueError(f"not a git repository: {root}")
    return index_files(result.stdout.splitlines())


def ignored(target):
    return (not target or target.startswith(("#", "http://", "https://", "mailto:"))
            or any(token in target for token in ("*", "{", "${")))


def relevant(path):
    name = path.name
    rendered = path.as_posix()
    return (name.endswith(".md") or name in {"modules.yaml", ".gitmodules", "repolens.toml", "project.yml", "config.yaml"}
            or rendered.startswith(".github/") or rendered.startswith((".claude/", ".codex/", ".junie/", ".cursor/"))
            or name.startswith(("docker-compose", "compose")))


def references(file, contents):
    markdown = file.suffix == ".md"
    fenced = False
    for number, line in enumerate(contents.splitlines(), 1):
        if markdown and line.strip().startswith("```"):
            fenced = not fenced
            continue
        if fenced:
            continue
        if markdown:
            for match in MARKDOWN_LINK.finditer(line):
                yield number, "link", match.group(1), True
        if file.name == ".gitmodules":
            match = GITMODULE_PATH.match(line)
            if match:
                yield number, "gitmodule", match.group(1), False
        match = USES.match(line)
        if match:
            yield number, "uses", match.group(1), False
        match = KEY_VALUE.match(line)
        path_key = (file.name == "modules.yaml" or file.name.startswith(("docker-compose", "compose"))
                    or file.as_posix().startswith(".github/"))
        if match and (match.group(1) == "working-directory" or path_key):
            kind = "workdir" if match.group(1) == "working-directory" else "manifest" if file.name == "modules.yaml" else "path"
            target = match.group(2)
            if file.name == "modules.yaml" and match.group(1) == "verify":
                command = CALL.search(line)
                if command:
                    target = command.group(1)
                else:
                    continue
            yield number, kind, target, False
        for match in CALL.finditer(line):
            target = match.group(1)
            if "/" in target or target.endswith((".py", ".sh")):
                yield number, "call", target, False


GITMODULE_URL = re.compile(r"^\s*url\s*=\s*(\S+)")


def parse_gitmodules(root):
    config = root / ".gitmodules"
    if not config.is_file():
        return []
    entries = []
    current = {}
    for line in config.read_text(encoding="utf-8").splitlines():
        if line.lstrip().startswith("[submodule "):
            if "path" in current:
                entries.append(current)
            current = {}
            continue
        path_match = GITMODULE_PATH.match(line)
        if path_match:
            current["path"] = path_match.group(1)
            continue
        url_match = GITMODULE_URL.match(line)
        if url_match:
            current["url"] = url_match.group(1)
    if "path" in current:
        entries.append(current)
    return entries


def match_satellite(name, url, satellites):
    candidates = [name, PurePosixPath(name).name]
    if url:
        repo_name = PurePosixPath(url.rstrip("/")).name
        if repo_name.endswith(".git"):
            repo_name = repo_name[:-4]
        candidates.append(repo_name)
    for key in candidates:
        if key in satellites:
            return satellites[key]
    return None


def submodules(root, satellites):
    result = run(root, "ls-tree", "-r", "HEAD")
    pins = {}
    for line in result.stdout.splitlines():
        meta, _, name = line.partition("\t")
        fields = meta.split()
        if len(fields) == 3 and fields[0] == "160000":
            pins[name] = fields[2]
    urls = {entry["path"]: entry.get("url") for entry in parse_gitmodules(root)}
    mapping = {}
    for name in set(pins) | set(urls):
        mapping[name] = (pins.get(name), match_satellite(name, urls.get(name), satellites))
    return mapping


def submodule_index(root, module, info, cache):
    if module in cache:
        return cache[module]
    checkout = root / module
    if (checkout / ".git").exists():
        try:
            cache[module] = tracked(checkout)
            return cache[module]
        except ValueError:
            pass
    pin, satellite = info
    if pin is None or satellite is None:
        cache[module] = None
        return None
    listed = run(satellite, "ls-tree", "-r", "--name-only", pin)
    cache[module] = None if listed.returncode else index_files(listed.stdout.splitlines())
    return cache[module]


def resolve(root, target, base, files, directories, modules, cache):
    target = target.split("#", 1)[0]
    clean = target[2:] if target.startswith("./") else target
    candidate = (PurePosixPath(base).parent / clean).as_posix() if base else clean
    candidate = posixpath.normpath(candidate)
    if candidate in files or candidate in directories:
        return "valid"
    module = next(
        (mod for mod in sorted(modules, key=len, reverse=True)
         if candidate == mod or candidate.startswith(mod + "/")),
        None,
    )
    if module is None:
        return "missing"
    if candidate == module:
        return "valid"
    index = submodule_index(root, module, modules[module], cache)
    if index is None:
        return "unresolved"
    suffix = candidate[len(module) + 1:]
    sub_files, sub_dirs = index
    return "valid" if suffix in sub_files or suffix in sub_dirs else "missing"


def scan(root, label, satellites):
    files, directories = tracked(root)
    modules = submodules(root, satellites)
    cache = {}
    findings = []
    for name in sorted(files):
        path = PurePosixPath(name)
        if not relevant(path) or "000-archive" in path.parts or "archive" in path.parts:
            continue
        try:
            if not (root / path).is_file():
                continue
            content = (root / path).read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        for line, kind, target, relative in references(path, content):
            if ignored(target):
                continue
            status = resolve(root, target, name if relative else "", files, directories, modules, cache)
            if status != "valid":
                findings.append({"repo": label, "file": name, "line": line, "kind": kind, "target": target, "status": status})
    return findings


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", action="append", default=[], metavar="NAME=PATH")
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args(argv)
    satellites = {}
    try:
        for value in args.repo:
            name, path = value.split("=", 1)
            if not name or not path:
                raise ValueError
            satellites[name] = PurePosixPath(path)
    except ValueError:
        parser.error("--repo must be NAME=PATH")
    root = Path.cwd()
    satellite_paths = {name: Path(path) for name, path in satellites.items()}
    all_findings = scan(root, root.name, satellite_paths)
    for name, path in satellite_paths.items():
        all_findings.extend(scan(path, name, {}))
    all_findings.sort(key=lambda item: (item["repo"], item["file"], item["line"], item["kind"], item["target"]))
    if args.json:
        print(json.dumps(all_findings, indent=2))
    else:
        for item in all_findings:
            print(f'{item["repo"]}/{item["file"]}:{item["line"]}: {item["kind"]} -> {item["target"]} ({item["status"]})')
        print(f"summary: {len(all_findings)} finding(s)")
    return 1 if all_findings else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
