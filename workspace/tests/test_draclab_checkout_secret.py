"""NOTAIRE_GH_SECRET is documented as a draclab-only git insteadOf and never stored (#2562)."""

from __future__ import annotations

import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DOCS = (
    ROOT / "AGENTS.md",
    ROOT / "docs/300-development/304-ai-sdlc-cloud/ENVIRONMENT-CHECKLIST.md",
)


class DraclabCheckoutSecretTest(unittest.TestCase):
    def test_docs_name_the_secret_and_do_not_store_a_token(self) -> None:
        for path in DOCS:
            text = path.read_text(encoding="utf-8")
            self.assertIn("NOTAIRE_GH_SECRET", text, path.name)
            self.assertIn('insteadOf "https://github.com/draclab/"', text, path.name)
            self.assertNotIn("ghp_", text, path.name)
            self.assertNotIn("github_pat_", text, path.name)


if __name__ == "__main__":
    unittest.main()
