# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2544 | open |
| Use Case | CU-77 | exists |
| Specification | `docs/openspec/changes/fix-2544-cloud-otel/` (`skip_specs: true`) | written |
| Branch | `cursor/fix-2544-cloud-otel-de2d` | created |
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
| cloud override uses localhost | `workspace.tests.test_cloud_otel_host` | passing |
| bridge file keeps the DNS name | same | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/209-deployment/README.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2544, CU-77 | passed |
| Gate 2 | cloud assertion failed then passed | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | required checks, no admin override | pending |
| Gate 5 | compose config | pending |

## Exceptions

`skip_specs: true`. No Constitution §12 exception.
