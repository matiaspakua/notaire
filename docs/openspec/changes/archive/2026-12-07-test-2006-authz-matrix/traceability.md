# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2006 | open |
| Use Case | CU-78 | exists |
| Specification | `docs/openspec/changes/test-2006-authz-matrix/` (`skip_specs: true`) | written |
| Branch | `cursor/test-2006-authz-matrix-de2d` | created |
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
| Each registry module has an allow and a deny | `ModuleAuthorizationMatrixIntegrationTest` | passing |
| ESCRIBANO cannot call users, roles or audit | same class | passing |
| Anonymous protected path is 401 | same class | passing |
| Comment: cross-notary IDOR is deployment, ADR-029 | class javadoc | written |
| No second tenant or production credential | the fixture password is `not-a-login-password` | written |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2006, CU-78 | passed |
| Gate 2 | consistency assertion errored, then 19 tests passed | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | submit-maven success before merge | pending |
| Gate 5 | matrix test | pending |

## Exceptions

`skip_specs: true`. No production behavior change. No Constitution §12 exception.
