# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2546 | in-progress |
| Use Case | CU-76 | exists |
| Specification | `docs/openspec/changes/fix-2546-native-pg-roles/` (`skip_specs: true`) | written |
| Branch | `cursor/fix-2546-native-pg-roles-de2d` | created |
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
| role setup runs when the server is already up | `workspace.tests.test_native_pg_roles` | passing |
| connection uses the initdb superuser | same | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2546, CU-76 | passed |
| Gate 2 | tests failed then passed | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | required checks, no admin override | pending |
| Gate 5 | non-root native up | pending |

## Exceptions

`skip_specs: true`. No Constitution §12 exception.
