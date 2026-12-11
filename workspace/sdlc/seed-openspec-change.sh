#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/plugins/openspec/seed_change.sh
# The kit runs: cd "$REPO_ROOT/docs" && openspec new change "$NAME" --schema notaire-sdlc
set -euo pipefail
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
export AISDLC_REPO_ROOT="$REPO_ROOT"
export AISDLC_OPENSPEC_SCHEMA="${AISDLC_OPENSPEC_SCHEMA:-notaire-sdlc}"
export AISDLC_PLAN_HINT="${AISDLC_PLAN_HINT:-bash workspace/sdlc/validate-sdlc-plan.sh}"
IMPL="${AISDLC_OPENSPEC_SEED:-$REPO_ROOT/framework/ai-sdlc/plugins/openspec/seed_change.sh}"
exec bash "$IMPL" "$@"
