#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/gates/check_heavy_ci.sh
HERE="$(cd "$(dirname "$0")" && pwd)"
export AISDLC_HEAVY_CI_MAP="${AISDLC_HEAVY_CI_MAP:-$HERE/heavy-ci-checks.tsv}"
export AISDLC_LOCAL_GATE="${AISDLC_LOCAL_GATE:-bash workspace/sdlc/preflight.sh --full}"
exec bash "$HERE/../../framework/ai-sdlc/gates/check_heavy_ci.sh" "$@"
