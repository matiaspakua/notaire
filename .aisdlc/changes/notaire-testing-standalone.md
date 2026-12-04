# Make notaire-testing standalone, documented, verified, and agent-ready

Issue: #NT-6 (factory intent NT-6; there is no GitHub issue for it, see Open questions)

## Why

NT-2's assessment (`notaire/docs/300-development/REPO-SPLIT-ASSESSMENT.md`) gives notaire-testing to NT-6.
The broken-path checker it names is `notaire/workspace/sdlc/check-broken-paths.py`. Everything below was
measured at the base commits: notaire `f867dde6dccb` and notaire-testing `9ee236dbc851`.

- **39 checker findings in notaire-testing, all `missing`.** Run from notaire:
  `python3 workspace/sdlc/check-broken-paths.py --repo notaire-testing=../notaire-testing | grep '^notaire-testing/'`.
  - **35 in `.github/workflows/`** (`e2e.yml` 34, `database-vv.yml` 2, minus the overlap below). The reusable
    workflows check notaire out at the workspace root and this repository at `testing/`. They then name
    both trees with hardcoded monorepo paths: `working-directory: frontend` and `testing/e2e`,
    `path: testing`, `backend-api/target/`, `frontend/.next/`, `testing/e2e/blob-report/`, and
    `bash testing/scripts/run.sh`, `python3 testing/tools/generate_e2e_coverage_report.py`.
    - `database-vv.yml` already exports `NOTAIRE_APP_ROOT` and `NOTAIRE_TESTING_ROOT`, but does not use them
      in its own call.
    - Three findings are `path -> |`. This is a checker bug: a YAML block-scalar indicator is read as a
      path (B1).
  - `MODULE.md:5` and `docs/OPERATION.md:53`: `bash workspace/sdlc/preflight.sh`, a notaire path.
  - `docs/DEFINITION.md:5,31`: relative links `../../docs/300-development/303-testing/{TEST-PLAN,E2E-TEST-MAPPING}.md`
    into notaire's tree.
- **Stale monorepo paths the checker cannot see.** They sit in fenced code, comments or `.sh`/`.py`/`.ts` files.
  NT-3 (in flight, not on this base) teaches the checker fenced `cd`/`bash` calls, and then these would
  appear as findings.
  - `docs/OPERATION.md:9-22,63-64`, `e2e/README.md:8` and `e2e-swing/README.md:27`: `testing/scripts/run.sh`,
    `cd testing/e2e`, `testing/database/...`.
  - `MODULE.md:9` names `testing/scripts/run.sh` as the contract.
  - `scripts/run.sh:5-19` (usage text), `integration/e2e-login-and-stack.sh:71`, `e2e-swing/*.sh` and the
    `Run with: python3 testing/tests/…` headers of three test files.
  - `docs/DEFINITION.md:14-16,38`: the ownership table says `testing/integration|database|e2e`. It says
    `test_e2e_reliability.py` lives "in the application repository", but it lives here (`tests/`).
  - `docs/DEFINITION.md` "Coupling with the application" still says "Today / After a split".
  - `e2e/tests/TS-0001…:18`, `TS-0100…:19` and `TS-0044…:9` cite notaire files (`docs/300-development/…`,
    `frontend/src/lib/api-client.ts`) as if they were in this repository.
- **The seams are not honoured everywhere (bugs).**
  - B2: `database/run.sh:12` defaults `MIGRATIONS_DIR` to `$TESTING_DIR/../backend-api/src/main/resources/db/migration`
    and ignores `NOTAIRE_APP_ROOT`. A standalone clone next to a notaire checkout, run with
    `NOTAIRE_APP_ROOT=../notaire`, fails at `cd "$MIGRATIONS_DIR"` with an obscure error. It only works
    when the clone sits at `notaire/testing/`.
  - B3: `.env.example:12` sets `MIGRATIONS_DIR=../backend-api/...`, the same monorepo assumption.
  - B4: `scripts/generate-coverage-report.sh` reads `backend-api/…`, `frontend/…` and `testing/e2e` relative
    to the caller's working directory, and names this repository as `testing/`.
  - B5: the adopter rule ("`NOTAIRE_APP_ROOT`, else a parent holding `docker-compose.yml`") has two copies,
    `verify.sh:7-15` (bash) and `tests/_layout.py` (Python). Neither one rejects a `NOTAIRE_APP_ROOT` that
    is not a directory. `verify.sh` then exports `NOTAIRE_APP_ROOT=$TESTING` in standalone mode, which
    claims that this repository is the application.
- **`verify.sh` does not verify the whole product.**
  - It runs 3 of the 5 `tests/test_*.py` files. It passes standalone: 56 tests, 4 skipped, 0.21 s without
    `e2e/node_modules` and 1.60 s with it.
  - `tests/test_playwright_projects_nonempty.py` (3 tests, the repository's own Playwright config guard)
    never runs.
  - `tests/test_testing_inventory.py` (229 lines, 11 tests) fails standalone (5 failures, 4 errors). It
    still fails with `NOTAIRE_APP_ROOT=../notaire` (2 failures). It tests notaire's
    `workspace/sdlc/{generate,validate}-testing-inventory.py`, `CONSTITUTION.md` and `TEST-PLAN.md`, so
    nothing in it belongs to this repository. Nothing runs it, because notaire's preflight discovers
    `testing/tests`, which no longer exists.
  - The 4 standalone skips in `tests/test_testing_standalone.py` (`test_frontend_is_free_of_playwright`,
    `test_preflight_runs_the_suite_from_testing_e2e`, `test_project_testing_guide_links_to_testing` and
    `test_preflight_carries_the_same_gate`) assert facts about notaire's `preflight.sh`, `frontend/` and docs.
    notaire's own `workspace/tests/test_preflight_e2e_deps.py`, `test_testing_roots_seam.py` and
    `test_testing_workflow_pin.py` own those facts.
- **Docs.**
  - `README.md` and `docs/QA-FLEET-CONTRACT.md` mention the pin but never describe the four repositories,
    the standalone checkout or what stays in notaire.
  - `README.md` says the release pin is `testing-v1.0.0`, and `COMPATIBILITY.md` lists only that tag. But
    tag `testing-v1.0.1` (`99a91245caef`) exists, and it is the SHA notaire's callers pin
    (`playwright-e2e.yml:35`, `database-vv.yml:21`).
  - There is no `AGENTS.md`.
  - There is no markdownlint config. All 11 Markdown files pass under notaire's
    `.markdownlint-cli2.jsonc`, but nothing runs that check here.

## What changes

All of it is in **notaire-testing**, except the one checker fix in notaire (item 8).

1. **One adopter resolver per language.** These must agree.
   - New `scripts/layout.sh`, sourced by `verify.sh`, `scripts/run.sh`, `database/run.sh` and
     `scripts/generate-coverage-report.sh`.
   - `tests/_layout.py`.
   - The order is:
     1. `NOTAIRE_APP_ROOT`, which must be an existing directory, or the script exits 2 with a message.
     2. Otherwise the parent directory when it holds `docker-compose.yml` or `docker-compose.prod.yml`.
     3. Otherwise standalone: `NOTAIRE_APP_ROOT` stays unset, and is never set to this repository.
   - `NOTAIRE_TESTING_ROOT` defaults to this checkout.
   - `verify.sh` drops its inline copy of the rule (B5).
2. **Migrations through the seam (B2, B3).**
   - `database/run.sh` defaults `MIGRATIONS_DIR` to `$NOTAIRE_APP_ROOT/backend-api/src/main/resources/db/migration`.
   - With neither variable set, or with a directory that does not exist, it exits 2 and names both
     variables. It no longer fails inside `cd`.
   - A relative `MIGRATIONS_DIR` still resolves from this repository's root, as documented.
   - `.env.example` comments the variable out and documents the default.
3. **Coverage script through the seam (B4).** `scripts/generate-coverage-report.sh` reads product outputs
   under `$NOTAIRE_APP_ROOT`, which defaults to the working directory so that callers who run it from
   notaire's root keep working. It reads the E2E suite under `$NOTAIRE_TESTING_ROOT/e2e`, not under
   `testing/e2e`.
4. **Reusable workflows through the seam.**
   - `e2e.yml` and `database-vv.yml` declare, once at workflow level,
     `NOTAIRE_APP_ROOT: ${{ github.workspace }}` and `NOTAIRE_TESTING_ROOT: ${{ github.workspace }}/testing`.
   - Every `working-directory`, checkout/upload/download `path`, `cache-dependency-path`, `bash`/`python3`
     call and `cd` in `run:` that names the application or this repository uses
     `${{ env.NOTAIRE_APP_ROOT }}/…` / `${{ env.NOTAIRE_TESTING_ROOT }}/…` (or `"$NOTAIRE_…"` inside `run:`).
   - These stay unchanged: job names, artifact names, inputs and outputs. That includes the required
     checks `UI E2E Tests (Playwright)`, `API Tests (Bruno)` and `Database V&V`.
   - The `paths-filter` globs, which match the caller's changed files, also stay as they are.
5. **`verify.sh` verifies the whole product, faster.**
   - It runs every `tests/test_*.py` in one `python3 -m unittest` process, except the two mode-dependent
     files below. Each of those has a printed skip line when its mode is absent, never a silent pass.
   - In adopter mode (a resolved `NOTAIRE_APP_ROOT`) it also runs the new `tests/test_adopter_paths.py`,
     which runs notaire's broken-path checker on this repository (scenario 1).
   - When `e2e/node_modules` is present it also runs `test_playwright_projects_nonempty.py`, and type-checks
     and lints with caches under `e2e/node_modules/.cache/` (`tsc --incremental --tsBuildInfoFile …`,
     `eslint --cache --cache-location …`). Both caches sit under an ignored directory, so `.gitignore`
     does not change.
   - `test_playwright_projects_nonempty.py` no longer runs `npm ci` itself, because it makes no network
     side effect. Without `node_modules` it reports the skip with its reason, and `verify.sh` already
     prints that reason.
6. **Delete what is not this repository's** (rule 2):
   - `tests/test_testing_inventory.py`;
   - the 4 adopter-only tests and their now-unused constants (`PREFLIGHT`, `TESTING_GUIDE`, `FRONTEND`
     reads) in `tests/test_testing_standalone.py`;
   - the assertions on `working-directory: testing/e2e` in `E2EGatesTest`, which change to assert the seam
     form.
   - The standalone skip count goes from 4 to 0.
7. **Docs and agent rules.**
   - New `AGENTS.md`, shaped like NT-5's notaire-security `AGENTS.md` (Authority, Where this fits, Rules,
     Verify, Seams, What stays in notaire, Markdown lint). Authority links to notaire's `CONSTITUTION.md` and
     `AGENTS.md` by GitHub URL, and contradicts neither: tests first (Gate 2), Conventional Commits, never
     commit to `main`, PR flow. Testing-specific rules:
     - the suites are black-box and never import application code;
     - one spec per Use Case scenario, `TS-nnnn-*.spec.ts`;
     - the reliability budget in `tests/test_e2e_reliability.py` is never weakened;
     - required job and artifact names are never renamed;
     - adopter detection goes only through `scripts/layout.sh` / `tests/_layout.py`;
     - callers pin a SHA or release tag.
   - `README.md` gains a four-repository topology table (notaire, infrastructure at `infra/`,
     notaire-security at `security/`, notaire-testing pinned by workflow SHA), the standalone and
     sibling-checkout recipes, the seams table and a link to `AGENTS.md`. The release pin is corrected to
     `testing-v1.0.1`.
   - `MODULE.md`:
     - the contract becomes `scripts/run.sh <suite>`;
     - Verify becomes `bash verify.sh` standalone, or `NOTAIRE_APP_ROOT=<notaire> bash verify.sh`;
     - the full gate becomes notaire's preflight, named in words or by URL, with no repository-relative path;
     - the seams are listed with their variables.
   - `docs/DEFINITION.md`: the notaire links become GitHub URLs, the ownership table uses this
     repository's paths, the `test_e2e_reliability.py` location is corrected, and "Coupling" becomes
     "Seams with the application" for the current split.
   - `docs/OPERATION.md`, `docs/CONFIGURATION.md`, `docs/PREPARATION.md`: commands run from this
     repository's root (`bash scripts/run.sh …`) or through `"$NOTAIRE_TESTING_ROOT/scripts/run.sh"`.
     `MIGRATIONS_DIR` is documented with its new default and its error.
   - `docs/QA-FLEET-CONTRACT.md` adds:
     - the four-repository topology;
     - the workspace layout the reusable workflows create, with notaire at the root and this repository
       at `testing/`, both named only through the two variables;
     - what stays in notaire: Bruno, `pg-integration`, preflight, the caller workflows and their SHA pins;
     - the rule that a change to a required job name is a breaking change.
   - `COMPATIBILITY.md` adds the `testing-v1.0.1` row.
   - `e2e/README.md`, `e2e-swing/README.md` and the `e2e-swing/*.sh` and `integration/*.sh` messages drop
     `testing/`.
   - The three `e2e/tests` comments name notaire files as `notaire: <path>`.
   - New `.markdownlint-cli2.jsonc`, the same rules as notaire's (as NT-5 did for notaire-security).
     `ci.yml` gains a markdownlint step.
8. **Checker fix in notaire (B1).** In `notaire/workspace/sdlc/check-broken-paths.py`, a YAML block-scalar
   indicator (`|`, `>`, with optional chomping/indent such as `|-`, `>+`, `|2`) is never a path target. It
   is a one-line guard on the `KEY_VALUE` match, with a test named after the bug. NT-3 (in flight) drops
   all `path:` extraction under `.github/`, which removes the same false positive. See Open questions.
9. **AI-SDLC profiles.** `.aisdlc/aisdlc.toml` (the plan gate only) and `.aisdlc/.gitignore` are added in
   notaire-testing, infrastructure and notaire-security, because the factory runs `aisdlc gate plan` in
   every repository and none of the three has a profile on this base. NT-4 and NT-5 did the same on their
   own branches. The full plan is this record. infrastructure and notaire-security carry only a share
   record: nothing else changes in them.

Out of scope:

- re-pinning notaire's caller workflows to the new notaire-testing SHA, which belongs to NT-7
  (cross-repo-refs);
- notaire's own `testing/` stub, its preflight and `sdlc-process.yml`, which belong to NT-3;
- making the checker a blocking cross-repository gate (NT-7);
- moving `test_testing_inventory.py`'s subject tests into notaire (see Open questions).

## Acceptance scenarios

1. WHEN the checker runs from notaire with `--repo notaire-testing=../notaire-testing` THEN it prints no line
   that starts with `notaire-testing/`.
2. WHEN a workflow line reads `path: |` (or `>`, `|-`, `>+`) THEN the checker reports nothing for that
   line, AND a missing `working-directory:` on the next job is still reported.
3. WHEN `bash verify.sh` runs in a standalone notaire-testing clone without `e2e/node_modules` THEN it exits 0,
   runs every `tests/test_*.py` file except `test_playwright_projects_nonempty.py` (needs `e2e/node_modules`)
   and `test_adopter_paths.py` (needs `NOTAIRE_APP_ROOT`), prints one skip line for each of the two, and
   reports 0 skipped unittest tests.
4. WHEN `bash verify.sh` runs with `e2e/node_modules` present THEN it also runs `tsc`, `eslint` and
   `test_playwright_projects_nonempty.py` and exits 0. On a second run it is faster than the 1.60 s baseline
   (target ≤ 0.6 s warm).
5. WHEN `NOTAIRE_APP_ROOT=../notaire bash verify.sh` runs from a sibling checkout THEN it exits 0, with the
   adopter-mode checks (the checker run of scenario 1) executed, not skipped.
6. WHEN `NOTAIRE_APP_ROOT` names a path that is not a directory THEN `verify.sh`, `scripts/run.sh` and
   `tests/_layout.py` fail with a message that names the variable, and none of them falls back to standalone.
7. WHEN the resolver inputs vary over every combination of `NOTAIRE_APP_ROOT` (unset, valid, invalid),
   `NOTAIRE_TESTING_ROOT` (unset, set) and the parent compose marker (absent, present) THEN
   `scripts/layout.sh` and `tests/_layout.py` resolve the same two roots, or both fail.
8. WHEN `bash scripts/run.sh database` runs with `NOTAIRE_APP_ROOT=<dir>` and no `MIGRATIONS_DIR` THEN the
   migrations resolve to `<dir>/backend-api/src/main/resources/db/migration`. WHEN neither variable is set,
   or that directory does not exist, THEN it exits 2 before starting Docker, with a message that names
   both variables.
9. WHEN `scripts/generate-coverage-report.sh` runs from notaire's root with `NOTAIRE_TESTING_ROOT` set THEN it
   reads `backend-api/…` and `frontend/…` under the application root and the E2E suite under
   `$NOTAIRE_TESTING_ROOT/e2e`, and it never reads `testing/e2e`.
10. WHEN `e2e.yml` and `database-vv.yml` are read THEN every `working-directory`, step `path`,
    `cache-dependency-path`, and `bash`/`python3`/`cd`/`java -jar` target that names the application or this
    repository starts with the `NOTAIRE_APP_ROOT` or `NOTAIRE_TESTING_ROOT` seam. Both seams are declared
    once at workflow level, and the required job and artifact names are unchanged.
11. WHEN any tracked file outside `.aisdlc/` and `e2e/package-lock.json` is scanned THEN it contains no
    monorepo path: `testing/(e2e|scripts|tools|database|integration|tests|e2e-swing)`, `../backend-api`,
    `../../docs/` or `workspace/sdlc/`. The only exceptions are the declared seam defaults
    (`${{ github.workspace }}/testing`) and the paths-filter globs.
12. WHEN `AGENTS.md` is read THEN it links notaire's `CONSTITUTION.md` and `AGENTS.md`, names every seam
    variable that the scripts read (`NOTAIRE_APP_ROOT`, `NOTAIRE_TESTING_ROOT`, `MIGRATIONS_DIR`, `BASE_URL`,
    `E2E_BASE_URL`, `TESTING_ENV_FILE`), and names `bash verify.sh`. Every repository-local path it names
    exists, and it states tests-first, Conventional Commits and no commits to `main`.
13. WHEN `README.md`, `MODULE.md`, `docs/QA-FLEET-CONTRACT.md` and `COMPATIBILITY.md` are read THEN they name all
    four repositories and how each is consumed, and the release pin in `README.md` has a row in
    `COMPATIBILITY.md`.
14. WHEN markdownlint runs with `.markdownlint-cli2.jsonc` on every tracked Markdown file THEN it reports 0
    issues.

## Test plan

Every new test is written first and fails before the fix (Gate 2). Unless the table says otherwise, the
tests live in `notaire-testing/tests/test_testing_standalone.py`, which `verify.sh` runs.

| Scenario | Test (level) | File |
|---|---|---|
| 1 | `test_checker_reports_no_missing_path_in_notaire_testing` (integration: runs `$NOTAIRE_APP_ROOT/workspace/sdlc/check-broken-paths.py --repo notaire-testing=<this checkout>`; `verify.sh` runs it only in adopter mode, which is the `NOTAIRE_APP_ROOT=../notaire bash verify.sh` gate below) | `tests/test_adopter_paths.py` (new) |
| 1 | command gate: `cd notaire && python3 workspace/sdlc/check-broken-paths.py --repo notaire-testing=../notaire-testing \| grep -c '^notaire-testing/'` prints `0` | command |
| 2 (B1) | `test_yaml_block_scalar_indicator_is_not_a_path` (`path: \|`, `>`, `\|-`, `>+`, `\|2`) and `test_missing_workdir_after_block_scalar_still_reported` (unit, temp-dir fixture) | `notaire/workspace/tests/test_check_broken_paths.py` |
| 3 | `test_verify_runs_every_test_file` (each `tests/test_*.py` is reached by `verify.sh`, the two mode-dependent ones under their guard) and `test_standalone_run_has_no_skips` (runs the suite in a subprocess with `NOTAIRE_APP_ROOT` unset and a temp parent; asserts `skipped=` absent) | same |
| 4 | `test_verify_caches_typecheck_and_lint_under_node_modules` (structure) plus timed command gate `time bash verify.sh` twice with `e2e/node_modules`, baseline 1.60 s | same + command |
| 5 | command gate `NOTAIRE_APP_ROOT=../notaire bash verify.sh` exits 0 with scenario 1's test run, not skipped | command |
| 6 (B5) | `test_invalid_app_root_is_rejected_by_every_entry_point` (subprocess: `verify.sh`, `scripts/run.sh database`, `python3 -c 'import _layout'`) | same |
| 7 (I1) | `test_bash_and_python_resolvers_agree_on_every_layout` (enumerates all 3×2×2 = 12 cases in temp dirs; compares `scripts/layout.sh` output with `_layout`) | same |
| 8 (B2, B3) | `test_database_migrations_default_follows_app_root` and `test_database_without_migrations_exits_2_before_docker` (subprocess with a stub `docker` first on `PATH` that records calls) | same |
| 9 (B4) | `test_coverage_script_reads_suite_from_testing_root` (subprocess in a temp app root with stub `mvn`/`npm`/`npx` on `PATH`; asserts the recorded working directories) | same |
| 10 (I4) | `test_workflows_name_both_trees_only_through_the_seams` (parses every `working-directory`, `path`, `cache-dependency-path` and `run:` command target in both workflows) and the existing `test_required_check_and_artifact_names_are_unchanged` | same |
| 11 (I3) | `test_no_tracked_file_names_a_monorepo_path` (one `git ls-files` pass, regex over contents; replaces the narrower `E2ELegacyReferenceTest` / `ConsumersFollowNewPathsTest` walks where they overlap) | same |
| 12 | `test_agents_md_is_consistent_with_notaire_and_the_seams` (links, seam variables gathered from `scripts/*.sh`, `database/run.sh` and `tests/_layout.py` must all appear, named paths exist) | same |
| 13 | `test_docs_describe_the_four_repository_topology` and `test_release_pin_has_a_compatibility_row` | same |
| 14 | command gate: `npx --yes markdownlint-cli2 --config .markdownlint-cli2.jsonc` (globs from the config) → `0 issues` | command |
| regression | existing `test_e2e_reliability.py`, `test_generate_e2e_coverage_report.py`, `test_playwright_projects_nonempty.py` stay green | existing |

Gate commands the build must keep green:

- in notaire-testing: `bash verify.sh` (with and without `e2e/node_modules`), `NOTAIRE_APP_ROOT=../notaire bash verify.sh`,
  markdownlint as above, `aisdlc gate plan`;
- in notaire: `python3 workspace/tests/test_check_broken_paths.py`, the checker command of scenario 1, and
  `mvn -q test` (unchanged);
- in infrastructure and notaire-security: `bash verify.sh` (unchanged) and `aisdlc gate plan`.

## Write set

notaire-testing:

- `scripts/layout.sh` (new), `verify.sh`, `scripts/run.sh`, `scripts/generate-coverage-report.sh`,
  `database/run.sh`, `.env.example`
- `tests/_layout.py`, `tests/test_testing_standalone.py`, `tests/test_playwright_projects_nonempty.py`
  (no `npm ci`), `tests/test_e2e_reliability.py` and `tests/test_generate_e2e_coverage_report.py` (header
  comment only)
- `tests/test_adopter_paths.py` (new), `tests/test_testing_inventory.py` (deleted)
- `.github/workflows/e2e.yml`, `.github/workflows/database-vv.yml`, `.github/workflows/ci.yml`
  (markdownlint step)
- `AGENTS.md` (new), `.markdownlint-cli2.jsonc` (new), `README.md`, `MODULE.md`, `COMPATIBILITY.md`,
  `docs/{CONFIGURATION,DEFINITION,OPERATION,PREPARATION,QA-FLEET-CONTRACT}.md`
- `e2e/README.md`, `e2e/tests/TS-0001-login-authentication.spec.ts`,
  `e2e/tests/TS-0044-security-csrf-cors-qa.spec.ts`, `e2e/tests/TS-0100-login-account-lockout.spec.ts`
  (comments only)
- `e2e-swing/README.md`, `e2e-swing/run_tests.sh`, `e2e-swing/setup_env.sh`, `e2e-swing/requirements.txt`
  (comment), `integration/e2e-login-and-stack.sh` (message)
- `.aisdlc/aisdlc.toml`, `.aisdlc/.gitignore`, `.aisdlc/changes/notaire-testing-standalone.md` (this record)

notaire:

- `workspace/sdlc/check-broken-paths.py` (the block-scalar guard), `workspace/tests/test_check_broken_paths.py`
- `.aisdlc/changes/notaire-testing-standalone.md` (copy of this record)

infrastructure and notaire-security:

- `.aisdlc/aisdlc.toml`, `.aisdlc/.gitignore`, `.aisdlc/changes/notaire-testing-standalone.md` (share
  record only)

## Engineering rules at stake (for the build and the review)

- **Slow path (rule 1).** `verify.sh` is the gate. Today it takes 1.60 s with `e2e/node_modules` (tsc 0.60 s
  and eslint 0.61 s, both cold every run) and 0.21 s without. It starts three Python processes.
  - With `node_modules`, the target is ≤ 0.6 s warm, through incremental tsc and the eslint cache.
  - Without it, the target is ≤ 0.21 s, with one `unittest` process.
  - Both stay true even with the added Playwright-config test (0.42 s alone). That test lists projects
    once and runs nothing else.
  - The checker run (scenario 1) costs about 0.9 s and runs only in adopter mode.
  - Measure before and after with `/usr/bin/time -p bash verify.sh`, three runs each, in both modes.
  - The tree scans in `test_testing_standalone.py` are merged into one `git ls-files` index shared by every
    class. Today there are two `rglob` walks and two `git ls-files` calls. Report the class timings
    before and after; the baseline is 0.20 s for the whole file.
- **Code that can go (rule 2).**
  - `tests/test_testing_inventory.py` (229 lines).
  - The 4 adopter-only tests and their constants.
  - The inline adopter rule in `verify.sh`.
  - The `npm ci` branch of `test_playwright_projects_nonempty.py`.
  - The overlapping legacy-reference walks.
  - Report the lines added and removed per repository.
- **Bugs to pin (rule 3).** Each bug gets a test named after it that fails on the base:
  - B1, the block scalar read as a path: scenario 2;
  - B2 and B3, migrations ignoring `NOTAIRE_APP_ROOT`: scenario 8;
  - B4, the coverage script reading `testing/e2e`: scenario 9;
  - B5, an invalid `NOTAIRE_APP_ROOT` accepted, and standalone exporting itself as the app: scenario 6;
  - B6, the release pin missing from `COMPATIBILITY.md`: scenario 13.
- **Invariants (rule 4).**
  - I1: the bash and Python resolvers agree on every one of the 12 layouts (scenario 7, exhaustive).
  - I2: a standalone `verify.sh` run has 0 unittest skips. Every test file is run, or named on a printed
    skip line with its missing mode. A skipped check is never a passed one (scenario 3).
  - I3: no tracked file names a monorepo path (scenario 11).
  - I4: workflows reach the application and the suites only through the two seams, and required check
    names do not change (scenario 10).
  - I5: `NOTAIRE_APP_ROOT` is never set to this repository (scenarios 6 and 7).

## Risks

- The workflow rewrite cannot run here: it needs GitHub Actions with a notaire checkout.
  - It is guarded by the structure test (scenario 10) and by YAML parsing.
  - The first real run happens when NT-7 re-pins notaire's callers to the new SHA.
  - `actions/checkout` accepts an absolute `path` only under `$GITHUB_WORKSPACE`. That is why the seam is
    built from `github.workspace`.
- NT-3 changes the same checker file in notaire. Expect a textual conflict in
  `check-broken-paths.py` / `test_check_broken_paths.py` at land. NT-3's version covers B1.

## Traceability

| Item | Reference |
|---|---|
| Intent | NT-6 (factory), vault key `4af95565-NT-6` |
| Assessment | `notaire/docs/300-development/REPO-SPLIT-ASSESSMENT.md` (NT-2): finding `testing/README.md:1`, ADR-S1, ADR-S4 |
| Prior work | #2514 (security/testing extract), ADR-024 (topology), ADR-026 (module manifest), NT-5 `AGENTS.md` shape |
| Base commits | notaire `f867dde6dccb` (includes NT-2), infrastructure `a00954720ef8`, notaire-security `654c7512cfb0`, notaire-testing `9ee236dbc851` |
| Scenarios → tests | Test plan table above |
| Commits / PR / release | Filled by the factory at deliver. A notaire-testing release tag after merge (`testing-v1.1.0`?) is an open question |

Wiki pages used: none.

## Open questions

- [not blocking] NT-6 has no GitHub issue, so this record uses `#NT-6`. Should an Owner open one?
- [not blocking] Should B1 be fixed here, or left to NT-3? Default: fix it here with its test, a one-line
  guard. If NT-3 lands first, the builder or lander keeps NT-3's version and drops this hunk, and the
  scenario 2 test still passes against it.
- [not blocking] `tests/test_testing_inventory.py` tests notaire's inventory tooling, and nothing runs it:
  it fails in both modes. Default: delete it here. NT-3 or NT-7 decides whether notaire needs an
  equivalent guard in `workspace/tests/`. Its 2 adopter-mode failures (stale `INVENTORY.md` and
  `TEST-PLAN.md` expectations) are recorded as the case for that decision.
- [not blocking] Should this change cut a release tag (for example `testing-v1.1.0`) for NT-7 to pin?
  Default: no tag in this change. The tag is cut after merge, and `COMPATIBILITY.md` gains its row then.
- [not blocking] Running scenario 1 inside `verify.sh` needs a notaire checkout, so it runs only in adopter
  mode (`NOTAIRE_APP_ROOT`). Default: keep it adopter-only, and keep the standalone gate free of network
  and sibling access. The command gate covers it in the factory.
