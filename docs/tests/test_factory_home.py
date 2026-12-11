"""#2463: generic skills live in the kit; local-ai and adopter docs stay here."""
from __future__ import annotations

import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ADR = ROOT / "docs" / "200-architecture" / "202-ADR" / "ADR-036-factory-home.md"
SKILLS = (
    "api-contract-testing",
    "architecture-decision-design",
    "ci-cd-quality-gates",
    "delivery-maturity-roadmap",
    "devsecops-traceability",
    "operations-observability-readiness",
    "qa-automation-strategy",
    "secure-threat-modeling",
    "ui-design",
    "motion-design",
)


class FactoryHomeTest(unittest.TestCase):
    def test_the_decision_keeps_local_ai_and_adopter_docs_here(self):
        text = ADR.read_text(encoding="utf-8")
        self.assertIn("Accepted", text)
        self.assertIn("local-ai", text)
        self.assertIn("docs/300-development/306-ai-sdlc-framework", text)

    def test_generic_skills_are_links_into_the_kit(self):
        for name in SKILLS:
            skill = ROOT / ".claude" / "skills" / name / "SKILL.md"
            self.assertTrue(skill.is_symlink(), name)
            self.assertTrue(skill.is_file(), name)


if __name__ == "__main__":
    unittest.main()
