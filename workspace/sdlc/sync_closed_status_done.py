#!/usr/bin/env python3
"""Adopter shim. Implementation: framework/ai-sdlc/plugins/tracker/sync_closed_status_done.py"""
from __future__ import annotations

import importlib.util
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
os.environ.setdefault("BOARD_COHERENCE_OWNER", "matiaspakua")
os.environ.setdefault("BOARD_COHERENCE_PROJECT", "1")
os.environ.setdefault("BOARD_COHERENCE_PROJECT_ID", "PVT_kwHOATJKDs4BRC9u")

_TARGET = ROOT / "framework" / "ai-sdlc" / "plugins" / "tracker" / "sync_closed_status_done.py"
_spec = importlib.util.spec_from_file_location("aisdlc_tracker_sync", _TARGET)
_mod = importlib.util.module_from_spec(_spec)
assert _spec.loader is not None
_spec.loader.exec_module(_mod)
for _name, _value in vars(_mod).items():
    if not _name.startswith("_"):
        globals()[_name] = _value

if __name__ == "__main__":
    sys.exit(main())
