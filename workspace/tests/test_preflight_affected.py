#!/usr/bin/env python3
"""Guards #2413 (CU76): the pre-push gate runs only the suite groups a branch touches.

Run with: python3 workspace/tests/test_preflight_affected.py
"""
from __future__ import annotations

import importlib.util
import subprocess
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[2] / "workspace" / "sdlc" / "preflight_affected.py"


def load():
    spec = importlib.util.spec_from_file_location("preflight_affected", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class AffectedGroupsTest(unittest.TestCase):
    def setUp(self):
        self.mod = load()

    def test_a_factory_only_branch_skips_the_product_suites(self):
        groups = self.mod.groups(["framework/ai-sdlc/factory-dashboard/src/ui/App.tsx"])
        self.assertEqual({"kit", "boundaries"}, groups)

    def test_a_backend_branch_runs_backend_and_the_server_backed_suites(self):
        groups = self.mod.groups(["backend-api/src/main/java/Foo.java"])
        self.assertIn("backend", groups)
        self.assertIn("stack", groups)
        self.assertNotIn("frontend", groups)
        self.assertNotIn("pages", groups)

    def test_a_frontend_branch_runs_frontend_and_the_server_backed_suites(self):
        groups = self.mod.groups(["frontend/src/app/page.tsx"])
        self.assertEqual({"frontend", "stack"}, groups)

    def test_a_kit_pin_runs_the_kit_self_tests(self):
        """A gitlink is recorded without a trailing slash (#2462)."""
        groups = self.mod.groups(["framework/ai-sdlc"])
        self.assertIn("kit", groups)
        self.assertIn("boundaries", groups)

    def test_a_kit_branch_runs_the_kit_self_tests_only(self):
        self.assertEqual({"kit", "boundaries"}, self.mod.groups(["framework/ai-sdlc/aisdlc/line.py"]))
        self.assertEqual({"kit"}, self.mod.groups(["local-ai/sdlc/foreman.py"]))
        self.assertEqual({"kit"}, self.mod.groups([".aisdlc/aisdlc.toml"]))

    def test_the_extraction_boundaries_run_when_a_framework_changes(self):
        self.assertIn("boundaries", self.mod.groups(["framework/repolens/repolens/cli.py"]))
        self.assertIn("boundaries", self.mod.groups(["framework/ai-sdlc/aisdlc/line.py"]))
        self.assertNotIn("boundaries", self.mod.groups(["docs/README.md"]))

    def test_rules_and_agents_touch_no_suite_group(self):
        self.assertEqual(set(), self.mod.groups([".claude/rules/ui-ux-design.md", ".claude/agents/openspec.md"]))

    def test_a_docs_branch_runs_pages(self):
        groups = self.mod.groups(["docs/README.md"])
        self.assertEqual({"pages"}, groups)

    def test_an_architecture_model_change_runs_pages(self):
        self.assertEqual({"pages"}, self.mod.groups(["architecture/likec4/src/views.c4"]))

    def test_a_release_record_runs_pages(self):
        self.assertIn("pages", self.mod.groups(["CHANGELOG.md"]))
        self.assertIn("pages", self.mod.groups(["workspace/release/product_release.py"]))

    def test_the_e2e_suite_runs_its_lint_and_the_server_backed_suites(self):
        self.assertEqual({"testing", "stack"}, self.mod.groups(["testing/e2e/tests/TS-0001.spec.ts"]))

    def test_compose_files_and_the_stack_select_the_server_backed_group(self):
        """#2497: a compose change cannot break a unit suite; --full and --all run the stack."""
        for path in ("docker-compose.yml", "docker-compose.prod.yml", "workspace/stack/start.sh", "Dockerfile"):
            self.assertEqual({"stack"}, self.mod.groups([path]), path)

    def test_the_root_pom_selects_the_backend(self):
        self.assertEqual({"backend", "stack"}, self.mod.groups(["pom.xml"]))

    def test_a_module_dockerfile_selects_its_module(self):
        self.assertEqual({"backend", "stack"}, self.mod.groups(["backend-api/Dockerfile"]))
        self.assertEqual({"frontend", "stack"}, self.mod.groups(["frontend/Dockerfile"]))

    def test_no_path_selects_every_group(self):
        for path in ("docker-compose.yml", "pom.xml", "workspace/stack/start.sh", "workspace/sdlc/preflight.sh"):
            self.assertNotEqual(self.mod.ALL, self.mod.groups([path]), path)

    def test_changing_the_gate_itself_runs_only_its_own_tests(self):
        """#2493: the process self-tests cover the preflight and the hook; --all before a release runs the rest."""
        for path in ("workspace/sdlc/preflight.sh", "workspace/sdlc/preflight_affected.py", ".githooks/pre-push"):
            self.assertEqual(set(), self.mod.groups([path]), path)

    def test_no_comparison_base_runs_everything(self):
        self.assertEqual(self.mod.ALL, self.mod.groups(None))

    def test_the_cli_prints_the_groups_for_a_base(self):
        self.assertEqual("all", self.mod.render(self.mod.ALL))
        self.assertEqual("backend stack", self.mod.render({"stack", "backend"}))
        self.assertEqual("none", self.mod.render(set()))


class PagesSectionTest(unittest.TestCase):
    def test_the_pages_build_installs_the_frontend_deps_its_demo_needs(self):
        text = (Path(__file__).resolve().parents[2] / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh").read_text(encoding="utf-8")
        pages = text[text.index('section "GitHub Pages app (github-page)"'):text.index('section "Server-backed suites"')]
        self.assertIn("frontend/node_modules", pages)
        self.assertLess(pages.index("frontend/node_modules"), pages.index("npm run build:demo"))

    def test_the_pages_build_checks_and_builds_the_architecture_model(self):
        """#2626: one model in architecture/likec4 generates the copies; the old site is gone."""
        root = Path(__file__).resolve().parents[2]
        text = (root / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh").read_text(encoding="utf-8")
        pages = text[text.index('section "GitHub Pages app (github-page)"'):text.index('section "Server-backed suites"')]
        self.assertIn("architecture/likec4", pages)
        self.assertIn("architecture_model_generated", pages)
        self.assertIn("$(architecture_model_site)", pages)
        self.assertNotIn("docs/200-architecture/210-architecture-model", pages)
        self.assertNotIn("npm run build:model", pages)
        self.assertLess(pages.index("npm run build:architecture"), pages.index("check-links.mjs"))

        start = text.find("SECOND_MODEL=")
        end = text.find("lane_pages() {")
        self.assertGreaterEqual(start, 0, "the kit does not define SECOND_MODEL")
        self.assertGreater(end, start, "the kit does not define lane_pages after SECOND_MODEL")
        snippet = text[start:end]
        prelude = 'run() { printf "%s\\n" "$*"; }\n'

        generated = subprocess.run(
            ["bash", "-c", prelude + snippet + "\narchitecture_model_generated\n"],
            cwd=root,
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, generated.returncode, generated.stderr)
        self.assertIn("cd architecture/likec4", generated.stdout)
        self.assertIn("npm run generate:check", generated.stdout)
        self.assertNotIn("210-architecture-model", generated.stdout)

        site = subprocess.run(
            ["bash", "-c", prelude + snippet + "\narchitecture_model_site\n"],
            cwd=root,
            capture_output=True,
            text=True,
        )
        self.assertEqual(0, site.returncode, site.stderr)
        self.assertEqual("", site.stdout)

    def test_the_architecture_check_runs_on_every_branch(self):
        """#2626: drift-check validates the model and checks copies and traces before any group."""
        text = (Path(__file__).resolve().parents[2] / "framework" / "ai-sdlc" / "gates" / "preflight_run.sh").read_text(encoding="utf-8")
        drift = text.index('run "architecture drift" node architecture/likec4/scripts/drift-check.mjs')
        pages = text.index('section "GitHub Pages app (github-page)"')
        self.assertLess(drift, pages, "the architecture check is inside a later group")
        script = (Path(__file__).resolve().parents[2] / "architecture" / "likec4" / "scripts" / "drift-check.mjs").read_text(
            encoding="utf-8"
        )
        for needed in ("valid", "copies", "traces"):
            self.assertIn(needed, script, f"drift-check.mjs does not check {needed}")


if __name__ == "__main__":
    unittest.main()
