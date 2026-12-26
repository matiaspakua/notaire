#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/plugins/openspec/seed_change.sh
# The kit runs: cd "$REPO_ROOT/docs" && openspec new change "$NAME" --schema notaire-sdlc
# Kit seed_change.sh uses bare mktemp; the adapter honours ${TMPDIR:-/tmp}.
set -euo pipefail
SHIM_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SHIM_DIR/../.." && pwd)"
export AISDLC_REPO_ROOT="$REPO_ROOT"
export AISDLC_OPENSPEC_SCHEMA="${AISDLC_OPENSPEC_SCHEMA:-notaire-sdlc}"
export AISDLC_PLAN_HINT="${AISDLC_PLAN_HINT:-bash workspace/sdlc/validate-sdlc-plan.sh}"
IMPL="${AISDLC_OPENSPEC_SEED:-$REPO_ROOT/framework/ai-sdlc/plugins/openspec/seed_change.sh}"
# The self-test copies this shim into a throwaway tree; put bin/ first when present,
# including the kit checkout the test points at.
if [ -d "$SHIM_DIR/bin" ]; then
  export PATH="$SHIM_DIR/bin:$PATH"
elif [ -f "$IMPL" ]; then
  KIT_ROOT="$(cd "$(dirname "$IMPL")/../../../.." && pwd)"
  if [ -d "$KIT_ROOT/workspace/sdlc/bin" ]; then
    export PATH="$KIT_ROOT/workspace/sdlc/bin:$PATH"
  fi
fi
exec bash "$IMPL" "$@"
