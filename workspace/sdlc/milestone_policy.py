#!/usr/bin/env python3
"""Adopter shim. Descriptions: `.aisdlc/milestone-descriptions.json`.

Classification lives in `framework/ai-sdlc/plugins/tracker/milestone_policy.py`.
"""
from __future__ import annotations

import importlib.util
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
os.environ["AISDLC_MILESTONE_DESCRIPTIONS"] = str(ROOT / ".aisdlc" / "milestone-descriptions.json")
sys.path.insert(0, str(Path(__file__).resolve().parent))
from label_taxonomy import expand as _expand  # noqa: E402

_TARGET = ROOT / "framework" / "ai-sdlc" / "plugins" / "tracker" / "milestone_policy.py"
_spec = importlib.util.spec_from_file_location("aisdlc_tracker_schedule", _TARGET)
_mod = importlib.util.module_from_spec(_spec)
assert _spec.loader is not None
sys.modules[_spec.name] = _mod
_spec.loader.exec_module(_mod)
_mod.bind_expand(_expand)
for _name, _value in vars(_mod).items():
    if not _name.startswith("_"):
        globals()[_name] = _value
