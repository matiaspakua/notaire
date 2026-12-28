# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #1286 | open → in progress |
| Use Case | CU77 – Operations Monitoring and Incident Management | exists |
| Specification | `openspec/changes/chore-1286-logs-to-loki-only/` | Gate 1 draft |
| Branch | `chore/1286_logs_to_loki_only` | created from updated `main` |
| Tasks | `tasks.md` | in progress |
| Commits | see branch | in progress |
| Pull Request | — | pending |
| CI run | — | pending |
| Merge commit | — | pending |
| Release / tag | — | pending |
| Smoke test | — | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| No file appender is configured | `LoggingConfigurationTest` | pending |
| No log file location is configured | `LoggingConfigurationTest` | pending |
| Log directory is not tracked | `git check-ignore backend-api/logs` | pending |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `infra/docs/DEFINITION.md` | pending | — |
| `CHANGELOG.md` | pending | — |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | pending | `bash scripts/validate-sdlc-plan.sh` |
| 2 | Failing tests written, test cases designed | pending | — |
| 3 | Suite green, coverage held, docs updated | pending | — |
| 4 | CI green, review approved, no conflicts | pending | — |
| 5 | Deployed, smoke test passed, Issue closed | pending | — |

## Exceptions

None.
