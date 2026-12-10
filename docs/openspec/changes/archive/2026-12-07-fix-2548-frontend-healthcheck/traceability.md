# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2548 | open |
| Use Case | CU-78 | exists |
| Specification | `docs/openspec/changes/fix-2548-frontend-healthcheck/` (`skip_specs: true`) | written |
| Branch | `cursor/fix-2548-frontend-healthcheck-de2d` | created |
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
| runner stage probes the frontend root | `workspace.tests.test_frontend_image_healthcheck` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2548, CU-78 | passed |
| Gate 2 | test failed then passed | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | required checks, no admin override | pending |
| Gate 5 | image Health instruction | pending |

## Exceptions

`skip_specs: true`. No Constitution §12 exception.
