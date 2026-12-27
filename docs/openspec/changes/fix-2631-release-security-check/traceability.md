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
| Issue | #2631 | open |
| Use Case | CU78 | exists |
| Specification | `docs/openspec/changes/fix-2631-release-security-check/` | Gate 1 filled |
| Branch | `factory/NOTA-19` | created |
| Tasks | `tasks.md` | implementation done; factory commits later |
| Commits | pending factory commit | pending |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| Release job prepares scanners before the gate | `workspace.tests.test_trivy_blocking.ReleaseGatePreparationTest.test_every_job_that_runs_the_gate_prepares_it_first` | passing |
| Guard names a job without preparation | `workspace.tests.test_trivy_blocking.ReleaseGatePreparationTest.test_guard_names_a_job_without_preparation` | passing |
| Summary names scanner version and data date | `tests/test_security_gate_surface.py` `test_summary_shows_every_check_scanner_version_and_data_date` | passing |
| Manual run of ci.yml publishes no image | `workspace.tests.test_trivy_blocking.ReleaseGatePreparationTest.test_manual_run_of_ci_publishes_no_image` | passing |
| CodeQL and ZAP workflows are not disabled | existing gate surface tests | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/openspec/specs/security-report-service/spec.md` | yes | pending |
| `docs/300-development/CI-PREFLIGHT.md` | yes | pending |
| `docs/200-architecture/208-devsecops/README.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | this change folder |
| 2 | Failing tests written, test cases designed | yes | Red stage |
| 3 | Suite green, coverage held, docs updated | pending factory gates | named tests passing |
| 4 | CI green, review approved, no conflicts | pending | |
| 5 | Deployed, smoke test passed, Issue closed | pending | |

## Exceptions

None.
