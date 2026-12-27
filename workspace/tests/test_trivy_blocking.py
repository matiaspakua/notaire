#!/usr/bin/env python3
"""Guards the blocking Trivy filesystem scan (#712, CU78) and the release gate preparation (#2631)."""
import os
import tempfile
import unittest

import yaml

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CI_WORKFLOW = os.path.join(REPO_ROOT, ".github", "workflows", "ci.yml")
WORKFLOWS = os.path.join(REPO_ROOT, ".github", "workflows")
RUN_GATES = os.path.join(REPO_ROOT, "security", "run_gates.py")
GATE_MARKERS = (
    "run_gates.py",
    "preflight.sh",
    "run_pipeline.sh",
    "preflight_run.sh",
    "pipeline_run.sh",
)
PREP_SCRIPT = "ensure_local_tools.sh"


def trivy_steps() -> list[dict]:
    with open(CI_WORKFLOW, encoding="utf-8") as handle:
        workflow = yaml.safe_load(handle)
    steps = []
    for job in workflow["jobs"].values():
        for step in job.get("steps", []):
            if str(step.get("uses", "")).startswith("aquasecurity/trivy-action"):
                steps.append(step)
    if not steps:
        raise AssertionError("ci.yml has no trivy-action step")
    return steps


def trivy_fs_step() -> dict:
    for step in trivy_steps():
        if step.get("with", {}).get("scan-type") == "fs":
            return step
    raise AssertionError("security job has no filesystem trivy-action step")


def trivy_image_step() -> dict:
    for step in trivy_steps():
        if step.get("with", {}).get("scan-type") == "image":
            return step
    raise AssertionError("docker-build job has no image trivy-action step")


class TrivyBlockingTest(unittest.TestCase):
    def test_filesystem_scan_fails_the_build_on_high_and_critical(self):
        step = trivy_fs_step()["with"]
        self.assertEqual(str(step["exit-code"]), "1")
        self.assertEqual(step["severity"], "CRITICAL,HIGH")

    def test_filesystem_scan_ignores_unfixed_findings(self):
        self.assertTrue(trivy_fs_step()["with"]["ignore-unfixed"])

    def test_results_are_kept_when_the_scan_fails(self):
        with open(CI_WORKFLOW, encoding="utf-8") as handle:
            steps = yaml.safe_load(handle)["jobs"]["security"]["steps"]
        after = steps[steps.index(trivy_fs_step()) + 1:]
        for step in after:
            self.assertEqual(step.get("if"), "always()", step.get("name"))

    def test_no_blanket_trivyignore(self):
        path = os.path.join(REPO_ROOT, ".trivyignore")
        if not os.path.exists(path):
            return
        with open(path, encoding="utf-8") as handle:
            lines = [l.rstrip() for l in handle if l.strip()]
        for index, line in enumerate(lines):
            if not line.startswith("#"):
                self.assertTrue(lines[index - 1].startswith("#"), f"{line} has no justification")

    def test_local_gate_blocks_on_the_same_severities(self):
        with open(RUN_GATES, encoding="utf-8") as handle:
            text = handle.read()
        self.assertIn('"CRITICAL,HIGH"', text)
        self.assertNotIn("report-only until #282", text)

    def test_image_scan_fails_on_critical(self):
        step = trivy_image_step()["with"]
        self.assertEqual(str(step["exit-code"]), "1")
        self.assertEqual(step["severity"], "CRITICAL")


def _load_workflow(path: str) -> dict:
    with open(path, encoding="utf-8") as handle:
        data = yaml.safe_load(handle)
    if "on" not in data and True in data:
        data["on"] = data.pop(True)
    return data


def _step_run_lines(step: dict) -> list[str]:
    text = step.get("run")
    if not text:
        return []
    if isinstance(text, list):
        text = "\n".join(str(item) for item in text)
    lines = []
    for line in str(text).splitlines():
        stripped = line.strip()
        if not stripped or stripped.startswith("#"):
            continue
        lines.append(stripped)
    return lines


def _runs_gate(step: dict) -> bool:
    blob = "\n".join(_step_run_lines(step))
    return any(marker in blob for marker in GATE_MARKERS)


def _prep_kind(line: str) -> str | None:
    if PREP_SCRIPT not in line:
        return None
    if "--db" in line:
        return "db"
    if "--semgrep" in line or "--trivy" in line or "--check" in line:
        return None
    return "tools"


def _preparation_problems(workflow_name: str, job_id: str, job: dict) -> list[str]:
    steps = job.get("steps") or []
    if not any(_runs_gate(step) for step in steps):
        return []
    problems = []
    saw_tools = False
    saw_db = False
    saw_gate = False
    for step in steps:
        lines = _step_run_lines(step)
        kinds = [_prep_kind(line) for line in lines]
        prepares = any(kind in {"tools", "db"} for kind in kinds)
        if prepares:
            label = f"{workflow_name} job {job_id}"
            if saw_gate:
                problems.append(f"{label}: preparation comes after the gate")
            if "if" in step:
                problems.append(f"{label}: preparation has if")
            if step.get("continue-on-error"):
                problems.append(f"{label}: preparation has continue-on-error")
            if any("|| true" in line for line in lines):
                problems.append(f"{label}: preparation has || true")
            if "tools" in kinds:
                saw_tools = True
            if "db" in kinds:
                saw_db = True
        if _runs_gate(step):
            saw_gate = True
    if not saw_tools or not saw_db:
        problems.append(f"{workflow_name} job {job_id}: gate runs without preparing the scanners first")
    return problems


def _workflow_problems(path: str) -> list[str]:
    workflow = _load_workflow(path)
    name = os.path.basename(path)
    problems = []
    for job_id, job in (workflow.get("jobs") or {}).items():
        problems.extend(_preparation_problems(name, job_id, job or {}))
    return problems


def _write_workflow(directory: str, name: str, body: str) -> str:
    path = os.path.join(directory, name)
    with open(path, "w", encoding="utf-8") as handle:
        handle.write(body)
    return path


class ReleaseGatePreparationTest(unittest.TestCase):
    def test_every_job_that_runs_the_gate_prepares_it_first(self):
        problems = []
        for name in sorted(os.listdir(WORKFLOWS)):
            if name.endswith((".yml", ".yaml")):
                problems.extend(_workflow_problems(os.path.join(WORKFLOWS, name)))
        self.assertEqual([], problems, "; ".join(problems))

    def test_guard_names_a_job_without_preparation(self):
        fixtures = {
            "absent.yml": """
jobs:
  scan:
    steps:
      - run: python3 security/run_gates.py --profile ci --no-install
""",
            "later.yml": """
jobs:
  scan:
    steps:
      - run: python3 security/run_gates.py --profile ci --no-install
      - run: |
          bash security/tools/ensure_local_tools.sh
          bash security/tools/ensure_local_tools.sh --db
""",
            "other-job.yml": """
jobs:
  prepare:
    steps:
      - run: |
          bash security/tools/ensure_local_tools.sh
          bash security/tools/ensure_local_tools.sh --db
  scan:
    steps:
      - run: python3 security/run_gates.py --profile ci --no-install
""",
            "no-db.yml": """
jobs:
  scan:
    steps:
      - run: bash security/tools/ensure_local_tools.sh
      - run: python3 security/run_gates.py --profile ci --no-install
""",
            "comment.yml": """
jobs:
  scan:
    steps:
      - run: |
          # bash security/tools/ensure_local_tools.sh
          # bash security/tools/ensure_local_tools.sh --db
          python3 security/run_gates.py --profile ci --no-install
""",
            "conditional.yml": """
jobs:
  scan:
    steps:
      - if: github.event_name == 'push'
        run: |
          bash security/tools/ensure_local_tools.sh
          bash security/tools/ensure_local_tools.sh --db
      - run: python3 security/run_gates.py --profile ci --no-install
""",
            "allowed-fail.yml": """
jobs:
  scan:
    steps:
      - continue-on-error: true
        run: |
          bash security/tools/ensure_local_tools.sh
          bash security/tools/ensure_local_tools.sh --db
      - run: python3 security/run_gates.py --profile ci --no-install
""",
            "or-true.yml": """
jobs:
  scan:
    steps:
      - run: |
          bash security/tools/ensure_local_tools.sh || true
          bash security/tools/ensure_local_tools.sh --db
      - run: python3 security/run_gates.py --profile ci --no-install
""",
            "correct.yml": """
jobs:
  scan:
    steps:
      - run: |
          bash security/tools/ensure_local_tools.sh
          bash security/tools/ensure_local_tools.sh --db
      - run: python3 security/run_gates.py --profile ci --no-install
""",
        }
        with tempfile.TemporaryDirectory() as tmp:
            for name, body in fixtures.items():
                path = _write_workflow(tmp, name, body)
                problems = _workflow_problems(path)
                if name == "correct.yml":
                    self.assertEqual([], problems, problems)
                    continue
                self.assertTrue(problems, name)
                self.assertTrue(any(name in item and "scan" in item for item in problems), problems)

    def test_manual_run_of_ci_publishes_no_image(self):
        workflow = _load_workflow(CI_WORKFLOW)
        triggers = workflow["on"]
        self.assertIn("workflow_dispatch", triggers)
        with open(CI_WORKFLOW, encoding="utf-8") as handle:
            text = handle.read()
        self.assertNotIn("docker/login-action", text)
        self.assertNotIn("push: true", text)
        self.assertIn("push: false", text)

    def test_release_checks_are_not_loosened(self):
        workflow = _load_workflow(CI_WORKFLOW)
        triggers = workflow["on"]
        self.assertEqual(["v*", "notaire-v*"], triggers["push"]["tags"])
        self.assertIn("workflow_dispatch", triggers)
        self.assertNotIn("pull_request", triggers)
        job = workflow["jobs"]["security"]
        self.assertNotIn("continue-on-error", job)
        for step in job.get("steps") or []:
            self.assertNotEqual(True, step.get("continue-on-error"), step.get("name"))
        fs_step = trivy_fs_step()["with"]
        self.assertEqual(str(fs_step["exit-code"]), "1")
        self.assertEqual(fs_step["severity"], "CRITICAL,HIGH")
        self.assertFalse(os.path.exists(os.path.join(REPO_ROOT, ".trivyignore")))
        with open(CI_WORKFLOW, encoding="utf-8") as handle:
            text = handle.read()
        self.assertIn("python3 security/run_gates.py --profile ci --no-install", text)
        self.assertIn("python3 security/scan_secrets.py", text)


if __name__ == "__main__":
    unittest.main()
