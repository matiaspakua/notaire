#!/usr/bin/env python3
"""Adopter shim. Implementation: framework/ai-sdlc/plugins/tracker/apply_milestone_policy.py"""
from __future__ import annotations

import importlib.util
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
os.environ["AISDLC_REPO_ROOT"] = str(ROOT)
os.environ.setdefault("AISDLC_REPO", "matiaspakua/notaire")
os.environ.setdefault("AISDLC_OWNER", "matiaspakua")
os.environ.setdefault("AISDLC_PROJECT_ID", "PVT_kwHOATJKDs4BRC9u")
os.environ["AISDLC_MILESTONE_DESCRIPTIONS"] = str(ROOT / ".aisdlc" / "milestone-descriptions.json")

# Bind label folding on the schedule module before the apply tool imports it.
import milestone_policy  # noqa: E402,F401

_TARGET = ROOT / "framework" / "ai-sdlc" / "plugins" / "tracker" / "apply_milestone_policy.py"
_spec = importlib.util.spec_from_file_location("aisdlc_tracker_apply", _TARGET)
_mod = importlib.util.module_from_spec(_spec)
assert _spec.loader is not None
_spec.loader.exec_module(_mod)
for _name, _value in vars(_mod).items():
    if not _name.startswith("_"):
        globals()[_name] = _value


def main(argv=None):
    # Kit main() looks up GitHub / load_issues / snapshot paths on the kit module.
    # Rebind from this shim so a caller that patches the public names is honoured,
    # including when `gh auth token` is unavailable.
    _mod.GitHub = GitHub
    _mod.load_issues = load_issues
    _mod.SNAPSHOT = SNAPSHOT
    _mod.PAGE_SNAPSHOT = PAGE_SNAPSHOT
    if argv is None:
        return _mod.main()
    old = sys.argv
    sys.argv = argv
    try:
        return _mod.main()
    finally:
        sys.argv = old


if __name__ == "__main__":
    sys.exit(main())
