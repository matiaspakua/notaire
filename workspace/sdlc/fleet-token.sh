#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/gates/fleet_token.sh
export FLEET_REPO="${FLEET_REPO:-matiaspakua/notaire}"
exec bash "$(cd "$(dirname "$0")" && pwd)/../../framework/ai-sdlc/gates/fleet_token.sh" "$@"
