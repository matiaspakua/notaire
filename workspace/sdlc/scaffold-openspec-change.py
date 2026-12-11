#!/usr/bin/env python3
"""Adopter shim. Implementation: framework/ai-sdlc/plugins/openspec/scaffold-openspec-change.py"""
from __future__ import annotations

import json
import os
import runpy
import sys
from pathlib import Path

ROOT = Path(os.environ.get("NOTAIRE_REPO_ROOT") or Path(__file__).resolve().parents[2])
os.environ["AISDLC_REPO_ROOT"] = str(ROOT)
os.environ.setdefault("AISDLC_OPENSPEC_SCHEMA", "notaire-sdlc")
os.environ.setdefault(
    "AISDLC_MODULE_ROWS",
    json.dumps(
        [
            ["`backend-api`", "backend-api"],
            ["`frontend`", "frontend"],
            ["`frontend-swing`", "frontend-swing"],
            ["`infra` / observability", "infra"],
            ["CI/CD (`.github/workflows`)", "ci"],
        ]
    ),
)
TARGET = Path(__file__).resolve().parents[2] / "framework" / "ai-sdlc" / "plugins" / "openspec" / "scaffold-openspec-change.py"
if __name__ == "__main__":
    sys.argv[0] = str(TARGET)
    runpy.run_path(str(TARGET), run_name="__main__")
