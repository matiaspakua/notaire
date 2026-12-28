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
# Every gate run reads prepared Maven data only. No network probe.
export NOTAIRE_MAVEN_OFFLINE=1
case " ${MAVEN_ARGS:-} " in
  *" -o "*|*" --offline "*) ;;
  *) export MAVEN_ARGS="${MAVEN_ARGS:+$MAVEN_ARGS }-o" ;;
esac
need_empty=0
full=0
for arg in "$@"; do
  case "$arg" in
    --full|--all) full=1 ;;
  esac
done
if [ "$full" -eq 1 ]; then
  affected="$(python3 "$REPO_ROOT/workspace/sdlc/preflight_affected.py" --base origin/main 2>/dev/null || true)"
  if [ -z "$affected" ]; then
    affected=all
  fi
  case " $affected " in
    *" stack "*|*" all "*|stack|all)
      folder_project="$(basename "$REPO_ROOT" | tr '[:upper:]' '[:lower:]' | tr -cd 'a-z0-9_-')"
      folder_project="${folder_project#"${folder_project%%[!_-]*}"}"
      folder_project="${folder_project:-notaire}"
      if docker info >/dev/null 2>&1; then
        if ! docker volume inspect "${folder_project}_postgres_data" >/dev/null 2>&1; then
          docker volume create \
            --label "notaire.installation=development" \
            --label "com.docker.compose.project=${folder_project}" \
            --label "com.docker.compose.volume=postgres_data" \
            "${folder_project}_postgres_data" >/dev/null
        fi
      fi
      if ! curl -sf http://localhost:8080/actuator/health >/dev/null 2>&1 \
         || ! curl -sf -o /dev/null http://localhost:3000 >/dev/null 2>&1; then
        need_empty=1
      fi
      ;;
  esac
fi
if [ "$need_empty" -eq 1 ]; then
  bash "$REPO_ROOT/workspace/sdlc/empty_stack.sh" --no-admin || exit 1
fi
rm -f "${TMPDIR:-/tmp}/notaire-github-not-checked"
github_unavailable=0
if ! command -v gh >/dev/null 2>&1 || ! gh auth status >/dev/null 2>&1; then
  github_unavailable=1
  echo "GitHub checks: not checked (GitHub not reachable)"
fi
export NOTAIRE_GITHUB_UNAVAILABLE="$github_unavailable"
# The kit runner stays unchanged. Rewrite its summary so a GitHub check that
# was not verified is listed as not checked, never as passed.
bash "$REPO_ROOT/framework/ai-sdlc/gates/preflight_run.sh" "$@" \
  | python3 "$REPO_ROOT/workspace/sdlc/rewrite_preflight_github_summary.py"
exit "${PIPESTATUS[0]}"
