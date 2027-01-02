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
| Issue | #2653 | open |
| Use Case | CU76 | exists |
| Specification | `docs/openspec/changes/fix-2653-spotbugs-null-gate/` | Gate 1 passed |
| Branch | `factory/NOTA-24` | created from the factory base |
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
| Every filter entry names a class and a reason | `workspace/tests/test_quality_ratchet_ci.py::test_573_every_filter_entry_names_a_class_and_a_reason` | pending |
| The build reads the filter | `workspace/tests/test_quality_ratchet_ci.py::test_573_the_build_reads_the_filter_and_does_not_narrow_the_analysis` | pending |
| An incomplete report never passes | `workspace/tests/test_quality_ratchet_ci.py::test_an_incomplete_or_old_report_never_passes` | pending |
| Preflight stops before the kit records a pass | `workspace/tests/test_quality_ratchet_ci.py::test_preflight_stops_on_a_null_path_before_the_kit_records_a_pass` | pending |
| A null path fails below the maximum | `workspace/tests/test_quality_ratchet_ci.py::test_573_a_null_path_fails_below_the_maximum_and_names_its_place` | pending |
| A copy of a testimony with no movements still answers | `CopyControllerTest::shouldCreateCopyWhenTestimonyHasNoMovements` | pending |
| A property update with no cadastral designation still answers | `PropertyRequestValidationIntegrationTest::updateRequiresCadastralDesignation` | pending |
| Trivy CRITICAL fails CI | existing CI security job | pending |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/300-development/CI-PREFLIGHT.md` | no | pending |
| `docs/200-architecture/208-devsecops/README.md` | no | pending |
| `docs/openspec/NOTAIRE-ADAPTATIONS.md` | no | pending |
| `docs/openspec/specs/wave9-critical-platform/spec.md` | no | pending |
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
