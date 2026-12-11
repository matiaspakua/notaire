#!/usr/bin/env python3
"""Adopter shim. Implementation: framework/ai-sdlc/plugins/openspec/check-delta-ops.py"""
from __future__ import annotations

import importlib.util
import os
import sys
from pathlib import Path

def _target(name: str) -> Path:
    root = os.environ.get("AISDLC_KIT_ROOT", "")
    if root:
        return Path(root) / "plugins" / "openspec" / name
    return Path(__file__).resolve().parents[2] / "framework" / "ai-sdlc" / "plugins" / "openspec" / name

_TARGET = _target("check-delta-ops.py")
_spec = importlib.util.spec_from_file_location("_kit_delta", _TARGET)
_mod = importlib.util.module_from_spec(_spec)
assert _spec.loader is not None
_spec.loader.exec_module(_mod)
find_problems = _mod.find_problems
main = _mod.main

if __name__ == "__main__":
    sys.exit(main(sys.argv))
