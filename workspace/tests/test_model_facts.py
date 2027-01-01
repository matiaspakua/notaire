#!/usr/bin/env python3
"""How model_facts.py counts the repository (#2626)."""

from __future__ import annotations

import importlib.util
import json
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SCRIPT = ROOT / "workspace" / "sdlc" / "model_facts.py"


def load():
    spec = importlib.util.spec_from_file_location("model_facts", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def touch(path: Path, text: str = "") -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


class ModelFactsTest(unittest.TestCase):
    def setUp(self):
        self.assertTrue(SCRIPT.is_file(), "workspace/sdlc/model_facts.py is missing")
        self.mod = load()

    def test_counts_pins_and_environment_services_come_from_the_tree(self):
        with tempfile.TemporaryDirectory() as raw:
            root = Path(raw)
            java = root / "backend-api/src/main/java/com/licensis/notaire"
            touch(java / "domain/audit/.keep")
            touch(java / "domain/item/.keep")
            touch(java / "application/usecase/deed/.keep")
            touch(java / "adapter/in/web/user/.keep")
            touch(java / "adapter/out/persistence/deed/.keep")
            touch(java / "adapter/out/persistence/role/.keep")
            touch(java / "business/Deed.java", "@Entity\nclass Deed {}\n")
            touch(java / "adapter/out/persistence/role/Role.java", "@Entity\nclass Role {}\n")
            touch(java / "repository/DeedRepository.java", "interface DeedRepository {}\n")
            touch(
                java / "application/port/in/document/ExternalEntityDocumentUseCase.java",
                "import com.licensis.notaire.dto.Dto;\n",
            )
            touch(
                root / "workspace/modules.yaml",
                "modules:\n  ai-sdlc-framework:\n    path: framework/ai-sdlc\n    responsibility: kit @ abcdef1\n  repolens:\n    path: framework/repolens\n    responsibility: graph @ 1234567\n",
            )
            touch(
                root / "docker-compose.yml",
                "services:\n  postgres:\n    image: postgres:16.15\n  backend:\n    image: example/backend:1\n",
            )
            touch(
                root / "infra/observability/docker-compose.yml",
                "services:\n  loki:\n    image: grafana/loki:3\n  promtail:\n    image: grafana/promtail:3\n",
            )
            facts = self.mod.collect(root)
            self.assertEqual("2", str(facts["counts"]["Domain contexts"]))
            self.assertEqual("1", str(facts["counts"]["Use-case contexts"]))
            self.assertEqual("1", str(facts["counts"]["Web contexts"]))
            self.assertEqual("2", str(facts["counts"]["Persistence contexts"]))
            self.assertEqual("2", str(facts["counts"]["Entities"]))
            self.assertEqual("1", str(facts["counts"]["Entities in business"]))
            self.assertEqual("1", str(facts["counts"]["Repository files"]))
            self.assertEqual("1", str(facts["counts"]["Application files that import web DTOs"]))
            self.assertEqual("abcdef1", facts["pins"]["ai-sdlc-framework"])
            self.assertEqual("1234567", facts["pins"]["repolens"])
            local = {item["service"]: item["image"] for item in facts["environments"]["dev"]}
            self.assertEqual("postgres:16.15", local["postgres"])
            self.assertEqual("grafana/loki:3", local["loki"])
            self.assertEqual("grafana/promtail:3", local["promtail"])

    def test_the_live_tree_matches_the_printed_json(self):
        facts = self.mod.collect(ROOT)
        printed = self.mod.main([]) if hasattr(self.mod, "main") else facts
        if isinstance(printed, str):
            printed = json.loads(printed)
        self.assertEqual(facts["counts"]["Entities"], printed["counts"]["Entities"])
        self.assertIn("dev", facts["environments"])
        self.assertIn("prodKubernetes", facts["environments"])


if __name__ == "__main__":
    unittest.main()
