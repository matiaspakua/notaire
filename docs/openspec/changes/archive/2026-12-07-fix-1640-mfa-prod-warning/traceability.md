# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #1640 | open |
| Use Case | CU-78 | exists |
| Specification | `docs/openspec/changes/fix-1640-mfa-prod-warning/` (`skip_specs: true`) | written |
| Branch | `cursor/fix-1640-mfa-prod-warning-de2d` | created |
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
| production OPTIONAL warns; ENFORCE and development do not | `ProductionCredentialsGuardTest.shouldWarnWhenProductionMfaIsOptional` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/206-security/API-AUTHENTICATION-GUIDE.md` | yes | pending |
| `docs/200-architecture/209-deployment/README.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #1640 option A, CU-78 | passed |
| Gate 2 | test errored on missing field, then 18 tests passed | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | submit-maven success before merge | pending |
| Gate 5 | production log | pending |

## Exceptions

`skip_specs: true`. This PR does not close option B. Use `Refs #1640`, not `Closes #1640`, so the issue stays open until the owner accepts option A as done. No Constitution §12 exception.
