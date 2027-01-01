#!/usr/bin/env python3
"""Guards #1958 (CU76): Notaire is the first adopter of the stack-agnostic AI SDLC framework.

The kit lives in framework/ai-sdlc and knows nothing about Notaire; Notaire's profile
(.aisdlc/aisdlc.toml) maps the framework stages onto the existing scripts. Two rules that
were prose only are now mechanical: baselines only shrink against main, and the skills
catalog stays unique, described, and generic where it claims to be.

Run with: python3 workspace/tests/test_aisdlc_adoption.py
"""
from __future__ import annotations

import json
import subprocess
import sys
import unittest
from pathlib import Path

import yaml

REPO_ROOT = Path(__file__).resolve().parents[2]
KIT = REPO_ROOT / "framework" / "ai-sdlc"
AISDLC = KIT / "bin" / "aisdlc"
PROFILE = REPO_ROOT / ".aisdlc" / "aisdlc.toml"
PREFLIGHT = REPO_ROOT / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh"
PROCESS = REPO_ROOT / ".github" / "workflows" / "sdlc-process.yml"
BASELINES = (
    "backend-api/src/test/resources/architecture/hexagon-baseline.txt",
    "backend-api/src/test/resources/architecture/usecase-cycle-baseline.txt",
    "backend-api/src/test/resources/architecture/controller-loose-returns.txt",
    "backend-api/src/test/resources/architecture/entity-dto-mapping.txt",
    "frontend/eslint-suppressions.json",
)


def aisdlc(*args: str) -> subprocess.CompletedProcess:
    return subprocess.run(
        [sys.executable, str(AISDLC), "--profile", str(PROFILE), *args],
        cwd=REPO_ROOT,
        capture_output=True,
        text=True,
    )


def process_steps(job: str) -> list[dict]:
    workflow = yaml.safe_load(PROCESS.read_text(encoding="utf-8"))
    return workflow["jobs"][job]["steps"]


class NotaireProfileTest(unittest.TestCase):
    def test_profile_passes_doctor(self):
        result = aisdlc("doctor")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_profile_ratchets_every_architecture_baseline(self):
        text = PROFILE.read_text(encoding="utf-8")
        for baseline in BASELINES:
            self.assertIn(f'file = "{baseline}"', text)

    def test_skills_catalog_passes_the_lint(self):
        result = aisdlc("skills")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_new_frontend_skills_are_committed_and_cataloged(self):
        catalog = (REPO_ROOT / ".claude" / "skills" / "README.md").read_text(encoding="utf-8")
        for name in ("ui-design", "motion-design"):
            self.assertTrue((REPO_ROOT / ".claude" / "skills" / name / "SKILL.md").is_file(), name)
            self.assertIn(f"`{name}`", catalog)


class WiringTest(unittest.TestCase):
    def test_framework_is_a_registered_module(self):
        modules = yaml.safe_load((REPO_ROOT / "workspace" / "modules.yaml").read_text(encoding="utf-8"))["modules"]
        self.assertIn("ai-sdlc-framework", modules)
        self.assertEqual("framework/ai-sdlc", modules["ai-sdlc-framework"]["path"])

    def test_framework_is_submodule_pinned_to_owner_approved_main(self):
        import configparser
        import subprocess

        gitmodules = REPO_ROOT / ".gitmodules"
        self.assertTrue(gitmodules.is_file())
        parser = configparser.ConfigParser()
        parser.read(gitmodules)
        paths = {parser[s].get("path"): parser[s].get("url") for s in parser.sections()}
        self.assertIn("framework/ai-sdlc", paths)
        self.assertIn("draclab/ai_sdlc", paths["framework/ai-sdlc"])
        recorded = subprocess.check_output(
            ["git", "ls-files", "-s", "framework/ai-sdlc"],
            cwd=REPO_ROOT,
            text=True,
        ).split()
        self.assertEqual("160000", recorded[0])
        # maint/1.1 tip: reports 2.0.0, includes ai_sdlc#29 and #70 (preflight lanes). No git tag exists for it.
        # This commit makes temporary files honour TMPDIR.
        expected = "27918ec2326f0093613d1cbb7f4baa6ff7550a99"
        self.assertEqual(expected, recorded[1])
        checked_out = subprocess.check_output(
            ["git", "rev-parse", "HEAD"],
            cwd=KIT,
            text=True,
        ).strip()
        self.assertEqual(expected, checked_out)
        version = (KIT / "aisdlc" / "__init__.py").read_text(encoding="utf-8")
        self.assertIn('__version__ = "2.0.0"', version)

    def test_no_current_file_names_the_former_kit_pin(self):
        recorded = subprocess.check_output(
            ["git", "ls-files", "-s", "framework/ai-sdlc"],
            cwd=REPO_ROOT,
            text=True,
        ).split()
        staged = recorded[1]
        short = staged[:7]
        current = (
            REPO_ROOT / "AGENTS.md",
            REPO_ROOT / "README.md",
            REPO_ROOT / "CHANGELOG.md",
            REPO_ROOT / "docs" / "300-development" / "306-ai-sdlc-framework" / "ai_sdlc_framework.md",
            REPO_ROOT / "docs" / "300-development" / "MULTI-TEAM-CONTRACT.md",
            REPO_ROOT / "docs" / "openspec" / "specs" / "ai-sdlc-kit-adoption" / "spec.md",
            REPO_ROOT / "github-page" / "lib" / "docs-content.ts",
            REPO_ROOT / "workspace" / "modules.yaml",
        )
        for path in current:
            self.assertIn(short, path.read_text(encoding="utf-8"), str(path.relative_to(REPO_ROOT)))

        former = "a6437e3"
        excluded = {
            "workspace/tests/test_aisdlc_adoption.py",
            "docs/openspec/changes/one-architecture-model.md",
        }
        tracked = subprocess.check_output(
            ["git", "ls-files"],
            cwd=REPO_ROOT,
            text=True,
        ).splitlines()
        offenders = []
        for relative in tracked:
            if relative in excluded:
                continue
            path = REPO_ROOT / relative
            if not path.is_file():
                continue
            try:
                text = path.read_text(encoding="utf-8")
            except (UnicodeDecodeError, OSError):
                continue
            if former in text:
                offenders.append(relative)
        self.assertEqual([], offenders)

    def test_profile_declares_signal_stage(self):
        """#2159: cheap signal stage = ratchet + skills so preflight can record evidence."""
        listed = aisdlc("gate", "--list")
        self.assertEqual(0, listed.returncode, listed.stdout + listed.stderr)
        self.assertRegex(listed.stdout, r"(?m)^signal\b")
        text = PROFILE.read_text(encoding="utf-8")
        self.assertIn('stage = "signal"', text)
        self.assertIn("aisdlc ratchet --base {base}", text)
        self.assertIn("aisdlc skills", text)

    def test_preflight_runs_signal_stage_and_kit_tests(self):
        text = PREFLIGHT.read_text(encoding="utf-8")
        self.assertIn("aisdlc --profile .aisdlc/aisdlc.toml gate signal --base origin/main", text)
        # Direct top-level ratchet/skills runs would skip record_stage; CI may still call them.
        self.assertNotRegex(text, r'(?m)^run "baseline ratchet')
        self.assertNotRegex(text, r'(?m)^run "skills catalog lint"')
        self.assertIn("python3 -m unittest discover -s framework/ai-sdlc/tests", text)

    def test_signal_stage_records_evidence_ledger(self):
        ledger = REPO_ROOT / ".aisdlc" / "evidence" / "ledger.jsonl"
        before_lines = ledger.read_text(encoding="utf-8").splitlines() if ledger.is_file() else []
        result = aisdlc("gate", "signal", "--base", "origin/main")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        after_lines = ledger.read_text(encoding="utf-8").splitlines()
        self.assertGreater(len(after_lines), len(before_lines))
        newest = json.loads(after_lines[-1])
        self.assertEqual("signal", newest.get("stage"))
        self.assertTrue(newest.get("ok"), newest)
        report = aisdlc("report", "--json")
        self.assertEqual(0, report.returncode, report.stdout + report.stderr)
        payload = json.loads(report.stdout)
        self.assertGreaterEqual(payload.get("runs", 0), 1)

    def test_process_checks_run_ratchet_skills_and_kit_tests(self):
        runs = "\n".join(step.get("run", "") for step in process_steps("process-checks"))
        self.assertIn('ratchet --base "$BASE_SHA"', runs)
        self.assertIn("aisdlc --profile .aisdlc/aisdlc.toml skills", runs)
        self.assertIn("python3 -m unittest discover -s framework/ai-sdlc/tests", runs)

    def test_main_health_has_origin_main_for_base_scoped_tests(self):
        """#2440: on a tag run the checkout had no origin/main, so the signal and committer tests failed."""
        steps = process_steps("main-health")
        checkout = next(step for step in steps if str(step.get("uses", "")).startswith("actions/checkout"))
        self.assertEqual(0, (checkout.get("with") or {}).get("fetch-depth"))
        runs = "\n".join(step.get("run", "") for step in steps)
        self.assertIn("refs/remotes/origin/main", runs)

    def test_main_health_runs_kit_tests_and_skills_lint(self):
        runs = "\n".join(step.get("run", "") for step in process_steps("main-health"))
        self.assertIn("aisdlc --profile .aisdlc/aisdlc.toml skills", runs)
        self.assertIn("python3 -m unittest discover -s framework/ai-sdlc/tests", runs)

    def test_evidence_ledger_is_not_committed(self):
        self.assertIn(".aisdlc/evidence/", (REPO_ROOT / ".gitignore").read_text(encoding="utf-8"))

    def test_committer_owner_runtime_is_evaluable_and_advisory(self):
        """#2175: Owner runtime_* makes committer evaluable; required stays false."""
        text = PROFILE.read_text(encoding="utf-8")
        self.assertIn("[committer]", text)
        self.assertIn("aisdlc committer --base {base}", text)
        self.assertIn("Matias Miguez", text)
        self.assertIn("matiaspakua@gmail.com", text)
        self.assertRegex(text, r"(?m)^required\s*=\s*false\s*$")
        listed = aisdlc("gate", "--list")
        self.assertEqual(0, listed.returncode, listed.stdout + listed.stderr)
        self.assertIn("sole-committer", listed.stdout.lower())
        result = aisdlc("committer", "--base", "origin/main", "--json")
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        payload = json.loads(result.stdout)
        self.assertNotEqual("no-evaluable", payload["status"])
        self.assertIn(payload["status"], ("pass", "fail"))
        self.assertIs(False, payload.get("required"))
        combined = (result.stdout + result.stderr).lower()
        self.assertNotIn("sandbox", combined)
        self.assertNotRegex(combined, r"\bis (an )?os isolat|\bis isolated\b|\bprovides isolation\b")


class ReportTest(unittest.TestCase):
    REPORT = REPO_ROOT / "docs" / "300-development" / "306-ai-sdlc-framework" / "ai_sdlc_framework.md"

    def test_report_exists_and_separates_evidence_from_inference(self):
        text = self.REPORT.read_text(encoding="utf-8")
        for heading in ("Evidence", "Inference", "Open questions", "Iteration 1", "Iteration 2", "Iteration 3"):
            self.assertIn(heading, text)
        self.assertGreaterEqual(text.count("```mermaid"), 5)

    def test_report_svg_assets_exist_and_are_accessible(self):
        for svg in sorted((self.REPORT.parent / "assets").glob("*.svg")):
            with self.subTest(svg.name):
                text = svg.read_text(encoding="utf-8")
                self.assertIn("<title", text)
                self.assertIn('role="img"', text)
                self.assertIn(f"assets/{svg.name}", self.REPORT.read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main()
