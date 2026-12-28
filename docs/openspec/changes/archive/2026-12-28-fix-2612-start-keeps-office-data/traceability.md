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
| Issue | #2612 | open |
| Use Case | CU77 — Operations Monitoring and Incident Management | updated |
| Specification | `docs/openspec/changes/fix-2612-start-keeps-office-data/` | passed |
| Branch | `factory/NOTA-2` | created |
| Tasks | `tasks.md` | in progress |
| Commits | | pending |
| Pull Request | | pending |
| CI run | | pending |
| Merge commit | | pending |
| Release / tag | | pending |
| Smoke test | | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| Every start except reset keeps the data | `workspace/tests/test_stack_installation.py` | 15 of 17 pass; the parallel reset case still expects the volume to stay absent after the empty start |
| A saved record survives stop and start | `workspace/tests/test_stack_data_lifecycle.py` | pending Docker |
| Production refuses start and reset | `workspace/tests/test_stack_installation.py` | passing |
| A wrong password keeps the data | `workspace/tests/test_stack_data_lifecycle.py` | pending Docker |
| Reset removes only this installation | `workspace/tests/test_stack_data_lifecycle.py` | pending Docker |
| Unknown option changes nothing | `workspace/tests/test_stack_installation.py` | passing |
| Operating documents never delete a volume | `docs/tests/test_operating_documents.py` | passing |
| Gates ask for the reset | `workspace/tests/test_gates_reset_stack.py` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/209-deployment/README.md` | yes | pending |
| `docs/300-development/301-setup/README.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | this folder |
| 2 | Failing tests written, test cases designed | yes | Red |
| 3 | Suite green, coverage held, docs updated | | |
| 4 | CI green, review approved, no conflicts | | |
| 5 | Deployed, smoke test passed, Issue closed | | |

## Exceptions

None.
