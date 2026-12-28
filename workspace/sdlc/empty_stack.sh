#!/usr/bin/env bash
# Empty the development stack for a gate that needs a fresh database (#2612).
# The only erase is start.sh --reset. A refusal stops the caller.
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$REPO_ROOT"

LOCK_PID="$$"
LOCK_KIND=""
release_lock() {
    if [ "$LOCK_KIND" = "git" ]; then
        bash "$REPO_ROOT/workspace/sdlc/stack_lock.sh" release "$LOCK_PID" >/dev/null 2>&1 || true
    elif [ "$LOCK_KIND" = "dir" ]; then
        rm -rf "${TMPDIR:-/tmp}/notaire-empty-stack.lock"
    fi
}
trap 'rc=$?; release_lock; exit $rc' EXIT

if git rev-parse --path-format=absolute --git-common-dir >/dev/null 2>&1; then
    bash "$REPO_ROOT/workspace/sdlc/stack_lock.sh" acquire "$LOCK_PID"
    LOCK_KIND=git
else
    LOCK_DIR="${TMPDIR:-/tmp}/notaire-empty-stack.lock"
    mkdir "$LOCK_DIR"
    LOCK_KIND=dir
fi

if [ ! -f "$REPO_ROOT/.env" ]; then
    common="$(git rev-parse --path-format=absolute --git-common-dir 2>/dev/null || true)"
    if [ -n "$common" ]; then
        main_root="$(dirname "$common")"
        if [ -f "$main_root/.env" ]; then
            cp "$main_root/.env" "$REPO_ROOT/.env"
        fi
    fi
fi

# The kit smoke test leaves the folder project's volume unlabelled. Create it
# labelled when it is missing; never touch one that already exists.
# shellcheck disable=SC1091
. "$REPO_ROOT/workspace/stack/installation.sh"
folder_project="$(installation_project_name "$REPO_ROOT")"
if docker info >/dev/null 2>&1; then
    if ! docker volume inspect "${folder_project}_postgres_data" >/dev/null 2>&1; then
        installation_create_volume "$folder_project"
    fi
fi

if [ -z "${AISDLC_API_RATE_LIMIT_MAX:-}" ]; then
    export AISDLC_API_RATE_LIMIT_MAX=20000
fi
if [ -n "${AISDLC_RATE_LIMIT_VAR:-}" ]; then
    export "${AISDLC_RATE_LIMIT_VAR}=$AISDLC_API_RATE_LIMIT_MAX"
elif [ -z "${NOTAIRE_API_RATE_LIMIT_MAX:-}" ]; then
    export NOTAIRE_API_RATE_LIMIT_MAX="$AISDLC_API_RATE_LIMIT_MAX"
fi

bash "$REPO_ROOT/workspace/stack/start.sh" --reset "$@"
