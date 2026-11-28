#!/usr/bin/env bash
# QA pin: suites live in matiaspakua/notaire-testing. This stub only checks the workflow pins.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"
python3 workspace/tests/test_testing_workflow_pin.py
