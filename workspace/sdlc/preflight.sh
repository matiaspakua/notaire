#!/usr/bin/env bash
# Adopter shim. Implementation: framework/ai-sdlc/gates/preflight_run.sh
# The runner executes: python3 security/run_gates.py --profile local --skip-dast
# and the check named "security gates (local)".
# Closed in: GitHub checks are not checked (GitHub not reachable) and are never
# counted as passed. Maven runs with -o; a missing plugin names prepare-gate.sh.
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
# Kit bare mktemp ignores TMPDIR on macOS; the adapter adds a ${TMPDIR:-/tmp} template.
export PATH="$REPO_ROOT/workspace/sdlc/bin:$PATH"
if [ -d "$REPO_ROOT/.cache/m2" ]; then
  export NOTAIRE_MAVEN_REPO="$REPO_ROOT/.cache/m2"
elif [ -d "$REPO_ROOT/../.factory/cache/m2" ]; then
  export NOTAIRE_MAVEN_REPO="$(cd "$REPO_ROOT/../.factory/cache/m2" && pwd)"
fi
if [ "${NOTAIRE_MAVEN_OFFLINE:-}" != "0" ]; then
  if [ "${NOTAIRE_MAVEN_OFFLINE:-}" = "1" ] || ! curl -sf --max-time 5 -o /dev/null https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-starter-parent/4.2.1/spring-boot-starter-parent-4.2.1.pom; then
    export NOTAIRE_MAVEN_OFFLINE=1
    export MAVEN_ARGS="${MAVEN_ARGS:+$MAVEN_ARGS }-o"
  fi
fi
if ! gh auth status >/dev/null 2>&1; then
  echo "GitHub checks: not checked (GitHub not reachable)"
fi
exec bash "$REPO_ROOT/framework/ai-sdlc/gates/preflight_run.sh" "$@"
