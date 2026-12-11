#!/usr/bin/env python3
"""Adopter shim. Implementation: framework/ai-sdlc/plugins/tracker/check-board-status-label-coherence.py"""
from __future__ import annotations

import importlib.util
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
os.environ.setdefault("BOARD_COHERENCE_OWNER", "matiaspakua")
os.environ.setdefault("BOARD_COHERENCE_REPO", "matiaspakua/notaire")
os.environ.setdefault("BOARD_COHERENCE_PROJECT", "1")
os.environ.setdefault("BOARD_COHERENCE_PROJECT_ID", "PVT_kwHOATJKDs4BRC9u")
sys.path.insert(0, str(Path(__file__).resolve().parent))

_TARGET = ROOT / "framework" / "ai-sdlc" / "plugins" / "tracker" / "check-board-status-label-coherence.py"
_spec = importlib.util.spec_from_file_location("aisdlc_tracker_coherence", _TARGET)
_mod = importlib.util.module_from_spec(_spec)
assert _spec.loader is not None
sys.modules[_spec.name] = _mod
_spec.loader.exec_module(_mod)
from label_taxonomy import expand, type_labels  # noqa: E402

_mod.bind_labels(expand, type_labels)
for _name, _value in vars(_mod).items():
    if not _name.startswith("_"):
        globals()[_name] = _value


def load_all_issue_items(**kwargs):
    _mod.fetch_project_items_graphql = fetch_project_items_graphql
    _mod.fetch_issue = fetch_issue
    return _mod.load_all_issue_items(**kwargs)


def main(argv=None):
    return _mod.main(argv)


if __name__ == "__main__":
    sys.exit(main())
