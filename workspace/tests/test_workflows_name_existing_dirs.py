#!/usr/bin/env python3
"""Guards #2526: a workflow step never names a directory of this repository that does not exist.

testing/e2e and testing/tests moved to notaire-testing (#2514); sdlc-process still ran ``npm ci`` in ``testing/e2e`` and
``unittest discover -s testing/tests``, so its Main Health job failed on the tag. Paths inside a submodule are skipped:
they exist only once the job initialises it.

Run with: python3 workspace/tests/test_workflows_name_existing_dirs.py
"""
from __future__ import annotations

import configparser
import re
import unittest
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[2]
WORKFLOWS = ROOT / ".github" / "workflows"


def submodules(root: Path) -> list[str]:
    parser = configparser.ConfigParser()
    parser.read(root / ".gitmodules")
    return [parser[section]["path"] for section in parser.sections() if "path" in parser[section]]


def named_dirs(workflow: dict) -> list[str]:
    """Directories a workflow's steps name: ``working-directory`` and ``unittest discover -s <dir>``."""
    found = []
    for job in (workflow.get("jobs") or {}).values():
        for step in job.get("steps") or []:
            if step.get("working-directory"):
                found.append(str(step["working-directory"]))
            found += re.findall(r"unittest discover -s (\S+)", str(step.get("run", "")))
    return found


def missing(dirs: list[str], root: Path, skip: list[str]) -> list[str]:
    return [d for d in dirs if "${{" not in d and not any(d == s or d.startswith(s + "/") for s in skip)
            and not (root / d).is_dir()]


class WorkflowsNameExistingDirsTest(unittest.TestCase):
    def test_every_named_directory_exists(self) -> None:
        skip = submodules(ROOT)
        problems = []
        for path in sorted(WORKFLOWS.glob("*.yml")):
            problems += [f"{path.name}: {d}" for d in missing(named_dirs(yaml.safe_load(path.read_text())), ROOT, skip)]
        self.assertEqual(problems, [], "workflow steps that name a directory this repository does not have")

    def test_a_moved_directory_is_reported_and_a_submodule_path_is_not(self) -> None:
        workflow = {"jobs": {"j": {"steps": [
            {"working-directory": "testing/e2e", "run": "npm ci"},
            {"run": "python3 -m unittest discover -s infra/tests\npython3 -m unittest discover -s workspace/tests"},
        ]}}}
        self.assertEqual(missing(named_dirs(workflow), ROOT, ["infra"]), ["testing/e2e"])


if __name__ == "__main__":
    unittest.main()
