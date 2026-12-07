# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2545 | in-progress |
| Use Case | CU86 | exists |
| Specification | `docs/openspec/changes/fix-2545-folio-numbering/` | written |
| Branch | `cursor/fix-2545-folio-numbering-de2d` | created |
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
| Duplicate number on a folio-linked create | `DeedOpsAdapterStatusTest.createCopiesFolioIdBeforeSave` and `DeedServiceTest.shouldRejectSaveWhenNumberIsDuplicate` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/openspec/specs/numeracion-escrituras/spec.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | Issue #2545, CU86, delta spec | passed |
| Gate 2 | adapter test failed with `Expecting actual not to be null` (`Tests run: 3, Failures: 1`) | passed |
| Gate 3 | changelog and spec; preflight `--full` exit 0 | pending |
| Gate 4 | PR open; worker does not merge | pending |
| Gate 5 | duplicate create returns 409 after deploy | pending |

## Exceptions

None.
