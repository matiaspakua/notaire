#!/usr/bin/env python3
"""
Guards #2626 / CU76: one LikeC4 model in architecture/likec4 is the source of the architecture views.

The Mermaid diagrams and the GitHub Pages data are generated from that model. This test needs no Node:
it checks the layout, the language, the documents that name the source, and that published security
items give only an issue number and state.
"""
import json
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MODEL = ROOT / "architecture" / "likec4"
REMOVED = ROOT / "docs" / "200-architecture" / "210-architecture-model"
GENERATED = MODEL / "generated" / "mermaid"
PAGES_DATA = ROOT / "github-page" / "lib" / "architecture-model.json"
ADR_DIR = ROOT / "docs" / "200-architecture" / "202-ADR"
HISTORY = (
    ROOT / "docs" / "openspec" / "changes",
    ROOT / "CHANGELOG.md",
)

BLOCK = re.compile(r"<!-- likec4-view: (\S+) -->\n```mermaid\n(.*?)```\n<!-- /likec4-view -->", re.S)

REQUIRED_VIEWS = {
    "docs/200-architecture/201-SAD/sad.md": {
        "index", "containers", "backend", "frontend", "apiRequest", "loginMfa", "dev", "prod", "findings",
    },
    "docs/200-architecture/206-security/README.md": {"security", "securityPipeline", "loginMfa"},
    "docs/200-architecture/209-deployment/README.md": {"dev", "prod", "staging"},
    "docs/200-architecture/207-monitoring/README.md": {"observability"},
    "docs/300-development/303-testing/TEST-PLAN.md": {"testing", "delivery"},
}

# Names the code itself stores in Spanish. Each entry is the token and the file that stores it.
SPANISH_NAMES_IN_CODE = {
    "confirmado": "backend-api/src/main/java/com/licensis/notaire/adapter/in/web/management/ManagementController.java",
    "Activa": "backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/procedure/ProcedureFolderService.java",
    "Espera": "backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/procedure/ProcedureFolderService.java",
    "Archivada": "backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/management/ManagementArchiveDebtService.java",
}

SPANISH_MARKERS = re.compile(
    r"[áéíóúñÁÉÍÓÚÑ]|\b(el|la|los|las|del|una|unos|para|como|desde|este|esta|modelo|vista|despliegue)\b",
    re.I,
)

SKIP_POINTERS = {".git", "node_modules", "target", "dist", "out"}


def view_ids() -> set[str]:
    text = "\n".join(p.read_text(encoding="utf-8") for p in (MODEL / "src").glob("*.c4"))
    return set(re.findall(r"^\s*(?:dynamic |deployment )?view (\w+)", text, re.M))


def is_history(path: Path) -> bool:
    resolved = path.resolve()
    for item in HISTORY:
        if item.is_file() and resolved == item.resolve():
            return True
        if item.is_dir() and item.resolve() in resolved.parents:
            return True
    return False


def is_test_file(path: Path) -> bool:
    """Tests name the removed folder to prove it is gone; they are not pointers to it."""
    if any(part in {"tests", "e2e"} for part in path.parts):
        return True
    return path.name.endswith((".test.mjs", ".test.ts", ".test.tsx", ".spec.ts"))


def is_kit(path: Path) -> bool:
    """The kit is another repository. Its preflight still names the old folder for projects that keep two models."""
    relative = path.relative_to(ROOT).as_posix()
    return relative == "framework/ai-sdlc" or relative.startswith("framework/ai-sdlc/")


def walk_text_files():
    for path in ROOT.rglob("*"):
        if not path.is_file():
            continue
        if any(part in SKIP_POINTERS for part in path.parts):
            continue
        if path.suffix.lower() not in {".md", ".py", ".mjs", ".js", ".ts", ".tsx", ".yml", ".yaml", ".json", ".sh", ".toml"}:
            continue
        yield path


class ArchitectureModelTest(unittest.TestCase):
    def test_likec4_is_pinned_to_an_exact_version(self):
        package = json.loads((MODEL / "package.json").read_text(encoding="utf-8"))
        version = package["devDependencies"]["likec4"]
        self.assertRegex(version, r"^\d+\.\d+\.\d+$", "pin likec4 exactly; no ranges")
        lock = json.loads((MODEL / "package-lock.json").read_text(encoding="utf-8"))
        self.assertEqual(lock["packages"]["node_modules/likec4"]["version"], version)

    def test_every_view_has_a_generated_mermaid_file(self):
        ids = view_ids()
        self.assertGreaterEqual(len(ids), 30, ids)
        generated = {p.stem for p in GENERATED.glob("*.mmd")}
        self.assertEqual(generated, ids, "run `npm run generate` in architecture/likec4")

    def test_docs_embed_the_required_views_verbatim(self):
        for relative, required in REQUIRED_VIEWS.items():
            text = (ROOT / relative).read_text(encoding="utf-8")
            blocks = dict(BLOCK.findall(text))
            self.assertTrue(required <= set(blocks), f"{relative} misses {sorted(required - set(blocks))}")
            for view, body in blocks.items():
                generated = GENERATED / f"{view}.mmd"
                self.assertTrue(
                    generated.is_file(),
                    f"{relative}: generated copy of {view} is missing; run `npm run generate` in architecture/likec4",
                )
                expected = generated.read_text(encoding="utf-8")
                self.assertEqual(body, expected, f"{relative}: view {view} drifted; run `npm run generate`")

    def test_pages_data_matches_the_generated_views(self):
        data = json.loads(PAGES_DATA.read_text(encoding="utf-8"))
        views = {v["id"]: v for v in data["views"]}
        self.assertEqual(set(views), view_ids())
        for view_id, view in views.items():
            self.assertTrue(view["title"], view_id)
            generated = GENERATED / f"{view_id}.mmd"
            self.assertTrue(generated.is_file(), f"generated copy of {view_id} is missing")
            self.assertEqual(view["mermaid"], generated.read_text(encoding="utf-8"))

    def test_every_finding_links_an_issue(self):
        data = json.loads(PAGES_DATA.read_text(encoding="utf-8"))
        self.assertGreaterEqual(len(data["findings"]), 5)
        for finding in data["findings"]:
            self.assertRegex(finding["issue"], r"^https://github\.com/matiaspakua/notaire/issues/\d+$", finding)

    def test_finding_ids_do_not_depend_on_the_checkout(self):
        """LikeC4 relationship ids are hashes that change with the checkout path; the generated data must not."""
        data = json.loads(PAGES_DATA.read_text(encoding="utf-8"))
        for finding in data["findings"]:
            if finding["kind"] == "relationship":
                self.assertIn(" -> ", finding["id"], finding)

    def test_the_sad_has_no_plantuml_left(self):
        sad = (ROOT / "docs/200-architecture/201-SAD/sad.md").read_text(encoding="utf-8")
        self.assertNotIn("```plantuml", sad)

    def test_adr_033_records_the_decision_and_amends_adr_027(self):
        adr = next(ADR_DIR.glob("ADR-033-*.md"))
        self.assertIn("LikeC4", adr.read_text(encoding="utf-8"))
        self.assertIn("ADR-033", next(ADR_DIR.glob("ADR-027-*.md")).read_text(encoding="utf-8"))

    def test_there_is_one_likec4_project(self):
        projects = sorted(
            path.parent.relative_to(ROOT).as_posix()
            for path in ROOT.rglob("likec4.config.json")
            if "node_modules" not in path.parts
        )
        self.assertEqual(["architecture/likec4"], projects)
        self.assertFalse(REMOVED.exists(), "docs/200-architecture/210-architecture-model is still present")

    def test_nothing_points_at_the_removed_model(self):
        offenders = []
        for path in walk_text_files():
            if is_history(path) or is_test_file(path) or is_kit(path):
                continue
            text = path.read_text(encoding="utf-8", errors="replace")
            if "210-architecture-model" in text:
                offenders.append(path.relative_to(ROOT).as_posix())
        self.assertEqual([], offenders, "these files still name the removed model:\n" + "\n".join(offenders))

    def test_the_model_and_its_readme_are_in_english(self):
        for name, stored in SPANISH_NAMES_IN_CODE.items():
            source = (ROOT / stored).read_text(encoding="utf-8")
            self.assertIn(name, source, f"{name} is not stored in {stored}")
        texts = [("README.md", (MODEL / "README.md").read_text(encoding="utf-8"))]
        for path in sorted((MODEL / "src").glob("*.c4")):
            texts.append((path.name, path.read_text(encoding="utf-8")))
        leftovers = []
        for label, text in texts:
            cleaned = text
            for name in SPANISH_NAMES_IN_CODE:
                cleaned = cleaned.replace(name, "")
            if SPANISH_MARKERS.search(cleaned):
                leftovers.append(label)
        self.assertEqual([], leftovers, "Spanish remains in: " + ", ".join(leftovers))

    def test_one_adr_source_and_one_specification(self):
        adr = next(ADR_DIR.glob("ADR-033-*.md")).read_text(encoding="utf-8")
        self.assertIn("architecture/likec4", adr)
        self.assertNotIn("210-architecture-model", adr)
        spec = (ROOT / "docs/openspec/specs/architecture-model/spec.md").read_text(encoding="utf-8")
        self.assertIn("architecture/likec4", spec)
        self.assertNotIn("210-architecture-model", spec)
        removed = ROOT / "docs/openspec/specs/architecture-as-code/spec.md"
        self.assertFalse(removed.exists(), "architecture-as-code is still a second specification")

    def test_open_security_items_give_number_and_state_only(self):
        published = []
        for path in list((MODEL / "src").glob("*.c4")) + [
            MODEL / "README.md",
            PAGES_DATA,
            ROOT / "github-page/lib/i18n/strings-model.ts",
            ROOT / "docs/200-architecture/201-SAD/sad.md",
            ROOT / "docs/200-architecture/206-security/README.md",
            ROOT / "docs/200-architecture/209-deployment/README.md",
            ROOT / "docs/200-architecture/207-monitoring/README.md",
            ROOT / "docs/300-development/303-testing/TEST-PLAN.md",
        ]:
            if path.is_file():
                published.append((path.relative_to(ROOT).as_posix(), path.read_text(encoding="utf-8")))
        leaks = []
        for label, text in published:
            if re.search(r"#2490", text) and re.search(
                r"enforcement disabled|main is unprotected|aplicación está desactivada|no tiene protección",
                text,
                re.I,
            ):
                leaks.append(label)
        self.assertEqual([], leaks, "open security item #2490 is described in full in: " + ", ".join(leaks))
        model = "\n".join(text for label, text in published if label.startswith("architecture/likec4/src/"))
        self.assertRegex(model, r"Issue #2490,\s*open|#2490.*open", "the model must give #2490 as Issue #2490, open")

    def test_published_merge_text_gives_the_desired_rule_and_the_issue_only(self):
        """Two published texts said that GitHub refuses a merge. The live state is issue #2490: number and state, no more."""
        claim = re.compile(
            r"refuses every merge|cannot merge|no se puede fusionar|live ruleset still|release PRs use required checks"
            r"|enforces PR-only",
            re.I,
        )
        published = {
            "docs/200-architecture/208-devsecops/README.md": r"issue #2490, open",
            "github-page/app/ai-sdlc/quality-gates/page.tsx": r"issue #2490, open",
            "github-page/lib/i18n/strings-pages.ts": r"issue #2490, abierto",
        }
        for relative, state in published.items():
            with self.subTest(relative):
                text = (ROOT / relative).read_text(encoding="utf-8")
                self.assertEqual([], claim.findall(text))
                self.assertRegex(text, state)


if __name__ == "__main__":
    unittest.main()
