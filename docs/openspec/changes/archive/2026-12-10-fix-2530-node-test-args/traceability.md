# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2530 | open |
| Use Case | CU-76 | exists |
| Specification | `docs/openspec/changes/fix-2530-node-test-args/` (`skip_specs: true`) | written |
| Branch | `fix/2530_pages-node-test-glob` | updated |
| Tasks | `tasks.md` | in progress |
| Commits | pending | pending |
| Pull Request | #2568 | open |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| No workflow passes a directory to `node --test` | `workspace/tests/test_workflows_node_test_args.py` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2530, CU-76 | passed |
| Gate 2 | 2 tests OK against main's file argument | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | submit-maven success before merge | pending |
| Gate 5 | close #2530 after merge | pending |

## Exceptions

`skip_specs: true`. No Constitution §12 exception. The workflow file is unchanged from main.
