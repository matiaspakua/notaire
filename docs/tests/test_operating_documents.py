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
        ["git", "ls-files", "*.md"],
        cwd=ROOT,
        capture_output=True,
        text=True,
        check=True,
    )
    pages = []
    for line in result.stdout.splitlines():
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


class OperatingDocumentsTest(unittest.TestCase):
    def test_sample_pages_prove_the_kubernetes_rule(self):
        warning = "A pod restart loses the database. This installation must not hold an office's data.\n"
        samples = {
            "kubectl-before": warning + "kubectl apply -f rendered.yaml\n",
            "kubectl-after": "kubectl apply -f rendered.yaml\n" + warning,
            "kubectl-missing": "kubectl apply -f rendered.yaml\n",
            "kustomize-before": warning + "kustomize build deploy/kustomize/overlays/staging\n",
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
        link = re.search(r"\(([^)]+README\.md)\)", manual)
        self.assertIsNotNone(link, "the manual has no guide link")
        target = ((ROOT / MANUAL).parent / link.group(1)).resolve()
        self.assertTrue(target.is_file(), target)
        text = target.read_text(encoding="utf-8")
        starts = []
        for block in re.findall(r"```(?:bash)?\n(.*?)```", text, re.S):
            for line in block.splitlines():
                command = line.strip()
                if command.startswith("bash workspace/stack/start") or (
                    "docker compose" in command and " up" in command
                ):
                    starts.append(command)
        self.assertTrue(starts, text)
        self.assertEqual(PROD_START, starts[0])


if __name__ == "__main__":
    unittest.main()
