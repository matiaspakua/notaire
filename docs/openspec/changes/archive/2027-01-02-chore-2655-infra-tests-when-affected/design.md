> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

On this base `infra` is pinned at `440aa68`. In a factory workspace it is a
plain folder, and git in Notaire shows nothing inside it. The kit runs
`run_self_tests.py` in every mode and deletes its output when it passes.
`preflight_affected.py` sees commits only, so it cannot be the change set.
Fifteen of the 32 infrastructure tests read Notaire files outside `infra/`.

## Goals / Non-Goals

**Goals:**

- Run an infrastructure test only when the change can affect it.
- Prove, offline, that `infra` is at the pinned content, as a submodule or as a
  plain folder.
- Fail a test whose declaration misses a Notaire file it reads.
- Name left-out tests in the summary, never as passed.

**Non-Goals:**

- Changing the infrastructure repository or the kit.
- Changing `preflight_affected.py` or the group cache.
- Making the resilience copies test faster.

## Decisions

Chosen: declared inputs for each test, checked while the test runs, with "run
it" as the answer to every doubt.

Not chosen:

- Skip all infrastructure tests when `infra/` did not change: 15 tests read
  Notaire files, so a change of the production compose file would pass unchecked.
- Find the inputs by reading the source: helpers, joined paths and the folder
  above infra hide them.
- Run first and remember what each test read: it needs a stored history for
  each computer, and a first run everywhere.
- Add infrastructure to the kit's groups and cache: the kit and its groups must
  stay as they are.
- Ask git whether `infra` changed: in a plain folder git shows nothing.

## Riesgos / Trade-offs

- A wrong declaration hides a broken test → the guard fails it in any run that
  includes it, unknown tests always run, and the release gate runs all.
- Someone edits the declarations or the record to skip tests → both are
  selection files, so that change runs everything, with the guard on.
- A recorded tree that is not the commit's → infra at the real pin then never
  matches, so all tests run.
- The guard sees the arguments and folder of a started command, not the files
  that command opens by itself → build step 4 checks those once.

## Testing Strategy

New files `workspace/tests/test_infra_selection.py` and
`workspace/tests/test_infra_reads_guard.py`, and additions to
`test_run_self_tests.py` and `test_preflight_github_checks.py`. They use
temporary git repositories and stand-in tests.

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| A frontend page runs only the tests that always run | unit | `test_infra_selection.py::test_a_frontend_page_runs_only_the_tests_that_always_run` |
| Only infrastructure tests are ever left out | unit | `test_run_self_tests.py::test_only_infrastructure_tests_are_ever_left_out` |
| The production compose file runs every test that reads it | unit | `test_infra_selection.py::test_the_production_compose_file_runs_every_test_that_reads_it` |
| Any difference from the pinned infrastructure runs all | unit | `test_infra_selection.py::test_any_difference_from_the_pinned_infrastructure_runs_all` |
| The pinned record names the infrastructure pointer | unit | `test_infra_selection.py::test_the_pinned_record_names_the_infrastructure_pointer` |
| Every doubt runs all and says why | unit | `test_infra_selection.py::test_every_doubt_runs_all_and_says_why` |
| The shim passes the mode of each command | unit | `test_preflight_github_checks.py::test_the_shim_passes_the_mode_of_each_command` |
| Left-out infrastructure tests are named and counted apart | unit | `test_preflight_github_checks.py::test_left_out_infrastructure_tests_are_named_and_counted_apart` |
| An undeclared read fails and names the test and the file | unit | `test_infra_reads_guard.py::test_an_undeclared_read_fails_and_names_the_test_and_the_file` |
| Every declaration names a real test and real files | unit | `test_infra_selection.py::test_every_declaration_names_a_real_test_and_real_files` |

- New unit tests: the files above
- New integration tests: none
- Coverage impact: no Java change; the JaCoCo floor stays

## Regression Strategy

- Existing tests affected: `test_run_self_tests.py` and
  `test_preflight_github_checks.py` gain cases. `test_preflight_affected.py`,
  `test_preflight_group_cache.py`, `test_preflight_hook_cache.py`,
  `test_preflight_release_gate.py`, `test_gates_reset_stack.py`,
  `test_quality_ratchet_ci.py` and
  `docs/tests/test_ci_preflight_documents_closed_in.py` pass unchanged.
- Full suite command: `mvn verify -pl backend-api`
- HTTP/Bruno API suite: `cd backend-api/api-test && npx @usebruno/cli run --env Development`
- Legacy paths at risk: none; no Java file changes

## Playwright Strategy

n/a - no UI surface. Screens do not change.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: none
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy (Gate 5): `python3 workspace/tests/test_infra_selection.py`

## Rollback Strategy

- Revert safe: yes. No stored data changes.
- Database rollback: none needed
- Data written under the new behavior after revert: none
- Blast radius if rollback is delayed: a one-page change still waits for every
  infrastructure test

## Migration Plan

No staged rollout. Undo by reverting the pull request. When the infra pointer
moves, run `python3 workspace/sdlc/infra_selection.py --write-pin`.

## Open Questions

- Assumption (APR-346): nobody can supply the two whole-gate times, and this
  stage may not run `preflight.sh`. The delivery keeps the self-test step times
  already recorded (263.5 s and 39.3 s) and does not treat them as the
  whole-gate pair. Criterion 1 stays unproved until a person times
  `bash workspace/sdlc/preflight.sh` twice on one idle computer with no
  recorded pass: once on the base with only a frontend page changed, and once
  on this work with the same kind of change and the selection files outside
  the comparison.
