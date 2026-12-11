#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/gates/publish_progress.sh
exec bash "$(cd "$(dirname "$0")" && pwd)/../../framework/ai-sdlc/gates/publish_progress.sh" "$@"
