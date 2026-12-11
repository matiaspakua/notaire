#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/gates/add_wip_label.sh
exec bash "$(cd "$(dirname "$0")" && pwd)/../../framework/ai-sdlc/gates/add_wip_label.sh" "$@"
