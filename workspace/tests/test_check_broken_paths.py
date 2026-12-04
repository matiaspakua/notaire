#!/usr/bin/env python3
"""Contract tests for the repository-local broken-path checker.

Run with: python3 workspace/tests/test_check_broken_paths.py
"""
import json
import subprocess
import tempfile
import unittest
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parents[2]
CHECKER = REPO_ROOT / "workspace" / "sdlc" / "check-broken-paths.py"


class BrokenPathsCheckerTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name) / "fixture"
        self.root.mkdir()
        self.git("init")
        self.write("README.md", "# Fixture\n")
        self.commit("initial fixture")

    def tearDown(self):
        self.temp.cleanup()

    def git(self, *args, cwd=None):
        return subprocess.run(
            ["git", "-C", str(cwd or self.root), *args], check=True,
            text=True, capture_output=True,
        )

    def write(self, name, content):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")
        return path

    def commit(self, message):
        self.git("add", ".")
        self.git("-c", "user.name=NT-2", "-c", "user.email=nt-2@example.invalid", "commit", "-m", message)

    def run_checker(self, *args):
        self.assertTrue(CHECKER.is_file(), "broken-path checker must exist at workspace/sdlc/check-broken-paths.py")
        return subprocess.run(
            ["python3", str(CHECKER), *args], cwd=self.root, text=True,
            capture_output=True,
        )

    def assert_finding(self, result, file, line, kind, target, status="missing"):
        self.assertEqual(1, result.returncode, result.stdout + result.stderr)
        self.assertIn(f"{file}:{line}: {kind} -> {target} ({status})", result.stdout)

    def test_reports_missing_markdown_link_with_file_and_line(self):
        self.write("guide.md", "[missing](missing.md)\n")
        self.commit("missing link")
        self.assert_finding(self.run_checker(), "guide.md", 1, "link", "missing.md")

    def test_accepts_valid_link(self):
        self.write("present.md", "present\n")
        self.write("guide.md", "[present](present.md)\n")
        self.commit("valid link")
        result = self.run_checker()
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)
        self.assertNotIn("guide.md:1", result.stdout)

    def test_reports_missing_workdir_call_and_manifest_path(self):
        self.write(".github/workflows/check.yml", "jobs:\n  check:\n    working-directory: absent-workdir\n    steps:\n      - run: bash absent/absent.sh\n")
        self.write("workspace/modules.yaml", "modules:\n  absent:\n    path: absent-module\n    verify: absent-module/verify.sh\n    extra_paths: [also-absent]\n")
        self.commit("missing executable paths")
        result = self.run_checker()
        self.assert_finding(result, ".github/workflows/check.yml", 3, "workdir", "absent-workdir")
        self.assertIn(".github/workflows/check.yml:5: call -> absent/absent.sh (missing)", result.stdout)
        self.assertIn("workspace/modules.yaml:3: manifest -> absent-module (missing)", result.stdout)

    def test_resolves_path_against_pinned_submodule_tree(self):
        satellite = Path(self.temp.name) / "security"
        satellite.mkdir()
        subprocess.run(["git", "init", str(satellite)], check=True, text=True, capture_output=True)
        (satellite / "verify.sh").write_text("#!/usr/bin/env bash\n", encoding="utf-8")
        subprocess.run(["git", "-C", str(satellite), "add", "."], check=True)
        subprocess.run(["git", "-C", str(satellite), "-c", "user.name=NT-2", "-c", "user.email=nt-2@example.invalid", "commit", "-m", "pin"], check=True, text=True, capture_output=True)
        pin = subprocess.run(["git", "-C", str(satellite), "rev-parse", "HEAD"], check=True, text=True, capture_output=True).stdout.strip()
        self.write(".gitmodules", '[submodule "security"]\n\tpath = security\n\turl = ../security\n')
        self.git("update-index", "--add", "--cacheinfo", f"160000,{pin},security")
        self.write("README.md", "[valid](security/verify.sh)\n[missing](security/absent.sh)\n")
        self.git("add", ".gitmodules", "README.md")
        self.git("-c", "user.name=NT-2", "-c", "user.email=nt-2@example.invalid", "commit", "-m", "submodule pin")
        result = self.run_checker("--repo", f"security={satellite}")
        self.assert_finding(result, "README.md", 2, "link", "security/absent.sh")
        self.assertNotIn("README.md:1", result.stdout)

    def test_resolves_path_against_initialised_submodule_working_tree(self):
        upstream = Path(self.temp.name) / "repolens"
        upstream.mkdir()
        subprocess.run(["git", "init", str(upstream)], check=True, text=True, capture_output=True)
        (upstream / "verify.sh").write_text("#!/usr/bin/env bash\n", encoding="utf-8")
        subprocess.run(["git", "-C", str(upstream), "add", "."], check=True)
        subprocess.run(["git", "-C", str(upstream), "-c", "user.name=NT-2", "-c", "user.email=nt-2@example.invalid", "commit", "-m", "init"], check=True, text=True, capture_output=True)
        self.git("-c", "protocol.file.allow=always", "submodule", "add", str(upstream), "framework/repolens")
        self.write("workspace/modules.yaml", "modules:\n  repolens:\n    path: framework/repolens\n    verify: bash framework/repolens/verify.sh\n")
        self.write("README.md", "[missing](framework/repolens/absent.sh)\n")
        self.commit("initialised nested submodule")
        result = self.run_checker()
        self.assert_finding(result, "README.md", 1, "link", "framework/repolens/absent.sh")
        self.assertNotIn("workspace/modules.yaml:3", result.stdout)
        self.assertNotIn("workspace/modules.yaml:4", result.stdout)

    def test_unresolved_submodule_reference_is_never_valid(self):
        self.write(".gitmodules", '[submodule "security"]\n\tpath = security\n\turl = ../security\n')
        self.write("README.md", "[unknown](security/verify.sh)\n")
        self.commit("unreadable submodule")
        self.assert_finding(self.run_checker(), "README.md", 1, "link", "security/verify.sh", "unresolved")

    def test_ignores_urls_anchors_globs_placeholders_fences_archives(self):
        self.write("guide.md", "[url](https://example.invalid/x)\n[anchor](#part)\n[glob](docs/*.md)\n[var](${ROOT}/x)\n```\n[code](missing.md)\n```\n")
        self.write("docs/000-archive/old.md", "[ignored](missing.md)\n")
        self.commit("ignored references")
        result = self.run_checker()
        self.assertEqual(0, result.returncode, result.stdout + result.stderr)

    def test_url_encoded_link_resolves_after_decoding(self):
        self.write("C_Manual de Usuario/README.md", "present\n")
        self.write("guide.md", "[manual](C_Manual%20de%20Usuario/README.md)\n")
        self.commit("encoded link")
        self.assertEqual(0, self.run_checker().returncode)

    def test_url_encoded_missing_link_is_reported(self):
        self.write("guide.md", "[manual](C_Manual%20de%20Usuario/missing.md)\n")
        self.commit("encoded missing link")
        self.assert_finding(self.run_checker(), "guide.md", 1, "link", "C_Manual%20de%20Usuario/missing.md")

    def test_workflow_step_outputs_are_not_references(self):
        self.write(".github/workflows/check.yml", """jobs:
  check:
    steps:
      - uses: actions/upload-artifact@v4
        with:
          path: ./reports
      - uses: actions/download-artifact@v4
        with:
          path: trivy-image-results.json
      - uses: github/codeql-action/upload-sarif@v3
        with:
          path: |
            result.sarif
""")
        self.commit("workflow outputs")
        self.assertEqual(0, self.run_checker().returncode)

    def test_missing_workflow_workdir_still_reported(self):
        self.write(".github/workflows/check.yml", "jobs:\n  check:\n    working-directory: absent\n")
        self.commit("workflow workdir")
        self.assert_finding(self.run_checker(), ".github/workflows/check.yml", 3, "workdir", "absent")

    def test_root_directory_dot_is_valid(self):
        self.write("guide.md", "[root](.)\n")
        self.commit("root link")
        self.assertEqual(0, self.run_checker().returncode)

    def test_compose_dockerfile_resolves_inside_context(self):
        self.write("app/Dockerfile", "FROM scratch\n")
        self.write("compose.yml", "services:\n  app:\n    build:\n      context: ./app\n      dockerfile: Dockerfile\n")
        self.commit("compose context")
        self.assertEqual(0, self.run_checker().returncode)

    def test_bare_name_call_is_not_a_reference(self):
        self.write("README.md", "bash verify.sh\n")
        self.commit("bare call")
        self.assertEqual(0, self.run_checker().returncode)

    def test_link_inside_inline_code_is_ignored(self):
        self.write("README.md", "`[example](missing.md)`\n")
        self.commit("inline link")
        self.assertEqual(0, self.run_checker().returncode)

    def test_template_link_resolves_from_instantiation_folder(self):
        self.write("docs/openspec/changes/change/guide.md", "present\n")
        self.write("docs/openspec/schemas/schema/templates/design.md", "[guide](guide.md)\n")
        self.commit("template link")
        self.assertEqual(0, self.run_checker().returncode)

    def test_history_records_are_not_scanned(self):
        self.write("CHANGELOG.md", "[old](missing.md)\n")
        self.write(".aisdlc/changes/old.md", "[old](missing.md)\n")
        self.commit("history records")
        self.assertEqual(0, self.run_checker().returncode)

    def test_paths_outside_repository_are_ignored(self):
        self.write("README.md", "[outside](../outside.md)\n[absolute](/tmp/outside.md)\n[placeholder](path/to/file)\n")
        self.commit("outside paths")
        self.assertEqual(0, self.run_checker().returncode)

    def test_reports_stale_cd_and_fenced_calls(self):
        self.write("README.md", "```sh\ncd testing/e2e\nbash testing/scripts/test.sh\n```\n")
        self.commit("fenced calls")
        result = self.run_checker()
        self.assert_finding(result, "README.md", 2, "call", "testing/e2e")
        self.assertIn("README.md:3: call -> testing/scripts/test.sh (missing)", result.stdout)

    def test_output_is_sorted_and_deterministic(self):
        self.write("z.md", "[z](z-missing.md)\n")
        self.write("a.md", "[a](a-missing.md)\n")
        self.commit("sorted findings")
        first, second = self.run_checker(), self.run_checker()
        self.assertEqual(first.stdout, second.stdout)
        findings = [line for line in first.stdout.splitlines() if " -> " in line]
        self.assertEqual(sorted(findings), findings)

    def test_every_reference_classified_exactly_once(self):
        self.write("exists.md", "exists\n")
        self.write("encoded dir/file.md", "exists\n")
        self.write(
            "mix.md",
            "[valid](exists.md)\n"
            "[encoded](encoded%20dir/file.md)\n"
            "[missing](missing.md)\n"
            "`[inline](inline-missing.md)`\n"
            "[outside](../outside.md)\n"
            "[url](https://example.invalid)\n"
            "[anchor](#part)\n"
            "```sh\ncd missing/dir\n```\n",
        )
        self.commit("reference classifications")
        result = self.run_checker("--json")
        self.assertEqual(1, result.returncode, result.stdout + result.stderr)
        records = json.loads(result.stdout)
        targets = [record["target"] for record in records]
        self.assertEqual(["missing.md", "missing/dir"], sorted(targets))
        self.assertEqual(len(targets), len(set(targets)), "each extracted reference has one classification")

    def test_decoding_is_identity_without_percent(self):
        for name in ["present.md", "sub/a-b_c.md", "docs/guide123.md"]:
            self.write(name, "present\n")
        self.write(
            "guide.md",
            "[1](present.md)\n[2](sub/a-b_c.md)\n[3](docs/guide123.md)\n",
        )
        self.commit("plain links")
        self.assertEqual(0, self.run_checker("--json").returncode)

    def test_workspace_verify_runs_checker_test_first(self):
        verify = (REPO_ROOT / "workspace" / "verify.sh").read_text(encoding="utf-8")
        commands = [line.strip() for line in verify.splitlines() if line.startswith("python3 ")]
        self.assertEqual("python3 workspace/tests/test_check_broken_paths.py", commands[0])


if __name__ == "__main__":
    unittest.main()
