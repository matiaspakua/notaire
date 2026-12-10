# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2550 | in-progress |
| Use Case | CU-77 | exists |
| Specification | `docs/openspec/changes/fix-2550-start-health/` (`skip_specs: true`) | written |
| Branch | `cursor/fix-2550-start-health-de2d` | created |
| Tasks | `tasks.md` | in progress |
| Commits | pending | pending |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| compose up failure still reaches the actuator wait | `workspace.tests.test_start_sh_health_wait` | passing |
| frontend is created after the API is UP | same | passing |
| start_period covers the 180s script wait | same | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2550, CU-77 | passed |
| Gate 2 | tests failed then passed | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | required checks green, merge without admin | pending |
| Gate 5 | cold start exit matches health | pending |

## Exceptions

`skip_specs: true`. No Constitution §12 exception.
