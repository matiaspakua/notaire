#!/usr/bin/env python3
"""Guards Checkstyle/SpotBugs ratchet wiring in CI workflows (#566, #573)."""
import json
import os
import shutil
import stat
import subprocess
import tempfile
import unittest
from pathlib import Path

import yaml

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CI_WORKFLOW = os.path.join(REPO_ROOT, ".github", "workflows", "ci.yml")
PR_VALIDATION = os.path.join(REPO_ROOT, ".github", "workflows", "pr-validation.yml")
BASELINE = os.path.join(REPO_ROOT, "workspace", "ci", "quality-ratchet-baseline.json")
ENFORCER = os.path.join(REPO_ROOT, "workspace", "ci", "enforce-quality-ratchet.py")
FILTER = os.path.join(REPO_ROOT, "backend-api", "spotbugs-exclude.xml")
POM = os.path.join(REPO_ROOT, "backend-api", "pom.xml")
PREFLIGHT = os.path.join(REPO_ROOT, "workspace", "sdlc", "preflight.sh")


def load_workflow(name: str) -> dict:
    with open(os.path.join(REPO_ROOT, ".github", "workflows", name), encoding="utf-8") as handle:
        workflow = yaml.safe_load(handle)
    if "on" not in workflow and True in workflow:
        workflow["on"] = workflow.pop(True)
    return workflow


def step_runs(job: dict, needle: str) -> str | None:
    for step in job.get("steps", []):
        run = step.get("run")
        if isinstance(run, str) and needle in run:
            return run
    return None


class QualityRatchetCiTest(unittest.TestCase):
    def test_baseline_records_current_floors(self):
        with open(BASELINE, encoding="utf-8") as handle:
            data = json.load(handle)
        self.assertGreaterEqual(data["checkstyle_max_violations"], 1)
        self.assertGreaterEqual(data["spotbugs_max_bug_instances"], 0)
        self.assertEqual(data["zero_debt_issues"]["checkstyle"], 710)
        self.assertEqual(data["zero_debt_issues"]["spotbugs"], 711)

    def test_pr_validation_checkstyle_uses_ratchet_enforcer(self):
        lint_job = load_workflow("pr-validation.yml")["jobs"]["lint"]
        run = step_runs(lint_job, "enforce-quality-ratchet.py")
        self.assertIsNotNone(run)
        self.assertNotIn("|| true", run)

    def test_ci_quality_job_enforces_spotbugs_ratchet(self):
        quality_job = load_workflow("ci.yml")["jobs"]["quality"]
        run = step_runs(quality_job, "enforce-quality-ratchet.py")
        self.assertIsNotNone(run)
        self.assertIn("spotbugs", run)

    def test_ci_coverage_verify_passes_checkstyle_ratchet_properties(self):
        coverage_job = load_workflow("ci.yml")["jobs"]["coverage"]
        run = step_runs(coverage_job, "mvn verify")
        self.assertIsNotNone(run)
        self.assertIn("checkstyle.maxAllowedViolations", run)
        self.assertIn("checkstyle.failOnViolation=true", run)

    def test_enforcer_script_exists(self):
        self.assertTrue(os.path.isfile(ENFORCER))


EMPTY_FILTER = """<?xml version="1.0" encoding="UTF-8"?>
<FindBugsFilter>
    <!-- Each Match names one exact class, its method when it has one, one exact
         Bug pattern, and the reason as a comment inside the Match. -->
</FindBugsFilter>
"""

VALID_POM = """<?xml version="1.0" encoding="UTF-8"?>
<project>
  <build>
    <plugins>
      <plugin>
        <groupId>com.github.spotbugs</groupId>
        <artifactId>spotbugs-maven-plugin</artifactId>
        <configuration>
          <effort>Max</effort>
          <threshold>Low</threshold>
          <excludeFilterFile>spotbugs-exclude.xml</excludeFilterFile>
        </configuration>
      </plugin>
    </plugins>
  </build>
</project>
"""

VALID_ENTRY = """<?xml version="1.0" encoding="UTF-8"?>
<FindBugsFilter>
    <Match>
        <Class name="com.licensis.notaire.Example"/>
        <Method name="handle"/>
        <Bug pattern="NP_NULL_ON_SOME_PATH"/>
        <!-- Proven false alarm: the value is filled before this path. -->
    </Match>
</FindBugsFilter>
"""


def _complete_report(*, classes: int = 1, bugs: str = "", errors: int = 0, missing: int = 0) -> str:
    return (
        '<?xml version="1.0" encoding="UTF-8"?>\n'
        "<BugCollection version=\"4.10.5\">\n"
        f"{bugs}"
        f'  <Errors errors="{errors}" missingClasses="{missing}"/>\n'
        f'  <FindBugsSummary timestamp="1" total_classes="{classes}" total_bugs="0"/>\n'
        "</BugCollection>\n"
    )


def _null_path_bug(*, classname: str, method: str, line: int, nested: bool = False) -> str:
    source = classname.split("$")[0] if nested else classname
    return (
        '  <BugInstance type="NP_NULL_ON_SOME_PATH" priority="1" category="CORRECTNESS">\n'
        f'    <Class classname="{classname}"/>\n'
        f'    <Method classname="{classname}" name="{method}" signature="()V"/>\n'
        f'    <SourceLine classname="{source}" start="{line}" end="{line}"'
        ' sourcefile="Example.java" role="SOURCE_LINE_DEREF"/>\n'
        "  </BugInstance>\n"
    )


class SpotBugsNullPathGateTest(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="nota24-spotbugs-"))
        self.addCleanup(lambda: shutil.rmtree(self.root, ignore_errors=True))
        self._layout()

    def _layout(self) -> None:
        (self.root / "workspace" / "ci").mkdir(parents=True)
        shutil.copy2(ENFORCER, self.root / "workspace" / "ci" / "enforce-quality-ratchet.py")
        shutil.copy2(BASELINE, self.root / "workspace" / "ci" / "quality-ratchet-baseline.json")
        backend = self.root / "backend-api"
        (backend / "src" / "main" / "java").mkdir(parents=True)
        (backend / "target" / "classes").mkdir(parents=True)
        (backend / "target" / "classes" / "Example.class").write_bytes(b"class")
        (backend / "src" / "main" / "java" / "Example.java").write_text(
            "class Example {}\n", encoding="utf-8"
        )
        (backend / "spotbugs-exclude.xml").write_text(EMPTY_FILTER, encoding="utf-8")
        (backend / "pom.xml").write_text(VALID_POM, encoding="utf-8")
        self.bin = self.root / "bin"
        self.bin.mkdir()
        self.report_mode = "complete"
        self._write_mvn()

    def _write_mvn(self) -> None:
        mvn = self.bin / "mvn"
        mvn.write_text(
            "#!/usr/bin/env python3\n"
            "import os, pathlib, sys\n"
            "root = pathlib.Path(os.environ['SPOTBUGS_TREE'])\n"
            "mode = os.environ.get('SPOTBUGS_REPORT_MODE', 'complete')\n"
            "report = root / 'backend-api' / 'target' / 'spotbugsXml.xml'\n"
            "report.parent.mkdir(parents=True, exist_ok=True)\n"
            "if mode == 'skip':\n"
            "    sys.exit(0)\n"
            "if mode == 'cut':\n"
            "    report.write_text('<BugCollection>', encoding='utf-8')\n"
            "    sys.exit(0)\n"
            "if mode == 'empty':\n"
            "    report.write_text('', encoding='utf-8')\n"
            "    sys.exit(0)\n"
            "report.write_text(os.environ['SPOTBUGS_REPORT'], encoding='utf-8')\n"
            "sys.exit(0)\n",
            encoding="utf-8",
        )
        mvn.chmod(mvn.stat().st_mode | stat.S_IEXEC)

    def run_enforcer(self, report: str | None = None, mode: str = "complete"):
        env = os.environ.copy()
        env["PATH"] = str(self.bin) + os.pathsep + env.get("PATH", "")
        env["SPOTBUGS_TREE"] = str(self.root)
        env["SPOTBUGS_REPORT_MODE"] = mode
        env["SPOTBUGS_REPORT"] = report if report is not None else _complete_report()
        return subprocess.run(
            ["python3", str(self.root / "workspace" / "ci" / "enforce-quality-ratchet.py"), "--tool", "spotbugs"],
            cwd=self.root,
            env=env,
            capture_output=True,
            text=True,
            timeout=15,
        )

    def output(self, result: subprocess.CompletedProcess) -> str:
        return result.stdout + result.stderr

    def test_573_every_filter_entry_names_a_class_and_a_reason(self):
        delivered = Path(FILTER).read_text(encoding="utf-8")
        (self.root / "backend-api" / "spotbugs-exclude.xml").write_text(delivered, encoding="utf-8")
        passed = self.run_enforcer()
        self.assertEqual(0, passed.returncode, self.output(passed))

        (self.root / "backend-api" / "spotbugs-exclude.xml").write_text(VALID_ENTRY, encoding="utf-8")
        justified = self.run_enforcer()
        self.assertEqual(0, justified.returncode, self.output(justified))

        refused = {
            "no class": (
                "<FindBugsFilter><Match>"
                "<Bug pattern=\"NP_NULL_ON_SOME_PATH\"/>"
                "<!-- reason --></Match></FindBugsFilter>"
            ),
            "no reason": (
                "<FindBugsFilter><Match>"
                "<Class name=\"com.licensis.notaire.Example\"/>"
                "<Bug pattern=\"NP_NULL_ON_SOME_PATH\"/>"
                "</Match></FindBugsFilter>"
            ),
            "empty reason": (
                "<FindBugsFilter><Match>"
                "<Class name=\"com.licensis.notaire.Example\"/>"
                "<Bug pattern=\"NP_NULL_ON_SOME_PATH\"/>"
                "<!--   --></Match></FindBugsFilter>"
            ),
            "pattern of names": (
                "<FindBugsFilter><Match>"
                "<Class name=\"~.*Example\"/>"
                "<Bug pattern=\"NP_NULL_ON_SOME_PATH\"/>"
                "<!-- reason --></Match></FindBugsFilter>"
            ),
            "comma list": (
                "<FindBugsFilter><Match>"
                "<Class name=\"com.licensis.notaire.A,com.licensis.notaire.B\"/>"
                "<Bug pattern=\"NP_NULL_ON_SOME_PATH\"/>"
                "<!-- reason --></Match></FindBugsFilter>"
            ),
            "no pattern": (
                "<FindBugsFilter><Match>"
                "<Class name=\"com.licensis.notaire.Example\"/>"
                "<!-- reason --></Match></FindBugsFilter>"
            ),
            "code NP": (
                "<FindBugsFilter><Match>"
                "<Class name=\"com.licensis.notaire.Example\"/>"
                "<Bug code=\"NP\"/>"
                "<!-- reason --></Match></FindBugsFilter>"
            ),
            "Or": (
                "<FindBugsFilter><Match><Or>"
                "<Class name=\"com.licensis.notaire.Example\"/>"
                "</Or>"
                "<Bug pattern=\"NP_NULL_ON_SOME_PATH\"/>"
                "<!-- reason --></Match></FindBugsFilter>"
            ),
        }
        for name, text in refused.items():
            with self.subTest(form=name):
                (self.root / "backend-api" / "spotbugs-exclude.xml").write_text(text, encoding="utf-8")
                result = self.run_enforcer()
                self.assertNotEqual(0, result.returncode, f"{name} passed:\n{self.output(result)}")
                self.assertTrue(self.output(result).strip(), f"{name} failed with no message")

    def test_573_the_build_reads_the_filter_and_does_not_narrow_the_analysis(self):
        shutil.copy2(POM, self.root / "backend-api" / "pom.xml")
        shutil.copy2(FILTER, self.root / "backend-api" / "spotbugs-exclude.xml")
        passed = self.run_enforcer()
        self.assertEqual(0, passed.returncode, self.output(passed))

        narrowed = {
            "omitVisitors": VALID_POM.replace(
                "</configuration>",
                "<omitVisitors>FindNullDeref</omitVisitors></configuration>",
            ),
            "visitors": VALID_POM.replace(
                "</configuration>",
                "<visitors>FindDeadLocalStores</visitors></configuration>",
            ),
            "onlyAnalyze": VALID_POM.replace(
                "</configuration>",
                "<onlyAnalyze>com.licensis.notaire.Example</onlyAnalyze></configuration>",
            ),
            "includeFilterFile": VALID_POM.replace(
                "</configuration>",
                "<includeFilterFile>include.xml</includeFilterFile></configuration>",
            ),
            "excludeBugsFile": VALID_POM.replace(
                "</configuration>",
                "<excludeBugsFile>bugs.xml</excludeBugsFile></configuration>",
            ),
            "effort below Max": VALID_POM.replace("<effort>Max</effort>", "<effort>Default</effort>"),
            "threshold above Low": VALID_POM.replace(
                "<threshold>Low</threshold>", "<threshold>Medium</threshold>"
            ),
            "pom without the filter": VALID_POM.replace(
                "<excludeFilterFile>spotbugs-exclude.xml</excludeFilterFile>", ""
            ),
        }
        for name, text in narrowed.items():
            with self.subTest(form=name):
                (self.root / "backend-api" / "pom.xml").write_text(text, encoding="utf-8")
                result = self.run_enforcer()
                self.assertNotEqual(0, result.returncode, f"{name} passed:\n{self.output(result)}")

        (self.root / "backend-api" / "pom.xml").write_text(VALID_POM, encoding="utf-8")
        (self.root / "backend-api" / "src" / "main" / "java" / "Hidden.java").write_text(
            "@SuppressFBWarnings(\"NP_NULL_ON_SOME_PATH\")\nclass Hidden {}\n",
            encoding="utf-8",
        )
        suppressed = self.run_enforcer()
        self.assertNotEqual(0, suppressed.returncode, self.output(suppressed))
        self.assertIn("SuppressFBWarnings", self.output(suppressed))

    def test_573_a_second_exclude_file_cannot_hide_a_null_path(self):
        """A comma list, excludeFilterFiles, or another path must not silence a null path."""
        broad = """<?xml version="1.0" encoding="UTF-8"?>
<FindBugsFilter>
    <Match>
        <Bug pattern="NP_NULL_ON_SOME_PATH"/>
    </Match>
</FindBugsFilter>
"""
        (self.root / "backend-api" / "hide-nulls.xml").write_text(broad, encoding="utf-8")
        decoy = self.root / "backend-api" / "decoy"
        decoy.mkdir()
        (decoy / "spotbugs-exclude.xml").write_text(broad, encoding="utf-8")
        forms = {
            "comma second file": VALID_POM.replace(
                "<excludeFilterFile>spotbugs-exclude.xml</excludeFilterFile>",
                "<excludeFilterFile>spotbugs-exclude.xml,hide-nulls.xml</excludeFilterFile>",
            ),
            "excludeFilterFiles list": VALID_POM.replace(
                "<excludeFilterFile>spotbugs-exclude.xml</excludeFilterFile>",
                "<excludeFilterFiles>"
                "<excludeFilterFile>spotbugs-exclude.xml</excludeFilterFile>"
                "<excludeFilterFile>hide-nulls.xml</excludeFilterFile>"
                "</excludeFilterFiles>",
            ),
            "other path with same filename": VALID_POM.replace(
                "<excludeFilterFile>spotbugs-exclude.xml</excludeFilterFile>",
                "<excludeFilterFile>decoy/spotbugs-exclude.xml</excludeFilterFile>",
            ),
        }
        for name, text in forms.items():
            with self.subTest(form=name):
                (self.root / "backend-api" / "pom.xml").write_text(text, encoding="utf-8")
                result = self.run_enforcer()
                self.assertNotEqual(0, result.returncode, f"{name} passed:\n{self.output(result)}")
                self.assertTrue(self.output(result).strip(), f"{name} failed with no message")

    def test_an_incomplete_or_old_report_never_passes(self):
        cases = {
            "missing": ("skip", None),
            "cut": ("cut", None),
            "empty": ("empty", None),
            "errors": ("complete", _complete_report(errors=1)),
            "missing classes": ("complete", _complete_report(missing=1)),
            "fewer classes": ("complete", _complete_report(classes=0)),
        }
        for name, (mode, report) in cases.items():
            with self.subTest(form=name):
                result = self.run_enforcer(report=report, mode=mode)
                self.assertNotEqual(0, result.returncode, f"{name} passed:\n{self.output(result)}")

        stale = self.root / "backend-api" / "target" / "spotbugsXml.xml"
        stale.write_text(_complete_report(), encoding="utf-8")
        old = self.run_enforcer(mode="skip")
        self.assertNotEqual(0, old.returncode, "an old report passed:\n" + self.output(old))

        (self.root / "backend-api" / "target" / "classes" / "Other.class").write_bytes(b"class")
        fewer = self.run_enforcer(report=_complete_report(classes=1))
        self.assertNotEqual(0, fewer.returncode, self.output(fewer))

    def test_573_a_null_path_fails_below_the_maximum_and_names_its_place(self):
        class_bug = _complete_report(
            bugs=_null_path_bug(classname="com.licensis.notaire.Copy", method="create", line=41)
        )
        class_result = self.run_enforcer(report=class_bug)
        class_text = self.output(class_result)
        self.assertNotEqual(0, class_result.returncode, class_text)
        self.assertIn("com.licensis.notaire.Copy", class_text)
        self.assertIn("create", class_text)
        self.assertIn("41", class_text)
        self.assertIn("400", class_text)
        self.assertIn("404", class_text)

        nested_bug = _complete_report(
            bugs=_null_path_bug(
                classname="com.licensis.notaire.Copy$Inner",
                method="read",
                line=17,
                nested=True,
            )
        )
        nested_result = self.run_enforcer(report=nested_bug)
        nested_text = self.output(nested_result)
        self.assertNotEqual(0, nested_result.returncode, nested_text)
        self.assertIn("com.licensis.notaire.Copy$Inner", nested_text)
        self.assertIn("read", nested_text)
        self.assertIn("17", nested_text)

        other = _complete_report(
            bugs=(
                '  <BugInstance type="NP_LOAD_OF_KNOWN_NULL_VALUE" priority="1">\n'
                '    <Class classname="com.licensis.notaire.Copy"/>\n'
                "  </BugInstance>\n"
            )
        )
        other_result = self.run_enforcer(report=other)
        self.assertEqual(0, other_result.returncode, self.output(other_result))

        quality_job = load_workflow("ci.yml")["jobs"]["quality"]
        run = step_runs(quality_job, "enforce-quality-ratchet.py")
        self.assertIsNotNone(run)
        self.assertIn("spotbugs", run)
        self.assertNotIn("|| true", run)
        for step in quality_job.get("steps", []):
            if isinstance(step.get("run"), str) and "enforce-quality-ratchet.py" in step["run"]:
                self.assertNotEqual(True, step.get("continue-on-error"))

    def test_preflight_stops_on_a_null_path_before_the_kit_records_a_pass(self):
        tree = Path(tempfile.mkdtemp(prefix="nota24-preflight-"))
        self.addCleanup(lambda: shutil.rmtree(tree, ignore_errors=True))
        log = tree / "calls.log"

        def copy(relative: str) -> None:
            src = Path(REPO_ROOT) / relative
            dest = tree / relative
            dest.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, dest)

        def stub(relative: str, body: str) -> None:
            path = tree / relative
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(body, encoding="utf-8")
            path.chmod(path.stat().st_mode | stat.S_IEXEC)

        for relative in (
            "workspace/sdlc/preflight.sh",
            "workspace/sdlc/rewrite_preflight_github_summary.py",
            "workspace/sdlc/empty_stack.sh",
            "workspace/sdlc/stack_lock.sh",
        ):
            if (Path(REPO_ROOT) / relative).is_file():
                copy(relative)
        stub(
            "framework/ai-sdlc/gates/preflight_run.sh",
            "#!/bin/bash\necho kit-preflight \"$@\" >> \"$GATE_LOG\"\nexit 0\n",
        )
        stub(
            "workspace/stack/start.sh",
            "#!/bin/bash\necho start \"$@\" >> \"$GATE_LOG\"\nexit 0\n",
        )
        (tree / ".env").write_text("POSTGRES_PASSWORD=admin\n", encoding="utf-8")

        def run(args: list[str], enforcer_body: str):
            if log.is_file():
                log.unlink()
            stub("workspace/ci/enforce-quality-ratchet.py", enforcer_body)
            env = os.environ.copy()
            env["GATE_LOG"] = str(log)
            env["AISDLC_REPO_ROOT"] = str(tree)
            env["PATH"] = str(tree / "bin") + os.pathsep + env.get("PATH", "")
            return subprocess.run(
                ["bash", str(tree / "workspace/sdlc/preflight.sh"), *args],
                cwd=tree,
                env=env,
                capture_output=True,
                text=True,
                timeout=20,
            )

        failing = (
            "#!/usr/bin/env python3\n"
            "import os, pathlib, sys\n"
            "pathlib.Path(os.environ['GATE_LOG']).write_text('enforcer\\n', encoding='utf-8')\n"
            "print('NP_NULL_ON_SOME_PATH com.licensis.notaire.Copy create 41', file=sys.stderr)\n"
            "sys.exit(1)\n"
        )
        failed = run([], failing)
        calls = log.read_text(encoding="utf-8") if log.is_file() else ""
        self.assertNotEqual(0, failed.returncode, failed.stdout + failed.stderr)
        self.assertIn("enforcer", calls)
        self.assertNotIn("kit-preflight", calls)

        passing = (
            "#!/usr/bin/env python3\n"
            "import os, pathlib, sys\n"
            "pathlib.Path(os.environ['GATE_LOG']).write_text('enforcer\\n', encoding='utf-8')\n"
            "sys.exit(0)\n"
        )
        ok = run([], passing)
        calls = log.read_text(encoding="utf-8") if log.is_file() else ""
        self.assertEqual(0, ok.returncode, ok.stdout + ok.stderr)
        self.assertIn("enforcer", calls)
        self.assertIn("kit-preflight", calls)
        self.assertLess(calls.index("enforcer"), calls.index("kit-preflight"))

        skipped = run(["--fast"], failing)
        calls = log.read_text(encoding="utf-8") if log.is_file() else ""
        self.assertEqual(0, skipped.returncode, skipped.stdout + skipped.stderr)
        self.assertNotIn("enforcer", calls)
        self.assertIn("kit-preflight", calls)


if __name__ == "__main__":
    unittest.main()

