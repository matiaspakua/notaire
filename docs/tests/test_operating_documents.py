#!/usr/bin/env python3
"""Operating documents never erase a volume, and Kubernetes pages warn first (#2612)."""

from __future__ import annotations

import re
import subprocess
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
VOLUME = re.compile(r"(down\s+--volumes|down\s+-v\b|volume\s+rm\b|volume\s+prune\b)")
KUBECTL = re.compile(r"\bkubectl apply\b")
KUSTOMIZE = re.compile(r"\bkustomize build\b[^\n]*overlays/")
WARNING = re.compile(r"pod restart loses the database", re.I)
ERASE_HEADING = "Erase a development installation"
SETUP = "docs/300-development/301-setup/README.md"
MANUAL = "docs/100-business/105-manuals/A_Manual de Instalación/Manual de Instalacion.md"
PLAN = ROOT / "docs" / "300-development" / "DEPLOYMENT-PLAN.md"
GUIDE = ROOT / "docs" / "200-architecture" / "209-deployment" / "README.md"
PROD_START = "docker compose -f docker-compose.prod.yml --env-file .env up -d --build"
SKIP_PREFIXES = (
    "docs/000-archive/",
    "docs/openspec/changes/",
    "docs/plan.d/",
    ".claude/",
    "infra/",
    "framework/",
)
SKIP_FILES = {"CHANGELOG.md"}


def tracked_markdown() -> list[str]:
    result = subprocess.run(
        ["git", "ls-files", "-z", "*.md"],
        cwd=ROOT,
        capture_output=True,
        check=True,
    )
    pages = []
    for raw in result.stdout.split(b"\0"):
        if not raw:
            continue
        line = raw.decode("utf-8")
        if line in SKIP_FILES:
            continue
        if any(line.startswith(prefix) for prefix in SKIP_PREFIXES):
            continue
        pages.append(line)
    return pages


def heading_at(lines: list[str], index: int) -> str:
    for cursor in range(index, -1, -1):
        if lines[cursor].startswith("#"):
            return lines[cursor].lstrip("#").strip()
    return ""


def deploy_command_at(text: str) -> int | None:
    found = []
    for match in KUBECTL.finditer(text):
        found.append(match.start())
    for match in KUSTOMIZE.finditer(text):
        found.append(match.start())
    return min(found) if found else None


def warning_before_command(text: str) -> bool:
    at = deploy_command_at(text)
    if at is None:
        return True
    before = text[:at]
    return bool(WARNING.search(before)) and "office" in before.lower()


HEADING = re.compile(r"^(#{1,6})\s+(.*)$")


def github_anchor(heading: str) -> str:
    """GitHub heading anchors: lower case, punctuation removed, spaces to hyphens."""
    text = heading.strip().lstrip("#").strip().lower()
    text = re.sub(r"[^\w\s-]", "", text)
    return re.sub(r"\s+", "-", text)


def section_for_anchor(text: str, anchor: str) -> str | None:
    lines = text.splitlines()
    start = None
    level = None
    in_fence = False
    for index, line in enumerate(lines):
        if line.startswith("```"):
            in_fence = not in_fence
            continue
        if in_fence:
            continue
        match = HEADING.match(line)
        if not match:
            continue
        if github_anchor(match.group(2)) == anchor:
            start = index
            level = len(match.group(1))
            break
    if start is None or level is None:
        return None
    collected = []
    in_fence = False
    for line in lines[start + 1 :]:
        if line.startswith("```"):
            in_fence = not in_fence
            collected.append(line)
            continue
        if not in_fence:
            match = HEADING.match(line)
            if match and len(match.group(1)) <= level:
                break
        collected.append(line)
    return "\n".join(collected)


def start_commands(text: str) -> list[str]:
    starts = []
    for block in re.findall(r"```(?:bash)?\n(.*?)```", text, re.S):
        for line in block.splitlines():
            command = line.strip()
            if command.startswith("bash workspace/stack/start") or (
                "docker compose" in command and " up" in command
            ):
                starts.append(command)
    return starts


class OperatingDocumentsTest(unittest.TestCase):
    def test_sample_pages_prove_the_kubernetes_rule(self):
        warning = "A pod restart loses the database. This installation must not hold an office's data.\n"
        samples = {
            "kubectl-before": warning + "kubectl apply -f rendered.yaml\n",
            "kubectl-after": "kubectl apply -f rendered.yaml\n" + warning,
            "kubectl-missing": "kubectl apply -f rendered.yaml\n",
            "kustomize-before": warning + "kustomize build infra/deploy/kustomize/overlays/staging\n",
            "kustomize-after": "kustomize build overlays/prod\n" + warning,
            "kustomize-missing": "kustomize build infra/deploy/kustomize/overlays/staging\n",
        }
        self.assertTrue(warning_before_command(samples["kubectl-before"]))
        self.assertFalse(warning_before_command(samples["kubectl-after"]))
        self.assertFalse(warning_before_command(samples["kubectl-missing"]))
        self.assertTrue(warning_before_command(samples["kustomize-before"]))
        self.assertFalse(warning_before_command(samples["kustomize-after"]))
        self.assertFalse(warning_before_command(samples["kustomize-missing"]))

    def test_no_operating_step_deletes_a_volume(self):
        """Bug: rollback and troubleshooting deleted volumes (#2612)."""
        offenders = []
        erase_elsewhere = []
        for relative in tracked_markdown():
            text = (ROOT / relative).read_text(encoding="utf-8")
            lines = text.splitlines()
            if ERASE_HEADING in text and relative != SETUP:
                erase_elsewhere.append(relative)
            for index, line in enumerate(lines):
                if VOLUME.search(line):
                    heading = heading_at(lines, index)
                    if relative == SETUP and heading == ERASE_HEADING:
                        continue
                    offenders.append(f"{relative}:{index + 1}:{heading}:{line.strip()}")
        self.assertEqual([], erase_elsewhere)
        self.assertEqual([], offenders)

    def test_kubernetes_pages_warn_before_the_deploy_command(self):
        offenders = []
        for relative in tracked_markdown():
            text = (ROOT / relative).read_text(encoding="utf-8")
            if deploy_command_at(text) is None:
                continue
            if not warning_before_command(text):
                offenders.append(relative)
        self.assertEqual([], offenders)
        plan = PLAN.read_text(encoding="utf-8")
        self.assertNotRegex(plan, r"kustomize build[^\n]*overlays/")
        self.assertNotIn("kubectl apply", plan)
        self.assertIn("209-deployment/README.md", plan)
        guide = GUIDE.read_text(encoding="utf-8")
        staging = guide.split("## Staging deployment", 1)[1]
        self.assertRegex(staging.split("## ", 1)[0], WARNING)

    def test_installation_manual_reaches_the_production_start_command(self):
        manual = (ROOT / MANUAL).read_text(encoding="utf-8")
        self.assertNotIn(
            "workspace/stack/start.sh",
            manual,
            "the installation manual still names the development start script",
        )
        links = re.findall(r"\(([^)]*README\.md[^)]*)\)", manual)
        self.assertTrue(links, "the manual has no guide link")
        href = links[0]
        self.assertIn("#", href, "the manual's guide link has no anchor")
        path, anchor = href.split("#", 1)
        self.assertTrue(path.endswith("README.md"), href)
        self.assertTrue(anchor, "the manual's guide link has an empty anchor")
        target = ((ROOT / MANUAL).parent / path).resolve()
        self.assertTrue(target.is_file(), target)
        text = target.read_text(encoding="utf-8")
        section = section_for_anchor(text, anchor)
        self.assertIsNotNone(section, f"no heading matches #{anchor}")
        starts = start_commands(section)
        self.assertTrue(starts, section)
        self.assertEqual(PROD_START, starts[0])


if __name__ == "__main__":
    unittest.main()
