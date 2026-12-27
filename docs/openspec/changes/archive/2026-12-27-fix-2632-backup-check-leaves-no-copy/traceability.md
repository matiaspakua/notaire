# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2632 | in-progress |
| Use Case | CU75 – Database Management and Migrations | exists |
| Specification | `docs/openspec/changes/fix-2632-backup-check-leaves-no-copy/` | Gate 1 passed |
| Branch | `factory/NOTA-20` | created by the factory |
| Tasks | `tasks.md` | implementation done; archive and merge pending |
| Commits | pending | pending |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| A finished check leaves no copy | `infra/tests/test_resilience_copies.py` | passing |
| The documents name one infrastructure version | `docs/tests/test_fleet_pins_match_submodules.py` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/openspec/specs/system-infrastructure-contract/spec.md` | pending archive | pending |
| `CHANGELOG.md` | yes | pending |
| Version documents | no — a person moves them with the pointer | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | this folder |
| 2 | Failing tests written, test cases designed | yes | factory stage Red |
| 3 | Suite green, coverage held, docs updated | pending | factory gates |
| 4 | CI green, review approved, no conflicts | pending | pending |
| 5 | Deployed, smoke test passed, Issue closed | pending | pending |

## Exceptions

None.
