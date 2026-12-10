# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2501 | open |
| Use Case | CU-76 | exists |
| Specification | `docs/openspec/changes/perf-2501-preflight-cache/` (`skip_specs: true`) | written |
| Branch | `cursor/perf-2501-preflight-cache-de2d` | created |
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
| Same hash skips; stronger mode covers weaker; `--all` does not skip; a group file or gate script changes the digest | `workspace/tests/test_preflight_group_cache.py` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2501, CU-76 | passed |
| Gate 2 | tests errored on missing module, then 8 passed | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | submit-maven success before merge | pending |
| Gate 5 | cache skip on a second run | pending |

## Exceptions

`skip_specs: true`. `preflight.sh` is an owner path. No Constitution §12 exception.
