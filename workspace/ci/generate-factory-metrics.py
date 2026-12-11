#!/usr/bin/env python3
"""Generate github-page/lib/factory-metrics-snapshot.json from `aisdlc metrics factory --json` (#2447).

The shaping lives in ``aisdlc.snapshots``. This file is the adopter path and the method string.

USAGE
  python3 workspace/ci/generate-factory-metrics.py                 # run the kit, write the snapshot
  python3 workspace/ci/generate-factory-metrics.py --from report.json
  python3 workspace/ci/generate-factory-metrics.py --check         # validate the committed snapshot
"""
from __future__ import annotations

import argparse
import importlib.util
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUTPUT = ROOT / "github-page" / "lib" / "factory-metrics-snapshot.json"
KIT = [sys.executable, str(ROOT / "framework/ai-sdlc/bin/aisdlc"), "--profile", ".aisdlc/aisdlc.toml",
       "metrics", "factory", "--json"]
METHOD = "python3 workspace/ci/generate-factory-metrics.py (aisdlc metrics factory --json)"


def _load():
    path = ROOT / "framework/ai-sdlc/aisdlc/snapshots.py"
    spec = importlib.util.spec_from_file_location("aisdlc_snapshots", path)
    module = importlib.util.module_from_spec(spec)
    assert spec.loader is not None
    spec.loader.exec_module(module)
    return module


_mod = _load()


def slim(report: dict) -> dict:
    return _mod.slim(report, method=METHOD)


write = _mod.write
validate = _mod.validate


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--from", dest="source", type=Path, help="read a saved `metrics factory --json` report")
    args = parser.parse_args()
    if args.check:
        validate(json.loads(OUTPUT.read_text(encoding="utf-8")))
        print(f"ok {OUTPUT}")
        return 0
    if args.source:
        report = json.loads(args.source.read_text(encoding="utf-8"))
    else:
        report = json.loads(subprocess.run(KIT, cwd=ROOT, check=True, capture_output=True, text=True).stdout)
    snap = slim(report)
    validate(snap)
    print(f"{'wrote' if write(snap, OUTPUT) else 'unchanged'} {OUTPUT} ({len(snap['intents'])} intents)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
