#!/usr/bin/env python3
"""Adopter shim for the kit claim protocol (#1646, #2459).

Sets this repository's board ids and policy module, then re-exports the kit.
"""
from __future__ import annotations

import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SDLC = Path(__file__).resolve().parent
os.environ.setdefault("AISDLC_REPO", "matiaspakua/notaire")
os.environ.setdefault("AISDLC_PROJECT_ID", "PVT_kwHOATJKDs4BRC9u")
os.environ.setdefault("AISDLC_STATUS_FIELD", "PVTSSF_lAHOATJKDs4BRC9uzg-_XNo")
os.environ.setdefault("AISDLC_STATUS_TODO", "f75ad846")
os.environ.setdefault("AISDLC_STATUS_IN_PROGRESS", "47fc9ee4")
os.environ.setdefault("AISDLC_STATUS_DONE", "98236657")
os.environ.setdefault("AISDLC_CLAIM_PREFIX", "notaire")
os.environ.setdefault("AISDLC_CLAIM_POLICY", "claim_policy")
sys.path.insert(0, str(ROOT / "framework" / "ai-sdlc"))
sys.path.insert(0, str(SDLC))

from aisdlc.claim_issue import claim, release_stale  # noqa: E402
from aisdlc.claim_protocol import claim_marker, is_stale, release_marker, winning_nonce  # noqa: E402
from claim_policy import lane_holder, refusal  # noqa: E402

RELEASE_MARKER = release_marker()


def main(argv: list[str]) -> int:
    from aisdlc.claim_issue import main as kit_main

    return kit_main(argv)


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
