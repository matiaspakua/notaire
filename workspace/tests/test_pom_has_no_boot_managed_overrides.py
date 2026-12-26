#!/usr/bin/env python3
"""Root pom uses Boot 4.2.1 and no hand-made Tomcat/Jackson overrides (#2611)."""

from __future__ import annotations

import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
POM = ROOT / "pom.xml"
NS = {"m": "http://maven.apache.org/POM/4.0.0"}
OVERRIDES = ("tomcat.version", "jackson-2-bom.version", "jackson-bom.version")


class PomHasNoBootManagedOverridesTest(unittest.TestCase):
    def test_parent_is_boot_4_2_1_and_overrides_are_absent(self):
        tree = ET.parse(POM)
        parent = tree.find("m:parent/m:version", NS)
        self.assertIsNotNone(parent)
        self.assertEqual("4.2.1", parent.text)
        properties = tree.find("m:properties", NS)
        names = []
        if properties is not None:
            names = [child.tag.split("}", 1)[-1] for child in list(properties)]
        for name in OVERRIDES:
            self.assertNotIn(name, names, f"pom.xml still overrides {name}")


if __name__ == "__main__":
    unittest.main()
