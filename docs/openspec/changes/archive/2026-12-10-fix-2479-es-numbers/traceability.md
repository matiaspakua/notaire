# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2479 | open |
| Use Case | CU-76 | exists |
| Specification | `docs/openspec/changes/fix-2479-es-numbers/` (`skip_specs: true`) | written |
| Branch | `cursor/fix-2479-es-numbers-de2d` | created |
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
| Spanish grouping and decimals, English stays en-US | `github-page/tests/format-number.test.ts` | passing |
| No translation key contains a live count | case-study note and history summary | written |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2479, CU-76 | passed |
| Gate 2 | formatter test | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | submit-maven success before merge | pending |
| Gate 5 | Spanish pages smoke | pending |

## Exceptions

`skip_specs: true`. No Constitution §12 exception.
