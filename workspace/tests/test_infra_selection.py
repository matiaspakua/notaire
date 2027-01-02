#!/usr/bin/env python3
"""Infrastructure tests run only when the change can affect them (#2655, CU76)."""
from __future__ import annotations

import json
import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SELECTION = ROOT / "workspace" / "sdlc" / "infra_selection.py"
INPUTS = ROOT / "workspace" / "sdlc" / "infra_test_inputs.json"
PIN = ROOT / "workspace" / "sdlc" / "infra_pin.json"
INFRA_TESTS = ROOT / "infra" / "tests"

ALWAYS = "test_infra_standalone.py"
ONLY_INFRA = "test_resilience_copies.py"
READS_PROD = (
    "test_local_tools_no_login.py",
    "test_prod_auth_config.py",
    "test_production_recovery.py",
    "test_prod_compose.py",
    "test_staging_kustomize.py",
)
SELECTION_FILES = (
    "workspace/sdlc/preflight.sh",
    "workspace/sdlc/run_self_tests.py",
    "workspace/sdlc/infra_selection.py",
    "workspace/sdlc/infra_reads_guard.py",
    "workspace/sdlc/infra_test_inputs.json",
    "workspace/sdlc/infra_pin.json",
)


def _git_env(extra: dict[str, str] | None = None) -> dict[str, str]:
    env = {key: value for key, value in os.environ.items() if not key.startswith("GIT_")}
    env["GIT_CONFIG_NOSYSTEM"] = "1"
    env["GIT_CONFIG_GLOBAL"] = "/dev/null"
    env["GIT_AUTHOR_NAME"] = "Test"
    env["GIT_AUTHOR_EMAIL"] = "test@example.invalid"
    env["GIT_COMMITTER_NAME"] = "Test"
    env["GIT_COMMITTER_EMAIL"] = "test@example.invalid"
    if extra:
        env.update(extra)
    return env


def _git(repo: Path, *args: str, extra: dict[str, str] | None = None) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["git", *args],
        cwd=repo,
        env=_git_env(extra),
        capture_output=True,
        text=True,
        check=True,
    )


class InfraRepo:
    """A Notaire-shaped git repository with a pinned infra folder."""

    def __init__(self, *, submodule: bool = False, inputs: dict | None = None):
        self.submodule = submodule
        self.root = Path(tempfile.mkdtemp(prefix="infra-sel-", dir=os.environ.get("TMPDIR") or None))
        self.inputs = inputs if inputs is not None else json.loads(INPUTS.read_text(encoding="utf-8"))
        self._build()

    def close(self) -> None:
        shutil.rmtree(self.root, ignore_errors=True)

    def write(self, relative: str, text: str = "x\n") -> Path:
        path = self.root / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")
        return path

    def _build(self) -> None:
        _git(self.root, "init", "-b", "main")
        _git(self.root, "config", "user.email", "test@example.invalid")
        _git(self.root, "config", "user.name", "Test")
        self.write("docker-compose.yml", "services: {}\n")
        self.write("docker-compose.prod.yml", "services: {}\n")
        self.write(".env.example", "X=1\n")
        self.write("frontend/src/pages/Home.tsx", "export default 1\n")
        self.write("workspace/stack/start.sh", "#!/bin/sh\n")
        self.write("docs/200-architecture/209-deployment/README.md", "deploy\n")
        self.write("docs/300-development/DEPLOYMENT-PLAN.md", "plan\n")
        self.write(".release-please-manifest.json", "{}\n")
        self.write("backend-api/src/main/resources/application.properties", "a=b\n")
        self.write("backend-api/pom.xml", "<project/>\n")
        self.write("frontend/package.json", "{}\n")
        self.write("frontend/sonar-project.properties", "sonar.projectKey=x\n")
        self.write(".github/workflows/performance-test.yml", "name: p\n")
        self.write("backend-api/src/main/resources/db/migration/V1__init.sql", "select 1;\n")
        self.write("docs/300-development/SONAR-LEGACY-VULN-INVENTORY.md", "inv\n")
        for relative in SELECTION_FILES:
            if relative.endswith(".json"):
                continue
            self.write(relative, f"# {relative}\n")
        tests = self.root / "infra" / "tests"
        tests.mkdir(parents=True)
        self.write("infra/.gitignore", ".env\nobservability/generated/\n__pycache__/\n*.pyc\n.pytest_cache/\n")
        for name in sorted(self.inputs):
            self.write(f"infra/tests/{name}", "import unittest\n")
        self.write("infra/README.md", "infra\n")
        sdlc = self.root / "workspace" / "sdlc"
        sdlc.mkdir(parents=True, exist_ok=True)
        (sdlc / "infra_test_inputs.json").write_text(json.dumps(self.inputs, indent=2) + "\n", encoding="utf-8")
        if self.submodule:
            _git(self.root / "infra", "init", "-b", "main")
            _git(self.root / "infra", "config", "user.email", "test@example.invalid")
            _git(self.root / "infra", "config", "user.name", "Test")
            _git(self.root / "infra", "add", "-A")
            _git(self.root / "infra", "commit", "-m", "infra")
        _git(self.root, "add", "-A")
        if self.submodule:
            sha = _git(self.root / "infra", "rev-parse", "HEAD").stdout.strip()
            _git(self.root, "update-index", "--add", "--cacheinfo", f"160000,{sha},infra")
        else:
            _git(self.root, "add", "-A")
            # Record a gitlink so the pointer exists, then keep infra as a plain folder.
            fake = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
            _git(self.root, "rm", "-r", "--cached", "infra")
            _git(self.root, "update-index", "--add", "--cacheinfo", f"160000,{fake},infra")
        _git(self.root, "commit", "-m", "base")
        _git(self.root, "update-ref", "refs/remotes/origin/main", "HEAD")
        self.write_pin()
        _git(self.root, "add", "workspace/sdlc/infra_pin.json")
        _git(self.root, "commit", "-m", "pin")
        _git(self.root, "update-ref", "refs/remotes/origin/main", "HEAD")

    def write_pin(self) -> None:
        result = subprocess.run(
            [sys.executable, str(SELECTION), "--write-pin", "--root", str(self.root)],
            capture_output=True,
            text=True,
            env=_git_env(),
        )
        if result.returncode != 0:
            raise AssertionError(result.stdout + result.stderr)

    def select(self, mode: str = "affected") -> dict:
        result = subprocess.run(
            [sys.executable, str(SELECTION), "--root", str(self.root), "--mode", mode, "--json"],
            capture_output=True,
            text=True,
            env=_git_env(),
        )
        if result.returncode != 0:
            raise AssertionError(result.stdout + result.stderr)
        return json.loads(result.stdout)

    def commit(self, message: str) -> None:
        _git(self.root, "add", "-A")
        _git(self.root, "commit", "-m", message)


class InfraSelectionTest(unittest.TestCase):
    def setUp(self):
        self.assertTrue(SELECTION.is_file(), "workspace/sdlc/infra_selection.py is missing")
        self.assertTrue(INPUTS.is_file(), "workspace/sdlc/infra_test_inputs.json is missing")
        self.repos: list[InfraRepo] = []

    def tearDown(self):
        for repo in self.repos:
            repo.close()

    def repo(self, **kwargs) -> InfraRepo:
        built = InfraRepo(**kwargs)
        self.repos.append(built)
        return built

    def always_run(self, decision: dict) -> set[str]:
        inputs = json.loads(INPUTS.read_text(encoding="utf-8"))
        names = set()
        for name, declared in inputs.items():
            if declared == "tracked-list" or "tracked-list" in declared or declared == [] and False:
                names.add(name)
            if declared == "tracked-list" or (isinstance(declared, list) and "tracked-list" in declared):
                names.add(name)
        # Tests with no entry always run; every delivered test has an entry.
        found = {path.name for path in INFRA_TESTS.glob("test_*.py")}
        names.update(found - set(inputs))
        return names

    def test_a_frontend_page_runs_only_the_tests_that_always_run(self):
        for submodule in (False, True):
            with self.subTest(submodule=submodule):
                repo = self.repo(submodule=submodule)
                repo.write("frontend/src/pages/Home.tsx", "export default 2\n")
                decision = repo.select()
                expected = self.always_run(decision)
                self.assertEqual(expected, set(decision["run"]), decision)
                self.assertIn(ALWAYS, decision["run"])
                self.assertIn(ONLY_INFRA, decision["left_out"])
                self.assertEqual(set(decision["run"]) | set(decision["left_out"]), set(decision["found"]))
                self.assertFalse(set(decision["run"]) & set(decision["left_out"]))

    def test_the_production_compose_file_runs_every_test_that_reads_it(self):
        cases = ("committed", "staged", "unstaged", "deleted", "renamed", "untracked-in-folder")
        for case in cases:
            with self.subTest(case=case):
                repo = self.repo()
                if case == "committed":
                    repo.write("docker-compose.prod.yml", "services: {changed: true}\n")
                    repo.commit("compose")
                elif case == "staged":
                    repo.write("docker-compose.prod.yml", "services: {changed: true}\n")
                    _git(repo.root, "add", "docker-compose.prod.yml")
                elif case == "unstaged":
                    repo.write("docker-compose.prod.yml", "services: {changed: true}\n")
                elif case == "deleted":
                    (repo.root / "docker-compose.prod.yml").unlink()
                elif case == "renamed":
                    (repo.root / "docker-compose.prod.yml").rename(repo.root / "docker-compose.prod.yml.bak")
                elif case == "untracked-in-folder":
                    repo.write("backend-api/src/main/resources/db/migration/V2__new.sql", "select 2;\n")
                decision = repo.select()
                if case == "untracked-in-folder":
                    self.assertIn("test_postgres_grafana_panels_1746.py", decision["run"], decision)
                    self.assertIn(ONLY_INFRA, decision["left_out"], decision)
                    continue
                for name in READS_PROD:
                    self.assertIn(name, decision["run"], f"{case}: {decision}")
                self.assertIn(ONLY_INFRA, decision["left_out"], decision)

    def test_any_difference_from_the_pinned_infrastructure_runs_all(self):
        repo = self.repo()
        repo.write("frontend/src/pages/Home.tsx", "export default 2\n")
        clean = repo.select()
        self.assertTrue(clean["left_out"], clean)

        moved = self.repo()
        other = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
        _git(moved.root, "update-index", "--cacheinfo", f"160000,{other},infra")
        moved.commit("pointer")
        decision = moved.select()
        self.assertEqual(set(decision["found"]), set(decision["run"]), decision)
        self.assertTrue(decision["reason"], decision)

        for label, mutate in (
            ("changed", lambda r: r.write("infra/README.md", "changed\n")),
            ("added", lambda r: r.write("infra/extra.txt", "new\n")),
            ("removed", lambda r: (r.root / "infra" / "README.md").unlink()),
            ("hidden", lambda r: r.write("infra/secret-from-notaire.txt", "hidden\n")),
        ):
            with self.subTest(case=label):
                item = self.repo()
                if label == "hidden":
                    item.write(".gitignore", "infra/secret-from-notaire.txt\n")
                    item.commit("ignore")
                    item.write_pin()
                mutate(item)
                decision = item.select()
                self.assertEqual(set(decision["found"]), set(decision["run"]), decision)
                self.assertEqual([], decision["left_out"], decision)

        ignored = self.repo()
        ignored.write("infra/tests/__pycache__/x.pyc", "cache\n")
        ignored.write("frontend/src/pages/Home.tsx", "export default 3\n")
        decision = ignored.select()
        self.assertIn(ONLY_INFRA, decision["left_out"], decision)

        hooked = self.repo()
        hooked.write("frontend/src/pages/Home.tsx", "export default 4\n")
        env = _git_env({"GIT_DIR": str(hooked.root / ".git")})
        result = subprocess.run(
            [sys.executable, str(SELECTION), "--root", str(hooked.root), "--mode", "affected", "--json"],
            capture_output=True,
            text=True,
            env=env,
        )
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        decision = json.loads(result.stdout)
        self.assertIn(ONLY_INFRA, decision["left_out"], decision)

    def test_the_pinned_record_names_the_infrastructure_pointer(self):
        self.assertTrue(PIN.is_file(), "workspace/sdlc/infra_pin.json is missing")
        record = json.loads(PIN.read_text(encoding="utf-8"))
        pointer = subprocess.run(
            ["git", "ls-tree", "HEAD", "infra"],
            cwd=ROOT,
            capture_output=True,
            text=True,
            check=True,
        ).stdout.split()
        self.assertGreaterEqual(len(pointer), 3, pointer)
        self.assertEqual(pointer[2], record["commit"])
        self.assertRegex(record["tree"], r"^[0-9a-f]{40}$")

    def test_every_doubt_runs_all_and_says_why(self):
        reasons = []

        no_base = self.repo()
        _git(no_base.root, "update-ref", "-d", "refs/remotes/origin/main")
        decision = no_base.select()
        self.assertEqual(set(decision["found"]), set(decision["run"]), decision)
        reasons.append(decision["reason"])

        missing_pin = self.repo()
        (missing_pin.root / "workspace" / "sdlc" / "infra_pin.json").unlink()
        decision = missing_pin.select()
        self.assertEqual(set(decision["found"]), set(decision["run"]), decision)
        reasons.append(decision["reason"])

        bad_pin = self.repo()
        pin = json.loads((bad_pin.root / "workspace" / "sdlc" / "infra_pin.json").read_text(encoding="utf-8"))
        pin["commit"] = "cccccccccccccccccccccccccccccccccccccccc"
        (bad_pin.root / "workspace" / "sdlc" / "infra_pin.json").write_text(json.dumps(pin) + "\n", encoding="utf-8")
        decision = bad_pin.select()
        self.assertEqual(set(decision["found"]), set(decision["run"]), decision)
        reasons.append(decision["reason"])

        empty = self.repo()
        shutil.rmtree(empty.root / "infra")
        (empty.root / "infra").mkdir()
        decision = empty.select()
        self.assertEqual(set(decision["found"]), set(decision["run"]), decision)
        reasons.append(decision["reason"])

        no_compose = self.repo()
        (no_compose.root / "docker-compose.yml").unlink()
        (no_compose.root / "docker-compose.prod.yml").unlink()
        decision = no_compose.select()
        self.assertEqual(set(decision["found"]), set(decision["run"]), decision)
        reasons.append(decision["reason"])

        for relative in SELECTION_FILES:
            item = self.repo()
            path = item.root / relative
            path.write_text(path.read_text(encoding="utf-8") + "# change\n", encoding="utf-8")
            decision = item.select()
            self.assertEqual(set(decision["found"]), set(decision["run"]), f"{relative}: {decision}")
            reasons.append(decision["reason"])

        mode_all = self.repo()
        mode_all.write("frontend/src/pages/Home.tsx", "export default 9\n")
        decision = mode_all.select(mode="all")
        self.assertEqual(set(decision["found"]), set(decision["run"]), decision)
        reasons.append(decision["reason"])

        unknown = self.repo()
        unknown.write("infra/tests/test_brand_new.py", "import unittest\n")
        unknown.write("frontend/src/pages/Home.tsx", "export default 8\n")
        decision = unknown.select()
        self.assertIn("test_brand_new.py", decision["run"], decision)
        reasons.append("unknown test runs")

        for reason in reasons:
            self.assertTrue(reason, reasons)

        git_fail = self.repo()
        env = _git_env()
        env["PATH"] = "/usr/bin:/bin"
        # Hide git by pointing PATH at an empty folder.
        empty_bin = git_fail.root / "empty-bin"
        empty_bin.mkdir()
        env["PATH"] = str(empty_bin)
        result = subprocess.run(
            [sys.executable, str(SELECTION), "--root", str(git_fail.root), "--mode", "affected", "--json"],
            capture_output=True,
            text=True,
            env=env,
        )
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        decision = json.loads(result.stdout)
        self.assertEqual(set(decision["found"]), set(decision["run"]), decision)
        self.assertTrue(decision["reason"], decision)

    def test_every_declaration_names_a_real_test_and_real_files(self):
        inputs = json.loads(INPUTS.read_text(encoding="utf-8"))
        found = {path.name for path in INFRA_TESTS.glob("test_*.py")}
        self.assertEqual(found, set(inputs), "every infrastructure test needs a declaration")
        for name, declared in inputs.items():
            self.assertTrue((INFRA_TESTS / name).is_file(), name)
            if declared == "tracked-list":
                continue
            self.assertIsInstance(declared, list, name)
            for item in declared:
                if item == "tracked-list":
                    continue
                path = ROOT / item.rstrip("/")
                self.assertTrue(path.exists(), f"{name} declares missing {item}")

    def test_run_and_left_out_partition_every_found_test(self):
        repo = self.repo()
        repo.write("frontend/src/pages/Home.tsx", "export default 5\n")
        decision = repo.select()
        found = set(decision["found"])
        run = set(decision["run"])
        left = set(decision["left_out"])
        self.assertEqual(found, run | left)
        self.assertFalse(run & left)
        self.assertEqual(len(found), len(run) + len(left))


if __name__ == "__main__":
    unittest.main()
