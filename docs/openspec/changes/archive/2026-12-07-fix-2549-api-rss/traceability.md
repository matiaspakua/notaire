# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2549 | open |
| Use Case | CU-74 | exists |
| Specification | `docs/openspec/changes/fix-2549-api-rss/` (`skip_specs: true`) | written |
| Branch | `cursor/fix-2549-api-rss-de2d` | created |
| Tasks | `tasks.md` | in progress |
| Commits | pending | pending |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | k6 smoke exit 0 on the new flags | passed |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| Smaller resident set without a broken smoke | k6 smoke exit 0; Dockerfile flags | measured |
| 300 MB | not reached. Idle about 449 MiB, after smoke about 470 MiB | open |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2549, CU-74 | passed |
| Gate 2 | test failed on MaxRAMPercentage=70, then passed | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | submit-maven success before merge | pending |
| Gate 5 | k6 smoke | passed. Issue stays open |

## Exceptions

`skip_specs: true`. `Refs #2549`, not `Closes #2549`. No Constitution §12 exception.
