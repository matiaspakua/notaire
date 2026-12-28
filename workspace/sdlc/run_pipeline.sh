#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/gates/pipeline_run.sh
# The runner executes:
#   python3 security/run_gates.py --profile local --skip-dast
#   python3 security/run_gates.py --profile local --only dast
set -euo pipefail
REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$REPO_ROOT"
export AISDLC_BACKEND_DIR=backend-api
export AISDLC_SDLC_DIR=workspace/sdlc
export AISDLC_PRODUCT=notaire
export AISDLC_TESTING_CHECKOUT=notaire-testing
export AISDLC_SONAR_BACKEND=notaire-backend
export AISDLC_SONAR_FRONTEND=notaire-frontend
export AISDLC_REPO_ROOT="$REPO_ROOT"
export AISDLC_APP_ROOT="${NOTAIRE_APP_ROOT:-$REPO_ROOT}"
export AISDLC_TESTING_ROOT="${NOTAIRE_TESTING_ROOT:-}"
skip_reset=0
for arg in "$@"; do
  case "$arg" in
    --fast|--fix|--help|-h) skip_reset=1 ;;
  esac
done
if [ "$skip_reset" -eq 0 ] && docker info >/dev/null 2>&1; then
  bash "$REPO_ROOT/workspace/sdlc/empty_stack.sh" || exit 1
fi
exec bash "$REPO_ROOT/framework/ai-sdlc/gates/pipeline_run.sh" "$@"
