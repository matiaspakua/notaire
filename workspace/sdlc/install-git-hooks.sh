#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/gates/install_git_hooks.sh
export AISDLC_HOOKS_PATH="${AISDLC_HOOKS_PATH:-.githooks}"
export AISDLC_HOOKS_CHMOD="${AISDLC_HOOKS_CHMOD:-.githooks/* workspace/sdlc/preflight.sh backend-api/tools/spotless-fallback.sh}"
exec bash "$(cd "$(dirname "$0")" && pwd)/../../framework/ai-sdlc/gates/install_git_hooks.sh" "$@"
