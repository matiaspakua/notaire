#!/usr/bin/env python3
"""Adopter shim. Implementation: framework/ai-sdlc/plugins/openspec/check-openspec-archive-hygiene.py"""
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

_TARGET = _target("check-openspec-archive-hygiene.py")
_spec = importlib.util.spec_from_file_location("_kit_hygiene", _TARGET)
_mod = importlib.util.module_from_spec(_spec)
assert _spec.loader is not None
_spec.loader.exec_module(_mod)
for _name, _value in vars(_mod).items():
    if not _name.startswith("_"):
        globals()[_name] = _value


def main(argv=None):
    _mod.resolve_issue_states = globals()["resolve_issue_states"]
    if argv is None:
        return _mod.main()
    return _mod.main(argv)


if __name__ == "__main__":
    sys.exit(main())
