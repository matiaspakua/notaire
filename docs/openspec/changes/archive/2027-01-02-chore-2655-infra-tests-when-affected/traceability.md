# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.
> This is the change's ledger. It is created during planning with the upstream
> links filled in, and completed as the change moves through the gates. Rows below
> Tasks stay `pending` until the corresponding step actually happens — never
> pre-fill them.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2655 | open |
| Use Case | CU76 | exists |
| Specification | `docs/openspec/changes/chore-2655-infra-tests-when-affected/` | Gate 1 passed |
| Branch | `factory/NOTA-25` | created from the factory base |
| Tasks | `tasks.md` | in progress |
| Commits | see branch | pending |
| Pull Request | — | pending |
| CI run | — | pending |
| Merge commit | — | pending |
| Release / tag | — | pending |
| Smoke test | — | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| A one-page change takes less than half the time | reviewer, recorded times | pending |
| A frontend page runs only the tests that always run | `workspace/tests/test_infra_selection.py::test_a_frontend_page_runs_only_the_tests_that_always_run` | pending |
| Only infrastructure tests are ever left out | `workspace/tests/test_run_self_tests.py::test_only_infrastructure_tests_are_ever_left_out` | pending |
| The production compose file runs every test that reads it | `workspace/tests/test_infra_selection.py::test_the_production_compose_file_runs_every_test_that_reads_it` | pending |
| Any difference from the pinned infrastructure runs all | `workspace/tests/test_infra_selection.py::test_any_difference_from_the_pinned_infrastructure_runs_all` | pending |
| The pinned record names the infrastructure pointer | `workspace/tests/test_infra_selection.py::test_the_pinned_record_names_the_infrastructure_pointer` | pending |
| Every doubt runs all and says why | `workspace/tests/test_infra_selection.py::test_every_doubt_runs_all_and_says_why` | pending |
| The shim passes the mode of each command | `workspace/tests/test_preflight_github_checks.py::test_the_shim_passes_the_mode_of_each_command` | pending |
| Left-out infrastructure tests are named and counted apart | `workspace/tests/test_preflight_github_checks.py::test_left_out_infrastructure_tests_are_named_and_counted_apart` | pending |
| An undeclared read fails and names the test and the file | `workspace/tests/test_infra_reads_guard.py::test_an_undeclared_read_fails_and_names_the_test_and_the_file` | pending |
| Every declaration names a real test and real files | `workspace/tests/test_infra_selection.py::test_every_declaration_names_a_real_test_and_real_files` | pending |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/300-development/CI-PREFLIGHT.md` | no | pending |
| `docs/openspec/specs/preflight-change-aware/spec.md` | no | pending |
| `CHANGELOG.md` | no | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | this change folder |
| 2 | Failing tests written, test cases designed | pending | pending |
| 3 | Suite green, coverage held, docs updated | pending | pending |
| 4 | CI green, review approved, no conflicts | pending | pending |
| 5 | Deployed, smoke test passed, Issue closed | pending | pending |

## Exceptions

None.
