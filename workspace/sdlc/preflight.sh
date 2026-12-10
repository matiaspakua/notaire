#!/usr/bin/env bash
#
# preflight.sh — the local gate for every pull request (#2001).
#
# WHY
# ---
# GitHub Actions does not re-run product CI on a pull request or on push to
# main. The heavy workflows run on a version tag (v* / notaire-v*) or on
# workflow_dispatch. This script is the gate that used to be those jobs.
# `mvn verify` does not invoke Spotless (unbound in backend-api/pom.xml, #705),
# so a branch can look green under Maven and still fail format here.
#
# The default run is the pull-request gate (#2493): what the pre-push hook runs. The server-backed suites
# that --full and --all add gate the release: run --all before release-please is dispatched; the
# version-tag CI repeats the heavy workflows.
#
# KEEPING IT HONEST
# -----------------
# Each check below records the release-workflow job it mirrors. If you add or
# change a gate in .github/workflows/, update the matching check here in the
# same PR. `--list` prints the mapping. CodeQL is the exception: it stays on
# GitHub (weekly Monday plus version tags) and is not replicated locally.
#
# USAGE
#   bash workspace/sdlc/preflight.sh            # the pull-request gate (pre-push hook)
#   bash workspace/sdlc/preflight.sh --fix      # auto-fix what is fixable, then verify
#   bash workspace/sdlc/preflight.sh --fast     # format/lint/compile/typecheck only
#   bash workspace/sdlc/preflight.sh --full     # + Playwright, Bruno, Docker, database V&V for the groups the branch
#                                               # touches (#2413); opt in for risky changes (auth, Flyway, REST contract)
#   bash workspace/sdlc/preflight.sh --all      # every suite group, whatever changed: the release gate (#2493)
#   bash workspace/sdlc/preflight.sh --list     # show local-check -> release-workflow mapping
#
# Exit code is non-zero if any blocking check fails.
set -uo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$REPO_ROOT"
# TESTING_APP_SEAM: suites may live in a separate checkout (notaire-testing).
export NOTAIRE_APP_ROOT="${NOTAIRE_APP_ROOT:-$REPO_ROOT}"
TESTING_ROOT="${NOTAIRE_TESTING_ROOT:-$REPO_ROOT/testing}"
if [ ! -d "$TESTING_ROOT/e2e" ] && [ -d "${HOME}/workspace/notaire-testing/e2e" ]; then
  TESTING_ROOT="${HOME}/workspace/notaire-testing"
fi
export NOTAIRE_TESTING_ROOT="$TESTING_ROOT"
# The pre-push hook exports GIT_DIR (in a linked worktree: .git/worktrees/<name>). Self-tests
# that build throwaway repositories would run git init/config against it and rewrite the shared
# .git/config (core.bare = true, fixture identity). From the root, discovery is correct (#1958).
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE GIT_PREFIX

MODE_FIX=0; MODE_FAST=0; MODE_FULL=0; MODE_ALL=0
for arg in "$@"; do
    case "$arg" in
        --fix)  MODE_FIX=1 ;;
        --fast) MODE_FAST=1 ;;
        --full) MODE_FULL=1 ;;
        --all)  MODE_FULL=1; MODE_ALL=1 ;;
        --list)
            cat <<'MAP'
Local check                     CI job                          Workflow
------------------------------  ------------------------------  --------------------
branch naming                   Branch Naming Convention Check   pr-validation.yml  (warn)
sdlc plan (openspec changes)    SDLC Plan Validation             pr-validation.yml  (BLOCKING)
product version coherence       Process Checks / CD identity      sdlc-process.yml, cd.yml (BLOCKING)
packaged app.version            Build & Compile                   ci.yml             (BLOCKING)
CU-API matrix validation        Process Checks                    sdlc-process.yml   (BLOCKING)
testing inventory validation    Process Checks / local            preflight + testing/tests (#1511)
commit messages                 Process Checks                    sdlc-process.yml   (BLOCKING)
tdd evidence                    Process Checks                    sdlc-process.yml   (BLOCKING)
sdlc exception label            Process Checks                    sdlc-process.yml   (BLOCKING; skipped here until a PR exists)
doc traceability                Process Checks                    sdlc-process.yml   (BLOCKING)
openspec archive hygiene        Process Checks                    sdlc-process.yml   (BLOCKING; #1252)
board Status/label coherence    Process Checks                    sdlc-process.yml   (BLOCKING; #1550; skips without gh auth)
Closes/Fixes multi_pr guard     Process Checks                    sdlc-process.yml   (BLOCKING; #1878)
Owner scripts bash -n           Process Checks                    sdlc-process.yml   (BLOCKING; #1878)
agent rule files                Process Checks                    sdlc-process.yml   (BLOCKING)
aisdlc gate signal (ratchet+skills) Process Checks / Main Health  sdlc-process.yml   (BLOCKING; #1958/#2159)
process script self-tests       Process Checks                    sdlc-process.yml   (BLOCKING)
repolens module gate            (local only; no CI job)           n/a                (BLOCKING when its path changed; #2298)
factory/repolens boundaries     (local only; --full)              n/a                (BLOCKING; extraction scan + copied-tree tests)
factory dashboard gate          (local only; no CI job)           n/a                (BLOCKING when its path changed; e2e with --full; #2384)
openapi breaking diff           OpenAPI commit + breaking diff   openapi-contract.yml (needs oasdiff; export freshness CI-only)
openapi accepted list           OpenAPI commit + breaking diff   openapi-contract.yml (needs oasdiff; stale entries, #1315)
spotless format                 Code Lint / Format Check         pr-validation.yml  (BLOCKING)
checkstyle                      Code Lint / Checkstyle           pr-validation.yml  (BLOCKING ratchet #566)
dependency analysis             Dependency Analysis              pr-validation.yml  (warn, CI uses || true)
spotbugs                        Code Quality / SpotBugs          ci.yml             (BLOCKING ratchet #566)
trivy filesystem scan           Security Scan                    ci.yml             (BLOCKING in CI on CRITICAL/HIGH; warn locally)
backend compile                 Build & Compile / Quick Build    ci.yml, pr-validation.yml
backend unit+integration+cov    Unit Tests, Integration Tests,   ci.yml
                                Coverage Gate (mvn verify)
backend pg-integration          Integration Tests (Testcontainers) ci.yml
frontend typecheck              TypeScript Check                 frontend-ci.yml
frontend eslint                 ESLint                           frontend-ci.yml   (BLOCKING)
frontend vitest                 Unit Tests (Vitest)              frontend-ci.yml
frontend build                  Build (Next.js)                  frontend-ci.yml
e2e typecheck                   UI E2E Tests (Playwright)        playwright-e2e.yml (fails before the stack starts)
e2e eslint                      UI E2E Tests (Playwright)        playwright-e2e.yml (fails before the stack starts)
pages typecheck/lint/vitest     Pages build, tests and links     pages-ci.yml       (BLOCKING; #1970)
pages build + link check        Pages build, tests and links     pages-ci.yml       (BLOCKING; #1970)
pages playwright + axe  (--full) Pages build, tests and links    pages-ci.yml       (needs Chromium; #1970)
architecture drift              Pages build                      pages-ci.yml       (BLOCKING; #2531)
whole architecture model valid  Pages build                      pages-ci.yml       (BLOCKING; #2531)
http integration suite (--full) (legacy cURL smoke; no CI job)   n/a
database v&v suite      (--full) Database V&V                    database-vv.yml    (needs Docker, not the stack)
playwright e2e          (--full) UI E2E Tests (Playwright)       playwright-e2e.yml
bruno api tests         (--full) API Tests (Bruno)               playwright-e2e.yml
docker build/smoke      (--full) Build Docker Image              ci.yml             (image scan not replicated locally)
codeql analysis                 Analyze (CodeQL)                 codeql.yml         (GitHub-hosted only; not replicated locally)
security gates (local)          Security Scan                    ci.yml             (BLOCKING; Semgrep + secrets + Trivy; DAST in run_pipeline.sh)
MAP
            exit 0 ;;
        -h|--help) sed -n '3,28p' "${BASH_SOURCE[0]}"; exit 0 ;;
        *) echo "unknown option: $arg (try --help)"; exit 2 ;;
    esac
done

RED=$'\033[0;31m'; GREEN=$'\033[0;32m'; YELLOW=$'\033[1;33m'; BLUE=$'\033[0;34m'; NC=$'\033[0m'
FAILED=(); WARNED=(); PASSED=(); SKIPPED=()

section() { printf '\n%s=== %s ===%s\n' "$BLUE" "$1" "$NC"; }
pass()    { PASSED+=("$1");  printf '%s✓%s %s\n' "$GREEN" "$NC" "$1"; }
warn()    { WARNED+=("$1");  printf '%s!%s %s\n' "$YELLOW" "$NC" "$1"; }
skip()    { SKIPPED+=("$1"); printf '%s-%s %s (skipped: %s)\n' "$YELLOW" "$NC" "$1" "$2"; }
fail()    { FAILED+=("$1");  printf '%s✗%s %s\n' "$RED" "$NC" "$1"; }

# run <label> <cmd...> — blocking check
run() {
    local label="$1"; shift
    local log; log="$(mktemp)"; local t0=$SECONDS
    if "$@" >"$log" 2>&1; then
        pass "$label ($((SECONDS - t0))s)"
    else
        fail "$label"
        printf '%s--- last 25 lines: %s ---%s\n' "$RED" "$label" "$NC"
        tail -25 "$log"
        printf '%s--- full log: %s ---%s\n' "$RED" "$log" "$NC"
        return 1
    fi
    rm -f "$log"
}

# run_retry <label> <cmd...> — one extra attempt, then the same failure report as run.
# Frontend Vitest under the full parallel suite has failed a single timeout and
# passed when that file was run again. One retry, then the gate still fails.
run_retry() {
    local label="$1"; shift
    local log; log="$(mktemp)"
    if "$@" >"$log" 2>&1; then
        pass "$label"
        rm -f "$log"
        return 0
    fi
    printf '%s!%s %s failed once; retrying\n' "$YELLOW" "$NC" "$label"
    if "$@" >"$log" 2>&1; then
        pass "$label (passed on retry)"
        rm -f "$log"
        return 0
    fi
    fail "$label"
    printf '%s--- last 25 lines: %s ---%s\n' "$RED" "$label" "$NC"
    tail -25 "$log"
    printf '%s--- full log: %s ---%s\n' "$RED" "$log" "$NC"
    return 1
}

# run_warn <label> <cmd...> — non-blocking (mirrors CI steps that use `|| true`)
run_warn() {
    local label="$1"; shift
    local log; log="$(mktemp)"
    if "$@" >"$log" 2>&1; then pass "$label"; else warn "$label (non-blocking in CI)"; fi
    rm -f "$log"
}

MVN_FLAGS=(--no-transfer-progress -q)

# ---------------------------------------------------------------------------
section "Repo state"
# ---------------------------------------------------------------------------
BRANCH="$(git rev-parse --abbrev-ref HEAD)"
echo "branch: $BRANCH"
# Spotless ratchets against origin/main; without it the format gate cannot run.
git fetch origin main --quiet 2>/dev/null || warn "could not fetch origin/main (offline?)"

# Suite groups the branch touches (#2413): backend, frontend, testing, pages, stack, or all.
# Changes to shared infrastructure, or no base to compare with, run everything.
if [ "$MODE_ALL" = "1" ]; then
    AFFECTED=all
else
    AFFECTED="$(python3 workspace/sdlc/preflight_affected.py --base origin/main 2>/dev/null || echo all)"
fi
echo "affected suite groups: $AFFECTED"
PREFLIGHT_MODE=default
[ "$MODE_FAST" = "1" ] && PREFLIGHT_MODE=fast
[ "$MODE_FULL" = "1" ] && PREFLIGHT_MODE=full
[ "$MODE_ALL" = "1" ] && PREFLIGHT_MODE=all
RAN_GROUPS="$AFFECTED"
CACHED_GROUPS=""
if [ "$MODE_ALL" = "0" ] && [ "$AFFECTED" != "all" ] && [ -n "$AFFECTED" ]; then
    kept=""
    for group in $AFFECTED; do
        if python3 workspace/sdlc/preflight_group_cache.py skip --group "$group" --mode "$PREFLIGHT_MODE"; then
            CACHED_GROUPS="$CACHED_GROUPS $group"
            skip "$group" "cached content hash (#2501)"
        else
            kept="$kept $group"
        fi
    done
    AFFECTED="${kept# }"
    RAN_GROUPS="$AFFECTED"
fi
touches() { [ "$AFFECTED" = "all" ] || [[ " $AFFECTED " == *" $1 "* ]]; }
not_affected() { skip "$1" "not affected by this branch; preflight.sh --all runs it"; }
# A fresh worktree has no testing/e2e/node_modules; install before any e2e binary runs (#2442).
ensure_e2e_deps() {
    if [ -d "$TESTING_ROOT/e2e" ] && [ ! -d "$TESTING_ROOT/e2e/node_modules" ]; then
        echo "installing E2E suite deps (npm ci)…"
        (cd "$TESTING_ROOT/e2e" && npm ci) >/dev/null 2>&1 || warn "npm ci failed (testing/e2e)"
    fi
}

# Mirrors: Branch Naming Convention Check (pr-validation.yml) — warn-only there too.
if [[ "$BRANCH" =~ ^(main|develop|feature/|bugfix/|hotfix/|release/|cursor/|[0-9]+/(feat|fix|docs|refactor|ci|chore|perf|test|build|revert)/) ]] \
   || [[ "$BRANCH" =~ ^(feat|fix|docs|refactor|ci|chore|perf|test|build|revert|design|add)/[0-9]+_ ]]; then
    pass "branch naming"
else
    warn "branch naming: '$BRANCH' does not match a documented pattern"
fi

# Engineering Constitution: every active OpenSpec change must carry a complete
# SDLC plan (CONSTITUTION.md §5, §6). Cheap and fails fast, so it runs first.
run "sdlc plan validation" bash workspace/sdlc/validate-sdlc-plan.sh

# The whole-architecture LikeC4 model (#2531). Drift is a file compare: no npm install.
run "architecture drift" node architecture/likec4/scripts/drift-check.mjs
run "architecture drift tests" node --test architecture/likec4/scripts/drift-check.test.mjs

run "product version coherence" python3 workspace/sdlc/check-product-version-coherence.py

# CU ↔ API matrix must track English adapter.in.web controllers (#1064, CU76).
# Also exercised by process-script self-tests under workspace/tests/.
run "CU-API matrix validation" python3 workspace/sdlc/validate-cu-api-matrix.py

# Living testing inventory + TS-nnnn Playwright naming (#1511, CU76).
if [ -d "$TESTING_ROOT/e2e/tests" ]; then
    run "testing inventory validation" env NOTAIRE_TESTING_ROOT="$TESTING_ROOT" python3 workspace/sdlc/validate-testing-inventory.py
else
    skip "testing inventory validation" "NOTAIRE_TESTING_ROOT has no e2e/tests (suites live in notaire-testing)"
fi

# Process checks over the branch (sdlc-process.yml). Labels come from the open
# PR, if there is one: the sdlc-exception label is a human decision.
PR_LABELS="$(gh pr view --json labels -q '[.labels[].name] | join(",")' 2>/dev/null || true)"
export PR_LABELS
run "commit messages" python3 framework/ai-sdlc/bin/aisdlc --profile .aisdlc/aisdlc.toml commits --base origin/main
run "doc traceability" python3 workspace/sdlc/check-doc-traceability.py origin/main
run "openspec archive hygiene" python3 workspace/sdlc/check-openspec-archive-hygiene.py origin/main
# Board Status ↔ issue state ↔ labels (#1550). Skips clearly without gh auth.
run "board Status/label coherence" \
    python3 workspace/sdlc/check-board-status-label-coherence.py --scope pr
run "Closes/Fixes multi_pr guard" \
    python3 workspace/sdlc/check-closes-refs-guard.py --base-sha origin/main
# One open PR may edit CHANGELOG [Unreleased] (FLEET-LESSONS / #1693).
if gh pr view >/dev/null 2>&1; then
    run "CHANGELOG Unreleased fence" \
        python3 workspace/sdlc/check-changelog-unreleased-fence.py
else
    skip "CHANGELOG Unreleased fence" "no open PR for this tip"
fi
run "Owner scripts bash -n" bash -c \
    'for s in workspace/sdlc/owner/*.sh; do [ -f "$s" ] || continue; bash -n "$s"; done'
run "tdd evidence" python3 framework/ai-sdlc/bin/aisdlc --profile .aisdlc/aisdlc.toml tdd --base origin/main --labels "$PR_LABELS"
if gh pr view >/dev/null 2>&1; then
    run "sdlc exception label" bash workspace/sdlc/check-sdlc-exception.sh origin/main
else
    skip "sdlc exception label" "no PR yet — re-run after the PR exists; GitHub will not run this on the pull request"
fi
run "agent rule files" bash workspace/sdlc/check-agent-rules.sh
# AI SDLC framework (#1958/#2159): same ratchet + skills work as before, but via
# `gate signal` so record_stage appends to the evidence ledger (report/HTML/improve).
# Do not add this stage under pre-push — preflight is already that stage's command.
run "aisdlc gate signal (ratchet+skills → evidence)" \
    python3 framework/ai-sdlc/bin/aisdlc --profile .aisdlc/aisdlc.toml gate signal --base origin/main
if touches kit; then
    run "kit self-tests" bash -c \
        "python3 -m unittest discover -s local-ai/sdlc/tests \
         && python3 -m unittest discover -s framework/ai-sdlc/tests"
else
    not_affected "kit self-tests"
fi
# One process per test file, in parallel (#2502): same discover semantics, a fraction of the wall time.
run "process script self-tests" bash -c \
    "python3 workspace/sdlc/run_self_tests.py workspace/tests contracts/tests security/tests infra/tests \
         testing/tests docs/tests backend-api/tools/tests \
     && python3 -m unittest workspace.sdlc.test_milestone_policy"

# repolens module gate (#2298): lint, tests with its coverage floor, wheel build and smoke search, when the
# branch touches it. Its stack (numpy, scipy, tree-sitter, fastembed, mcp) is heavier than the stdlib-only
# kit, so a host without it skips with the reason (install: bash framework/repolens/bin/repolens
# setup --install, plus pytest/pytest-cov/ruff) instead of failing for an unrelated change.
if git diff --name-only origin/main...HEAD -- framework/repolens repolens.toml | grep -q .; then
    if python3 -c "import numpy, scipy, tree_sitter_language_pack, mcp, fastapi, pytest, pytest_cov, ruff" \
        >/dev/null 2>&1; then
        run "repolens module gate" bash framework/repolens/verify.sh
    else
        skip "repolens module gate" "dependencies missing on this host (see the comment above)"
    fi
fi

# factory dashboard gate (#2384): typecheck, server tests and build when the branch touches it; --full adds the
# Playwright + axe run against a seeded kit. Node tooling is optional for the rest of the repository, so a host
# without pnpm skips with the reason.
if git diff --name-only origin/main...HEAD -- framework/ai-sdlc/factory-dashboard | grep -q .; then
    if command -v pnpm >/dev/null 2>&1; then
        if [ "$MODE_FULL" = "1" ]; then
            run "factory dashboard gate" bash framework/ai-sdlc/factory-dashboard/verify.sh --e2e
        else
            run "factory dashboard gate" bash framework/ai-sdlc/factory-dashboard/verify.sh
        fi
    else
        skip "factory dashboard gate" "pnpm is not installed on this host"
    fi
fi

if [ "$MODE_FULL" = "1" ] && touches boundaries; then
    run "factory/repolens extraction boundaries" \
        python3 workspace/sdlc/check-factory-boundaries.py
elif [ "$MODE_FULL" = "1" ]; then
    not_affected "factory/repolens extraction boundaries"
fi

# Security case catalog (CU78, #1500). The same command is a phase of
# run_pipeline.sh, which then runs the DAST baseline against the stack.
# Skip the duplicate when that phase already passed in this process.
if [ "${NOTAIRE_SECURITY_GATES_DONE:-0}" = "1" ]; then
    skip "security gates (local)" "already run by run_pipeline.sh"
else
    run "security gates (local)" python3 security/run_gates.py --profile local --skip-dast
fi

# Mirrors: OpenAPI commit + breaking diff (openapi-contract.yml), breaking half.
# Same oasdiff rule and the same Owner-accepted entries as CI: the checker
# assembles this branch's own files in backend-api/openapi/accepted-breaking-changes.d
# (#1315) into the ignore list and fails on stale entries; files unchanged on
# origin/main belong to merged pull requests and are never ignored (--fix deletes
# them). The export-freshness half needs a springdoc export and runs in CI only.
OPENAPI_SPEC="backend-api/openapi/openapi.yaml"
if ! command -v oasdiff >/dev/null 2>&1; then
    skip "openapi breaking diff" "oasdiff not installed — install it; GitHub will not run this on the pull request"
elif ! git cat-file -e "origin/main:$OPENAPI_SPEC" 2>/dev/null; then
    skip "openapi breaking diff" "no $OPENAPI_SPEC on origin/main yet"
else
    OPENAPI_BASE="$(mktemp)"
    OPENAPI_IGNORE="$(mktemp)"
    OPENAPI_PRUNE=()
    [ "$MODE_FIX" = "1" ] && OPENAPI_PRUNE=(--prune)
    git show "origin/main:$OPENAPI_SPEC" > "$OPENAPI_BASE"
    # Mirrors: "Accepted breaking changes: assemble and check" (openapi-contract.yml).
    # ${arr[@]+…}: empty OPENAPI_PRUNE under `set -u` otherwise aborts the script.
    run "openapi accepted breaking changes (accepted-breaking-changes.d)" \
        python3 workspace/sdlc/check-accepted-breaking-changes.py "$OPENAPI_BASE" "$OPENAPI_SPEC" \
        --base-ref origin/main --write-ignore "$OPENAPI_IGNORE" ${OPENAPI_PRUNE[@]+"${OPENAPI_PRUNE[@]}"}
    run "openapi breaking diff" oasdiff breaking "$OPENAPI_BASE" "$OPENAPI_SPEC" \
        --fail-on ERR --err-ignore "$OPENAPI_IGNORE"
    rm -f "$OPENAPI_BASE" "$OPENAPI_IGNORE"
fi

# ---------------------------------------------------------------------------
section "Format & lint (BLOCKING in CI: 'Code Lint')"
# ---------------------------------------------------------------------------
# Spotless resolves the repo via JGit, which cannot read a git worktree's `.git`
# file. Use the plugin where it works, the equivalent fallback where it doesn't.
GIT_DIR_PATH="$(git rev-parse --git-dir)"
SPOTLESS_NATIVE=1
[ -f "$REPO_ROOT/.git" ] && SPOTLESS_NATIVE=0   # .git is a file => worktree

if ! touches backend; then
    not_affected "spotless / checkstyle"
else
if [ "$MODE_FIX" = "1" ]; then
    if [ "$SPOTLESS_NATIVE" = "1" ]; then
        run_warn "spotless:apply" mvn spotless:apply -pl backend-api "${MVN_FLAGS[@]}"
    else
        run_warn "spotless:apply (fallback: git worktree)" bash backend-api/tools/spotless-fallback.sh apply
    fi
fi

if [ "$SPOTLESS_NATIVE" = "1" ]; then
    run "spotless format check" mvn spotless:check -pl backend-api "${MVN_FLAGS[@]}"
else
    run "spotless format check (fallback: git worktree)" bash backend-api/tools/spotless-fallback.sh check
fi

run_warn "checkstyle" mvn checkstyle:check -pl backend-api "${MVN_FLAGS[@]}"
fi

# ---------------------------------------------------------------------------
section "Report-only checks (mirror ci.yml/pr-validation.yml advisory jobs)"
# ---------------------------------------------------------------------------
if ! touches backend && ! touches frontend; then
    not_affected "dependency analysis / spotbugs / trivy fs"
elif [ "$MODE_FAST" = "0" ]; then
    run_warn "dependency analysis" mvn dependency:analyze -pl backend-api -am "${MVN_FLAGS[@]}"
    run_warn "spotbugs" mvn compile com.github.spotbugs:spotbugs-maven-plugin:spotbugs -pl backend-api -am -DskipSpotBugs=false "${MVN_FLAGS[@]}"
    if command -v trivy >/dev/null 2>&1; then
        run_warn "trivy filesystem scan" trivy fs . --severity CRITICAL,HIGH --exit-code 1 --ignore-unfixed --quiet
    else
        skip "trivy filesystem scan" "trivy not installed — install it; GitHub will not run this on the pull request"
    fi
    skip "codeql analysis" "GitHub-hosted CodeQL runs weekly and on version tags, not on pull requests"
else
    skip "dependency analysis / spotbugs / trivy fs / codeql" "--fast"
fi

# ---------------------------------------------------------------------------
section "Backend"
# ---------------------------------------------------------------------------
if ! touches backend; then
    not_affected "backend compile / verify / pg-integration"
else
run "backend compile" mvn clean compile -DskipTests "${MVN_FLAGS[@]}"

run "packaged app.version" python3 workspace/sdlc/check-product-version-coherence.py \
    --packaged backend-api/target/classes/application.properties

if [ "$MODE_FAST" = "0" ]; then
    # `mvn verify` covers Unit Tests + Integration Tests (H2) + Coverage Gate.
    # Drop Compose/stack datasource overrides: if SPRING_DATASOURCE_URL points at
    # Postgres while tests use the PostgreSQL driver name, H2 profiles explode with
    # "Driver org.postgresql.Driver claims to not accept jdbcUrl, jdbc:h2:…" (#2023).
    run "backend verify (tests + coverage gate)" \
        env -u SPRING_DATASOURCE_URL -u SPRING_DATASOURCE_USERNAME -u SPRING_DATASOURCE_PASSWORD \
            -u SPRING_DATASOURCE_DRIVER_CLASS_NAME \
            mvn verify -pl backend-api -am "${MVN_FLAGS[@]}"

    # Testcontainers-backed; needs a working Docker daemon.
    if docker info >/dev/null 2>&1; then
        run "backend pg-integration tests" \
            env -u SPRING_DATASOURCE_URL -u SPRING_DATASOURCE_USERNAME -u SPRING_DATASOURCE_PASSWORD \
                -u SPRING_DATASOURCE_DRIVER_CLASS_NAME \
                mvn test -pl backend-api -am -Ppg-integration "${MVN_FLAGS[@]}"
    else
        skip "backend pg-integration tests" "docker not running — start Docker; GitHub will not run this on the pull request"
    fi
else
    skip "backend tests" "--fast"
fi
fi

# ---------------------------------------------------------------------------
section "Frontend"
# ---------------------------------------------------------------------------
if ! touches frontend; then
    not_affected "frontend typecheck / eslint / vitest / build"
else
if [ ! -d frontend/node_modules ]; then
    echo "installing frontend deps (npm ci)…"
    (cd frontend && npm ci) >/dev/null 2>&1 || warn "npm ci failed"
fi

# Call the local binaries directly rather than `npm run …`: a shell proxy on this
# machine can rewrite npm scripts and widen ESLint's scope, which would make the
# local result diverge from CI's.
run "frontend typecheck" bash -c "cd frontend && ./node_modules/.bin/tsc --noEmit"

if [ "$MODE_FIX" = "1" ]; then
    run_warn "eslint --fix" bash -c "cd frontend && ./node_modules/.bin/eslint src --fix"
fi
run "frontend eslint" bash -c "cd frontend && ./node_modules/.bin/eslint src --max-warnings=0"

if [ "$MODE_FAST" = "0" ]; then
    run_retry "frontend vitest" bash -c "cd frontend && ./node_modules/.bin/vitest run"
    run "frontend build" bash -c "cd frontend && ./node_modules/.bin/next build"
else
    skip "frontend tests + build" "--fast"
fi
fi

# ---------------------------------------------------------------------------
section "E2E suite (testing/e2e)"
# ---------------------------------------------------------------------------
if [ ! -d "$TESTING_ROOT/e2e" ]; then
    skip "e2e typecheck / eslint" "NOTAIRE_TESTING_ROOT has no e2e/ (pin notaire-testing locally)"
elif ! touches testing; then
    not_affected "e2e typecheck / eslint"
else
ensure_e2e_deps
run "e2e typecheck" bash -c "cd \"$TESTING_ROOT/e2e\" && ./node_modules/.bin/tsc --noEmit"
run "e2e eslint" bash -c "cd \"$TESTING_ROOT/e2e\" && ./node_modules/.bin/eslint . --max-warnings=0"
fi

# ---------------------------------------------------------------------------
section "GitHub Pages app (github-page)"
# ---------------------------------------------------------------------------
# Mirrors pages-ci.yml (#1970). Local binaries, like the frontend section above.
if ! touches pages; then
    not_affected "pages typecheck / eslint / vitest / build / playwright"
else
if [ ! -d github-page/node_modules ]; then
    echo "installing github-page deps (npm ci)…"
    (cd github-page && npm ci) >/dev/null 2>&1 || warn "npm ci failed (github-page)"
fi
# The demo build compiles the product frontend, so it needs frontend deps even when the frontend group is skipped.
if [ ! -d frontend/node_modules ]; then
    echo "installing frontend deps for the pages demo (npm ci)…"
    (cd frontend && npm ci) >/dev/null 2>&1 || warn "npm ci failed (frontend, for the pages demo)"
fi
# The architecture model (#2483, ADR-033) feeds lib/architecture-model.json and the /architecture-model/ site.
if [ ! -d docs/200-architecture/210-architecture-model/node_modules ]; then
    echo "installing the LikeC4 architecture model (npm ci)…"
    (cd docs/200-architecture/210-architecture-model && npm ci) >/dev/null 2>&1 || warn "npm ci failed (architecture model)"
fi
run "architecture model generated" bash -c "cd docs/200-architecture/210-architecture-model && node --test scripts/mermaid.test.mjs && npm run check"
# The whole-architecture site (#2531) is published under /architecture/.
if [ ! -d architecture/likec4/node_modules ]; then
    echo "installing the whole-architecture LikeC4 model (npm ci)…"
    (cd architecture/likec4 && npm ci) >/dev/null 2>&1 || warn "npm ci failed (architecture/likec4)"
fi
run "whole architecture model valid" bash -c "cd architecture/likec4 && npm run validate"
run "pages typecheck" bash -c "cd github-page && ./node_modules/.bin/tsc --noEmit"
run "pages eslint" bash -c "cd github-page && ./node_modules/.bin/eslint ."
if [ "$MODE_FAST" = "0" ]; then
    run "pages vitest" bash -c "cd github-page && ./node_modules/.bin/vitest run"
    # Match pages-ci.yml (#1985): the export links to /notaire/demo/, so the demo
    # must be built into out/ before check-links runs; the same for /notaire/architecture-model/ (#2483).
    # npm run build (not bare next build) so prebuild refreshes releases.json (#2270).
    run "pages build + link check" bash -c "cd github-page && npm run build && npm run build:demo && npm run build:model && npm run build:architecture && node scripts/check-links.mjs out"
    if [ "$MODE_FULL" = "1" ]; then
        run "pages playwright + axe" bash -c "cd github-page && ./node_modules/.bin/playwright test"
    else
        skip "pages playwright + axe" "not --full; runs with --all before a release"
    fi
else
    skip "pages vitest / build / links" "--fast"
fi
fi

# ---------------------------------------------------------------------------
section "Server-backed suites"
# ---------------------------------------------------------------------------
STACK_READY=0
if [ "$MODE_FULL" = "1" ] && ! touches stack; then
    not_affected "http integration / playwright e2e / bruno api / database v&v / docker build"
elif [ "$MODE_FULL" = "1" ]; then
    # One stack-backed run at a time: the lock belongs to this preflight run ($$) (#2414).
    STACK_READY=1
    if bash workspace/sdlc/stack_lock.sh acquire "$$"; then
        trap 'bash workspace/sdlc/stack_lock.sh release "$$" >/dev/null 2>&1' EXIT
    else
        fail "server-backed suites: the shared Docker stack is busy (holder above); retry when it is free"
        STACK_READY=0
    fi
    # A linked worktree has no .env (git-ignored); compose needs it, so borrow the main checkout's.
    if [ "$STACK_READY" = "1" ] && [ ! -f "$REPO_ROOT/.env" ]; then
        MAIN_ROOT="$(dirname "$(git rev-parse --path-format=absolute --git-common-dir)")"
        if [ -f "$MAIN_ROOT/.env" ]; then
            cp "$MAIN_ROOT/.env" "$REPO_ROOT/.env"
            echo "server-backed suites: copied .env from $MAIN_ROOT"
        else
            fail "server-backed suites: no .env here or in $MAIN_ROOT; create one from .env.example"
            STACK_READY=0
        fi
    fi
fi
if [ "$MODE_FULL" = "1" ] && touches stack && [ "$STACK_READY" = "1" ]; then
    # A full run that reaches this point has already paid for Maven, Vitest and
    # the Pages build. Failing here because nothing is listening throws that
    # work away (registration-draft, 2026-11-18; #2374, 2026-11-20). Start the
    # stack once, then judge reachability.
    if ! curl -sf http://localhost:8080/actuator/health >/dev/null 2>&1 \
       || ! curl -sf -o /dev/null http://localhost:3000 2>/dev/null; then
        # Playwright suite runs as a single admin user and exceeds 2000 req/min (#2389).
        if [ -z "${NOTAIRE_API_RATE_LIMIT_MAX:-}" ]; then
            export NOTAIRE_API_RATE_LIMIT_MAX=20000
        fi
        echo "server-backed suites: stack is down; starting it once (workspace/stack/start.sh --no-admin)"
        stack_log="$(mktemp)"
        bash workspace/stack/start.sh --no-admin >"$stack_log" 2>&1 || true
        echo "stack start log: $stack_log"
    fi
    if curl -sf http://localhost:8080/actuator/health >/dev/null 2>&1 \
       && curl -sf -o /dev/null http://localhost:3000 2>/dev/null; then
        run "http integration suite" bash -c "cd \"$TESTING_ROOT/integration/http\" && bash test-all-endpoints-v2.sh"
        ensure_e2e_deps
        # Cursor (and some sandboxes) set PLAYWRIGHT_BROWSERS_PATH to an empty
        # cache dir; Chromium then fails to launch even when the user cache has
        # browsers. Drop an unusable override so Playwright uses its default.
        run "playwright e2e" bash -c '
            if [ -n "${PLAYWRIGHT_BROWSERS_PATH:-}" ]; then
                if ! find "$PLAYWRIGHT_BROWSERS_PATH" -type f -name chrome-headless-shell 2>/dev/null | grep -q .; then
                    unset PLAYWRIGHT_BROWSERS_PATH
                fi
            fi
            cd "$NOTAIRE_TESTING_ROOT/e2e" && ./node_modules/.bin/playwright test
        '

        # Mirrors playwright-e2e.yml's "API Tests (Bruno)" job: fetch a JWT up
        # front (the collection sends it on every request; folders run
        # alphabetically so it can't be captured mid-run) and run the real
        # Bruno collection, not the legacy testing/integration/http suite above.
        BRUNO_TOKEN="$(curl -sf -X POST http://localhost:8080/api/v1/users/login \
            -H 'Content-Type: application/json' \
            -d '{"name":"admin","password":"admin"}' | tr -d '\n' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')"
        if [ -n "$BRUNO_TOKEN" ]; then
            run "bruno api tests" bash -c "cd backend-api/api-test && npx @usebruno/cli run --env Development --env-var token=$BRUNO_TOKEN"
        else
            fail "bruno api tests: could not obtain JWT token from login endpoint"
        fi
    else
        fail "server-backed suites: stack not reachable (need backend :8080 + frontend :3000 — run 'bash workspace/stack/start.sh')"
    fi

    if docker info >/dev/null 2>&1; then
        # MIGRATIONS_DIR: the suite's default (<testing>/../backend-api) holds only when testing/ sits inside this repository,
        # as in database-vv.yml; a sibling checkout of notaire-testing needs this repository's migrations named (#2523).
        run "database v&v suite" env MIGRATIONS_DIR="$REPO_ROOT/backend-api/src/main/resources/db/migration" \
            bash -c '"$NOTAIRE_TESTING_ROOT/scripts/run.sh" database'  # run.sh database
    else
        fail "database v&v suite: docker not running — start Docker; GitHub will not run this on the pull request"
    fi

    if docker info >/dev/null 2>&1; then
        run "docker compose build" docker compose build --no-cache
        # Server-backed suites above need workspace/stack/start.sh (same container
        # names as compose). Tear that stack down before smoke or `up -d` conflicts.
        # Always run `docker compose down`, even when `up` fails (#2414).
        run "docker compose smoke test" bash -c \
            'docker compose down --remove-orphans 2>/dev/null || true
             for c in notary-postgres notary-backend notary-pgadmin notaire-frontend; do
               docker rm -f "$c" 2>/dev/null || true
             done
             _smoke_rc=0
             docker compose up -d && sleep 10 && docker compose ps || _smoke_rc=$?
             docker compose down
             exit $_smoke_rc'
    else
        fail "docker build/smoke test: docker not running — start Docker; GitHub will not run this on the pull request"
    fi
elif [ "$MODE_FULL" = "0" ]; then
    skip "playwright e2e / bruno api / docker build" "not --full; runs with --all before a release"
fi

# ---------------------------------------------------------------------------
printf '\n%s================ PREFLIGHT SUMMARY ================%s\n' "$BLUE" "$NC"
printf '%spassed:%s  %d\n' "$GREEN" "$NC" "${#PASSED[@]}"
[ "${#WARNED[@]}"  -gt 0 ] && { printf '%swarn:%s    %d\n' "$YELLOW" "$NC" "${#WARNED[@]}"; printf '  ! %s\n' "${WARNED[@]}"; }
[ "${#SKIPPED[@]}" -gt 0 ] && { printf '%sskipped:%s %d\n' "$YELLOW" "$NC" "${#SKIPPED[@]}"; printf '  - %s\n' "${SKIPPED[@]}"; }

if [ "${#FAILED[@]}" -gt 0 ]; then
    printf '%sfailed:%s  %d\n' "$RED" "$NC" "${#FAILED[@]}"
    printf '  ✗ %s\n' "${FAILED[@]}"
    printf '\n%sPREFLIGHT FAILED — these fail the local pull-request gate.%s\n' "$RED" "$NC"
    printf 'Try: bash workspace/sdlc/preflight.sh --fix\n'
    exit 1
fi

printf '\n%sPREFLIGHT PASSED%s\n' "$GREEN" "$NC"
if [ "$MODE_FAST" = "1" ]; then
    printf '%sNote:%s --fast checks format, lint, compile and typecheck only; run bash workspace/sdlc/preflight.sh before a pull request.\n' "$YELLOW" "$NC"
elif [ "$MODE_FIX" = "0" ]; then
    # Record the pass so the pre-push hook does not repeat it (#2493); only a clean tree is what gets pushed.
    PASS_MODE=pr; [ "$MODE_FULL" = "1" ] && PASS_MODE=full; [ "$MODE_ALL" = "1" ] && PASS_MODE=all
    python3 workspace/sdlc/preflight_group_cache.py record --mode "$PREFLIGHT_MODE" --groups "$RAN_GROUPS" || true
    if [ -z "$(git status --porcelain --untracked-files=no 2>/dev/null)" ]; then
        PASS_DIR="$(git rev-parse --path-format=absolute --git-common-dir)/preflight-pass"
        mkdir -p "$PASS_DIR" && touch "$PASS_DIR/$(git rev-parse HEAD).$PASS_MODE"
    fi
    printf 'The pull-request gate passed (mode %s).\n' "$PASS_MODE"
    [ "$MODE_ALL" = "0" ] && printf 'before a release: bash workspace/sdlc/preflight.sh --all\n'
fi
exit 0
