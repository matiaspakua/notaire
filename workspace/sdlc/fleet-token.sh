#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/gates/fleet_token.sh
# Kit fleet_token.sh uses bare mktemp; the adapter honours ${TMPDIR:-/tmp}.
set -euo pipefail
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
export PATH="$REPO_ROOT/workspace/sdlc/bin:$PATH"
export FLEET_REPO="${FLEET_REPO:-matiaspakua/notaire}"
exec bash "$REPO_ROOT/framework/ai-sdlc/gates/fleet_token.sh" "$@"
