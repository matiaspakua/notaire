#!/usr/bin/env python3
"""Enforce Checkstyle / SpotBugs shrink-only ratchets (#566, #573)."""
from __future__ import annotations

import argparse
import json
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
BASELINE_PATH = REPO_ROOT / "workspace" / "ci" / "quality-ratchet-baseline.json"
BACKEND = REPO_ROOT / "backend-api"
CHECKSTYLE_XML = BACKEND / "target" / "checkstyle-result.xml"
SPOTBUGS_XML = BACKEND / "target" / "spotbugsXml.xml"
FILTER_XML = BACKEND / "spotbugs-exclude.xml"
POM_XML = BACKEND / "pom.xml"
MAIN_SRC = BACKEND / "src" / "main"
CLASSES_DIR = BACKEND / "target" / "classes"
NULL_PATH = "NP_NULL_ON_SOME_PATH"
ALLOWED_MATCH_TAGS = {"Class", "Method", "Bug"}
NARROWING_TAGS = (
    "omitVisitors",
    "visitors",
    "onlyAnalyze",
    "includeFilterFile",
    "excludeBugsFile",
)


def load_baseline() -> dict:
    return json.loads(BASELINE_PATH.read_text(encoding="utf-8"))


def count_checkstyle_violations() -> int:
    if not CHECKSTYLE_XML.is_file():
        raise FileNotFoundError(f"missing {CHECKSTYLE_XML} — run checkstyle:check first")
    root = ET.parse(CHECKSTYLE_XML).getroot()
    return sum(len(file_node.findall("error")) for file_node in root.findall("file"))


def count_spotbugs_instances() -> int:
    if not SPOTBUGS_XML.is_file():
        raise FileNotFoundError(f"missing {SPOTBUGS_XML} — run spotbugs first")
    root = ET.parse(SPOTBUGS_XML).getroot()
    return len(root.findall(".//BugInstance"))


def run_maven_checkstyle(max_violations: int) -> int:
    command = [
        "mvn",
        "-q",
        "checkstyle:check",
        "-pl",
        "backend-api",
        f"-Dcheckstyle.maxAllowedViolations={max_violations}",
        "-Dcheckstyle.failOnViolation=true",
    ]
    completed = subprocess.run(command, cwd=REPO_ROOT, check=False)
    return completed.returncode


def enforce_checkstyle() -> int:
    baseline = load_baseline()
    max_allowed = int(baseline["checkstyle_max_violations"])
    exit_code = run_maven_checkstyle(max_allowed)
    if exit_code != 0:
        actual = count_checkstyle_violations()
        print(
            f"Checkstyle ratchet failed: {actual} violations (max allowed {max_allowed}). "
            f"Fix new findings or lower debt via #{baseline['zero_debt_issues']['checkstyle']}.",
            file=sys.stderr,
        )
        return 1
    print(f"Checkstyle ratchet passed (<= {max_allowed} violations).")
    return 0


def _local(tag: str) -> str:
    return tag.rsplit("}", 1)[-1]


def _fail(message: str) -> int:
    print(message, file=sys.stderr)
    return 1


def _exact_name(value: str | None) -> bool:
    if not value:
        return False
    return "~" not in value and "," not in value and "*" not in value


def _parse_xml(path: Path) -> ET.Element:
    parser = ET.XMLParser(target=ET.TreeBuilder(insert_comments=True))
    return ET.parse(path, parser=parser).getroot()


def check_filter() -> int:
    if not FILTER_XML.is_file():
        return _fail(f"SpotBugs filter missing: {FILTER_XML}")
    try:
        root = _parse_xml(FILTER_XML)
    except ET.ParseError as exc:
        return _fail(f"SpotBugs filter does not parse: {exc}")
    if _local(root.tag) != "FindBugsFilter":
        return _fail("SpotBugs filter root must be FindBugsFilter")
    for child in list(root):
        if child.tag is ET.Comment:
            continue
        if _local(child.tag) != "Match":
            return _fail(
                f"SpotBugs filter refuses <{_local(child.tag)}>: "
                "every entry is one Match with an exact class and a reason"
            )
        problem = _check_match(child)
        if problem:
            return _fail(problem)
    return 0


def _check_match(match: ET.Element) -> str | None:
    classes: list[ET.Element] = []
    methods: list[ET.Element] = []
    bugs: list[ET.Element] = []
    reasons: list[str] = []
    for child in list(match):
        if child.tag is ET.Comment:
            text = (child.text or "").strip()
            if text:
                reasons.append(text)
            continue
        name = _local(child.tag)
        if name not in ALLOWED_MATCH_TAGS:
            return (
                f"SpotBugs filter refuses <{name}>: "
                "an entry names one exact class, at most one method, one exact pattern, and a reason"
            )
        if name == "Class":
            classes.append(child)
        elif name == "Method":
            methods.append(child)
        else:
            bugs.append(child)
    if len(classes) != 1:
        return "SpotBugs filter entry needs exactly one Class"
    class_name = classes[0].get("name")
    if not _exact_name(class_name):
        return f"SpotBugs filter Class is not an exact name: {class_name!r}"
    if len(methods) > 1:
        return f"SpotBugs filter entry for {class_name} has more than one Method"
    if methods and not _exact_name(methods[0].get("name")):
        return f"SpotBugs filter Method is not an exact name: {methods[0].get('name')!r}"
    if len(bugs) != 1:
        return f"SpotBugs filter entry for {class_name} needs exactly one Bug pattern"
    bug = bugs[0]
    if bug.get("code") or bug.get("category"):
        return f"SpotBugs filter entry for {class_name} uses code or category instead of one pattern"
    pattern = bug.get("pattern")
    if not _exact_name(pattern):
        return f"SpotBugs filter Bug pattern is not an exact name: {pattern!r}"
    if not reasons:
        return f"SpotBugs filter entry for {class_name} has no reason"
    return None


def check_suppressions() -> int:
    if not MAIN_SRC.is_dir():
        return 0
    for path in MAIN_SRC.rglob("*"):
        if not path.is_file():
            continue
        try:
            text = path.read_text(encoding="utf-8")
        except (OSError, UnicodeDecodeError):
            continue
        if "SuppressFBWarnings" in text:
            return _fail(
                f"SuppressFBWarnings in {path.relative_to(REPO_ROOT)} hides a finding with no filter entry"
            )
    return 0


def _plugin_config(root: ET.Element) -> ET.Element | None:
    for plugin in root.iter():
        if _local(plugin.tag) != "plugin":
            continue
        artifact = None
        for child in list(plugin):
            if _local(child.tag) == "artifactId":
                artifact = (child.text or "").strip()
        if artifact != "spotbugs-maven-plugin":
            continue
        for child in list(plugin):
            if _local(child.tag) == "configuration":
                return child
        return ET.Element("configuration")
    return None


def check_pom() -> int:
    if not POM_XML.is_file():
        return _fail(f"SpotBugs pom missing: {POM_XML}")
    try:
        root = ET.parse(POM_XML).getroot()
    except ET.ParseError as exc:
        return _fail(f"backend-api/pom.xml does not parse: {exc}")
    config = _plugin_config(root)
    if config is None:
        return _fail("backend-api/pom.xml does not configure spotbugs-maven-plugin")
    exclude_files: list[str] = []
    effort = None
    threshold = None
    for child in config.iter():
        name = _local(child.tag)
        if name in NARROWING_TAGS:
            return _fail(f"SpotBugs analysis is narrowed by <{name}>")
        if name == "excludeFilterFiles":
            return _fail(
                "backend-api/pom.xml must name exactly one exclude filter, "
                "excludeFilterFile spotbugs-exclude.xml"
            )
        if name == "excludeFilterFile":
            exclude_files.append("".join(child.itertext()).strip())
        if name == "effort":
            effort = (child.text or "").strip()
        if name == "threshold":
            threshold = (child.text or "").strip()
    if exclude_files != ["spotbugs-exclude.xml"]:
        return _fail("backend-api/pom.xml must name excludeFilterFile spotbugs-exclude.xml")
    if effort != "Max":
        return _fail(f"SpotBugs effort must be Max, not {effort!r}")
    if threshold != "Low":
        return _fail(f"SpotBugs threshold must be Low, not {threshold!r}")
    return 0


def compiled_class_count() -> int:
    if not CLASSES_DIR.is_dir():
        return 0
    return sum(1 for path in CLASSES_DIR.rglob("*.class") if path.is_file())


def check_complete_report() -> tuple[int, ET.Element | None]:
    compiled = compiled_class_count()
    if compiled <= 0:
        return _fail("SpotBugs report is incomplete: no compiled classes in target/classes"), None
    if not SPOTBUGS_XML.is_file():
        return _fail(f"SpotBugs report missing: {SPOTBUGS_XML}"), None
    raw = SPOTBUGS_XML.read_text(encoding="utf-8").strip()
    if not raw:
        return _fail("SpotBugs report is empty"), None
    try:
        root = ET.parse(SPOTBUGS_XML).getroot()
    except ET.ParseError as exc:
        return _fail(f"SpotBugs report does not parse: {exc}"), None
    errors_el = None
    summary = None
    for child in root.iter():
        name = _local(child.tag)
        if name == "Errors" and errors_el is None:
            errors_el = child
        if name == "FindBugsSummary" and summary is None:
            summary = child
    if errors_el is None:
        return _fail("SpotBugs report has no Errors section"), None
    errors = int(errors_el.get("errors") or 0) + len(
        [node for node in list(errors_el) if _local(node.tag) == "Error"]
    )
    missing = int(errors_el.get("missingClasses") or 0) + len(
        [node for node in list(errors_el) if _local(node.tag) == "MissingClass"]
    )
    if errors or missing:
        return _fail(f"SpotBugs report is incomplete: {errors} errors, {missing} missing classes"), None
    if summary is None:
        return _fail("SpotBugs report has no FindBugsSummary"), None
    analysed = int(summary.get("total_classes") or 0)
    if analysed < compiled:
        return (
            _fail(
                f"SpotBugs report covers {analysed} classes, fewer than {compiled} compiled classes"
            ),
            None,
        )
    return 0, root


def _bug_place(bug: ET.Element) -> tuple[str, str, str]:
    classname = ""
    method = ""
    line = ""
    first_line = ""
    deref_line = ""
    for child in bug.iter():
        name = _local(child.tag)
        if name == "Class" and not classname:
            classname = child.get("classname") or ""
        if name == "Method" and not method:
            method = child.get("name") or ""
        if name == "SourceLine":
            start = child.get("start") or ""
            if start and not first_line:
                first_line = start
            if child.get("role") == "SOURCE_LINE_DEREF" and start:
                deref_line = start
    return classname, method, deref_line or first_line


def check_null_paths(root: ET.Element) -> int:
    found = [bug for bug in root.findall(".//BugInstance") if bug.get("type") == NULL_PATH]
    if not found:
        return 0
    print(
        f"SpotBugs found {len(found)} unsuppressed {NULL_PATH} finding(s).",
        file=sys.stderr,
    )
    for bug in found:
        classname, method, line = _bug_place(bug)
        print(f"  {classname} {method} {line}", file=sys.stderr)
    print(
        "Fix the path: guard the value and answer 400, 404 or an empty value. "
        "Or justify a suppression in backend-api/spotbugs-exclude.xml: one exact class, "
        "the method when it has one, one exact pattern, and the reason as a comment inside the Match.",
        file=sys.stderr,
    )
    return 1


def enforce_spotbugs() -> int:
    for check in (check_filter, check_pom, check_suppressions):
        status = check()
        if status != 0:
            return status
    if SPOTBUGS_XML.is_file():
        SPOTBUGS_XML.unlink()
    command = [
        "mvn",
        "-q",
        "compile",
        "com.github.spotbugs:spotbugs-maven-plugin:spotbugs",
        "-pl",
        "backend-api",
        "-am",
        "-DskipSpotBugs=false",
    ]
    completed = subprocess.run(command, cwd=REPO_ROOT, check=False)
    if completed.returncode != 0:
        return _fail("SpotBugs analysis failed")
    status, root = check_complete_report()
    if status != 0 or root is None:
        return 1
    if check_null_paths(root) != 0:
        return 1
    baseline = load_baseline()
    max_allowed = int(baseline["spotbugs_max_bug_instances"])
    actual = count_spotbugs_instances()
    if actual > max_allowed:
        print(
            f"SpotBugs ratchet failed: {actual} findings (max allowed {max_allowed}). "
            f"Fix new bugs or drive to zero via #{baseline['zero_debt_issues']['spotbugs']}.",
            file=sys.stderr,
        )
        return 1
    print(f"SpotBugs ratchet passed ({actual} <= {max_allowed} findings).")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--tool", choices=("checkstyle", "spotbugs"), required=True)
    args = parser.parse_args()
    if args.tool == "checkstyle":
        return enforce_checkstyle()
    return enforce_spotbugs()


if __name__ == "__main__":
    sys.exit(main())
