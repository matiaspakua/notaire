#!/usr/bin/env python3
"""Guards ADR-035 / #2549: CU74 names which process the 300 MB line applies to.

The 2026-12-06 sample was 674.1 MiB RSS for the API container, whose limit is 1024 MiB.
Run with: python3 docs/tests/test_memory_budget.py
"""
from __future__ import annotations

import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CU = ROOT / "docs/100-business/102-use-cases/CU74 – Performance and Caching Strategy.md"
SRS = ROOT / "docs/100-business/101-requirements/SRS - Especificacion de Requerimientos.md"
CSV = ROOT / "docs/100-business/101-requirements/requerimientos.csv"


class MemoryBudgetTest(unittest.TestCase):
    def test_cu74_separates_the_desktop_line_from_the_api_container(self):
        text = CU.read_text(encoding="utf-8")
        self.assertNotIn("por debajo de 300 MB por proceso", text)
        self.assertIn("674.1 MiB", text)
        self.assertIn("1024 MiB", text)
        self.assertIn("ADR-035", text)

    def test_srs_and_catalog_name_the_notary_computer(self):
        text = SRS.read_text(encoding="utf-8")
        catalog = CSV.read_text(encoding="utf-8")
        for body in (text, catalog):
            self.assertIn("computadora del notario", body)
            self.assertIn("1024 MiB", body)
        self.assertNotIn("no deberá consumir más de 300 MB de memoria RAM.", text)


if __name__ == "__main__":
    unittest.main()
