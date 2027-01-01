#!/usr/bin/env python3
"""Guards #2505: SAD and TEST-PLAN repeat counts only inside a generated block."""

from __future__ import annotations

import importlib.util
import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "workspace" / "sdlc" / "repo_facts.py"
TARGETS = (
    ROOT / "docs" / "200-architecture" / "201-SAD" / "sad.md",
    ROOT / "docs" / "300-development" / "303-testing" / "TEST-PLAN.md",
)


def load():
    spec = importlib.util.spec_from_file_location("repo_facts", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def touch(path: Path, text: str = "") -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


class CollectTest(unittest.TestCase):
    def setUp(self):
        self.mod = load()

    def test_counts_come_from_the_tree(self):
        import tempfile

        with tempfile.TemporaryDirectory() as raw:
            root = Path(raw)
            touch(root / "backend-api/src/test/unit/ATest.java")
            touch(root / "backend-api/src/test/integration/BTest.java")
            touch(root / "backend-api/src/test/notes/Notes.java")
            touch(root / "frontend/src/a.test.ts")
            touch(root / "frontend/src/b.test.tsx")
            touch(root / "frontend/src/c.ts")
            touch(root / "testing/e2e/tests/TS-0001-x.spec.ts")
            touch(root / "backend-api/api-test/00-auth/01-login.yml")
            touch(root / "backend-api/api-test/folder.yml")
            touch(root / "backend-api/api-test/opencollection.yml")
            touch(root / "backend-api/api-test/environments/local.yml")
            touch(root / "backend-api/src/main/resources/db/migration/V2__b.sql")
            touch(root / "backend-api/src/main/resources/db/migration/V10__a.sql")
            touch(root / "backend-api/src/test/resources/db/migration/V99__no.sql")
            touch(root / "backend-api/src/main/java/com/licensis/notaire/domain/deed/.keep")
            touch(root / "backend-api/src/main/java/com/licensis/notaire/domain/person/.keep")
            touch(root / "backend-api/src/main/java/com/licensis/notaire/application/usecase/deed/.keep")
            touch(root / "frontend/src/core/deed/.keep")
            touch(
                root / "backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt",
                "# note\nR8 | a -> b\n\nR8 | c -> d\n",
            )
            touch(
                root / "backend-api/src/test/resources/architecture/hexagon-baseline.txt",
                "# empty of violations\n",
            )
            facts = self.mod.collect(root)
            self.assertEqual("2", facts["Backend test classes"])
            self.assertEqual("2", facts["Frontend Vitest files"])
            self.assertEqual("1", facts["Playwright specs"])
            self.assertIn("testing/e2e/tests", facts["Playwright specs source"])
            self.assertEqual("1", facts["Bruno requests"])
            self.assertEqual("V10", facts["Flyway version"])
            self.assertEqual("2", facts["Domain contexts"])
            self.assertEqual("1", facts["Use-case contexts"])
            self.assertEqual("1", facts["Frontend contexts"])
            self.assertEqual("2", facts["R8 baseline lines"])
            self.assertEqual("0", facts["Hexagon baseline lines"])

    def test_playwright_count_uses_the_fleet_file_when_suites_are_not_vendored(self):
        import tempfile

        with tempfile.TemporaryDirectory() as raw:
            root = Path(raw)
            touch(
                root / "github-page/lib/testing-fleet-facts.json",
                json.dumps({"pin": "testing-v1.1.0", "e2eSpecCount": 108}),
            )
            facts = self.mod.collect(root)
            self.assertEqual("108", facts["Playwright specs"])
            self.assertIn("testing-v1.1.0", facts["Playwright specs source"])


class DriftTest(unittest.TestCase):
    def test_marked_blocks_match_the_tree(self):
        mod = load()
        problems = mod.check(ROOT)
        self.assertEqual([], problems, "\n".join(problems))

    def test_sad_does_not_keep_the_november_size_column(self):
        text = (ROOT / "docs/200-architecture/201-SAD/sad.md").read_text(encoding="utf-8")
        for stale in ("430 test classes", "148 test files", "107 specs", "652-line", "lists 652"):
            self.assertNotIn(stale, text, stale)

    def test_the_sad_has_no_typed_count(self):
        """N8 to N11: the SAD repeats architecture counts only inside the generated block."""
        text = (ROOT / "docs/200-architecture/201-SAD/sad.md").read_text(encoding="utf-8")
        generated = text.split("<!-- repo-facts -->", 1)
        self.assertEqual(2, len(generated), "the SAD has no repo-facts block")
        outside = generated[0] + generated[1].split("<!-- /repo-facts -->", 1)[-1]
        stale = (
            "36 `@Entity`",
            "36 Spring Data repositories",
            "19 contexts with a plain-Java model",
            "40 application files in 8 contexts",
            "#2485](https://github.com/matiaspakua/notaire/issues/2485)",
            "24 contexts: thin controllers",
        )
        for item in stale:
            self.assertNotIn(item, outside, item)
        self.assertIn("#2350", text)


if __name__ == "__main__":
    unittest.main()
