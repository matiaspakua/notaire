#!/usr/bin/env python3
"""Surefire runs headless and loads Mockito as a javaagent closed in (#2611)."""

from __future__ import annotations

import unittest
from pathlib import Path

POM = Path(__file__).resolve().parents[2] / "backend-api" / "pom.xml"


class SurefireClosedInArgsTest(unittest.TestCase):
    def test_surefire_is_headless_and_loads_mockito_as_javaagent(self):
        text = POM.read_text(encoding="utf-8")
        self.assertTrue("@{argLine}" in text, "surefire does not append JaCoCo @{argLine}")
        self.assertTrue("-Djava.awt.headless=true" in text, "surefire is not headless")
        self.assertTrue("-javaagent" in text, "surefire does not load Mockito as -javaagent")
        self.assertTrue("mockito" in text.lower(), "surefire does not name mockito")
        self.assertTrue(
            "dependency:properties" in text.replace("maven-dependency-plugin:", "dependency:"),
            "surefire does not resolve the Mockito agent with dependency:properties",
        )


if __name__ == "__main__":
    unittest.main()
