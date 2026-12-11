#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/gates/preflight_run.sh
# The runner executes: python3 security/run_gates.py --profile local --skip-dast
# and the check named "security gates (local)".
set -uo pipefail
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$REPO_ROOT"
export AISDLC_BACKEND_DIR=backend-api
export AISDLC_SDLC_DIR=workspace/sdlc
export AISDLC_PRODUCT=notaire
export AISDLC_TESTING_CHECKOUT=notaire-testing
export AISDLC_FRONTEND_CONTAINER=notaire-frontend
export AISDLC_APP_ENV=NOTAIRE_APP_ROOT
export AISDLC_TESTING_ENV=NOTAIRE_TESTING_ROOT
export AISDLC_RATE_LIMIT_VAR=NOTAIRE_API_RATE_LIMIT_MAX
export AISDLC_REPO_ROOT="$REPO_ROOT"
export AISDLC_APP_ROOT="${NOTAIRE_APP_ROOT:-$REPO_ROOT}"
export AISDLC_TESTING_ROOT="${NOTAIRE_TESTING_ROOT:-}"
export AISDLC_SECURITY_GATES_DONE="${AISDLC_SECURITY_GATES_DONE:-${NOTAIRE_SECURITY_GATES_DONE:-0}}"
export NOTAIRE_APP_ROOT="$AISDLC_APP_ROOT"
exec bash "$REPO_ROOT/framework/ai-sdlc/gates/preflight_run.sh" "$@"
