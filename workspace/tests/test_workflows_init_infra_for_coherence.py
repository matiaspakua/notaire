#!/usr/bin/env python3
"""Guards #2526: a workflow job that runs the product version coherence check initialises the ``infra`` submodule.

``infra/`` is a submodule since the four-repository split (#2512). ``check-product-version-coherence.py`` reads
``infra/deploy/kustomize/...``; a job that checks out without initialising it fails with "… is missing". The release
cut (release-please.yml) failed this way for v0.12.0, and cd.yml's coherence job would have failed on the tag.

Run with: python3 workspace/tests/test_workflows_init_infra_for_coherence.py
"""
from __future__ import annotations

import unittest
from pathlib import Path

import yaml

WORKFLOWS = Path(__file__).resolve().parents[2] / ".github" / "workflows"
COHERENCE = "check-product-version-coherence.py"


def step_text(step: dict) -> str:
    return " ".join(str(step.get(key, "")) for key in ("run", "uses"))


def inits_infra(step: dict) -> bool:
    text = step_text(step)
    return ("submodule update" in text and "infra" in text) or "checkout-with-submodules" in text


def jobs_without_infra(workflow: dict) -> list[str]:
    """Jobs that run the coherence check before any step initialises ``infra``."""
    missing = []
    for name, job in (workflow.get("jobs") or {}).items():
        ready = False
        for step in job.get("steps") or []:
            if inits_infra(step):
                ready = True
            if COHERENCE in step_text(step) and not ready:
                missing.append(name)
                break
    return missing


class CoherenceJobsInitInfraTest(unittest.TestCase):
    def test_every_coherence_job_initialises_infra_first(self) -> None:
        problems = []
        for path in sorted(WORKFLOWS.glob("*.yml")):
            missing = jobs_without_infra(yaml.safe_load(path.read_text()))
            problems += [f"{path.name}: {job}" for job in missing]
        self.assertEqual(problems, [], "jobs that run the coherence check without the infra submodule")

    def test_a_job_that_checks_out_only_is_reported(self) -> None:
        workflow = {"jobs": {"cut": {"steps": [{"uses": "actions/checkout@v7"}, {"run": f"python3 {COHERENCE}"}]}}}
        self.assertEqual(jobs_without_infra(workflow), ["cut"])

    def test_a_job_that_initialises_infra_first_passes(self) -> None:
        workflow = {"jobs": {"cut": {"steps": [
            {"uses": "actions/checkout@v7"},
            {"run": "git submodule update --init --depth 1 infra security"},
            {"run": f"python3 {COHERENCE}"},
        ]}}}
        self.assertEqual(jobs_without_infra(workflow), [])


if __name__ == "__main__":
    unittest.main()
