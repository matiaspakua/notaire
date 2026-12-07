# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2547 | open |
| Use Case | CU-78 | exists |
| Specification | `docs/openspec/changes/fix-2547-session-12h/` (`skip_specs: true`) | written |
| Branch | `cursor/fix-2547-session-12h-de2d` | created |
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
| defaults are 12 hours | `SessionLifetimeDefaultsTest` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/206-security/API-AUTHENTICATION-GUIDE.md` | yes | pending |
| `.env.example` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2547, CU-78 | passed |
| Gate 2 | test failed then passed (`Tests run: 1, Failures: 0`) | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | required checks, no admin override | pending |
| Gate 5 | cookie max-age | pending |

## Exceptions

`skip_specs: true`. The security submodule findings stay on the published pin. No Constitution §12 exception.
