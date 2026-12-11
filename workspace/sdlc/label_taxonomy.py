#!/usr/bin/env python3
"""Adopter shim. The rename table is `.aisdlc/label-taxonomy.json`.

Folding lives in `aisdlc.taxonomy`.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path
from typing import Iterable

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "framework" / "ai-sdlc"))

from aisdlc.taxonomy import expand as _expand  # noqa: E402
from aisdlc.taxonomy import has as _has  # noqa: E402
from aisdlc.taxonomy import legacy_index  # noqa: E402
from aisdlc.taxonomy import type_labels as _type_labels  # noqa: E402
from aisdlc.taxonomy import wip_label as _wip_label  # noqa: E402

_DATA = json.loads((ROOT / ".aisdlc" / "label-taxonomy.json").read_text(encoding="utf-8"))
RENAMES: dict[str, str] = dict(_DATA["renames"])
CREATE: dict[str, tuple[str, str]] = {key: tuple(value) for key, value in _DATA["create"].items()}
DELETE: tuple[str, ...] = tuple(_DATA["delete"])
LEGACY: dict[str, frozenset[str]] = legacy_index(RENAMES)
TYPE_LABELS = frozenset(new for new in RENAMES.values() if new.startswith("type:"))
WIP_LEGACY = "in-progress"


def expand(labels: Iterable[str]) -> set[str]:
    return _expand(labels, RENAMES, LEGACY)


def type_labels(labels: Iterable[str]) -> set[str]:
    return _type_labels(labels, RENAMES)


def has(labels: Iterable[str], new_name: str) -> bool:
    return _has(labels, new_name, RENAMES)


def wip_label(existing: Iterable[str]) -> str:
    return _wip_label(existing, RENAMES, WIP_LEGACY)
