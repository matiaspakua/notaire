#!/usr/bin/env python3
"""Rewrite the repo-facts blocks in the SAD and the test plan. --check only compares."""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from repo_facts import check, write

ROOT = Path(__file__).resolve().parents[2]


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="exit 1 when a block drifted")
    args = parser.parse_args()
    if args.check:
        problems = check(ROOT)
        for problem in problems:
            print(problem, file=sys.stderr)
        return 1 if problems else 0
    write(ROOT)
    print("rewrote repo-facts blocks")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
