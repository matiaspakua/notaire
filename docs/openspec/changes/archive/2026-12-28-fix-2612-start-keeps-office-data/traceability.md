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
| Commits | branch `factory/NOTA-2` in infrastructure and in this repository | done |
| Pull Request | matiaspakua/infrastructure#17, #2647 | merged |
| CI run | https://github.com/matiaspakua/notaire/actions/runs/52360978065; https://github.com/matiaspakua/infrastructure/actions/runs/52362822180 (verify, manifest-scan, cluster) | passed |
| Merge commit | `ce6c7b0ec2ab48a771b92ee4c3c6eb4555e451ff`; infrastructure `440aa6837744de039b034a34e7d3b924c9b1dd17` | merged |
| Release / tag | infrastructure `infra-v1.2.1` | tagged |
| Smoke test | full system in Docker with the end-to-end tests on `866123ba2`: 784 passed, 1 (TS-0165) failed and passed alone, 3 not run | passed on the validation system, not on an office's installation |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| Every start except reset keeps the data | `workspace/tests/test_stack_installation.py` | passing (22 of 22) |
| A saved record survives stop and start | `workspace/tests/test_stack_data_lifecycle.py` | passing (real Docker, by hand on `866123ba2`) |
| Production refuses start and reset | `workspace/tests/test_stack_installation.py` | passing |
| A wrong password keeps the data | `workspace/tests/test_stack_data_lifecycle.py` | passing (real Docker, by hand on `866123ba2`) |
| Reset removes only this installation | `workspace/tests/test_stack_data_lifecycle.py` | passing (real Docker, by hand on `866123ba2`) |
| Unknown option changes nothing | `workspace/tests/test_stack_installation.py` | passing |
| Operating documents never delete a volume | `docs/tests/test_operating_documents.py` | passing |
| Gates ask for the reset | `workspace/tests/test_gates_reset_stack.py` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/209-deployment/README.md` | yes | `50cabb6a2` |
| `docs/300-development/301-setup/README.md` | yes | `50cabb6a2` |
| `CHANGELOG.md` | yes | `50cabb6a2` |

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
