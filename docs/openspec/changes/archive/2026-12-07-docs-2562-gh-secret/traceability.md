# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2562 | open |
| Use Case | CU-76 | exists |
| Specification | `docs/openspec/changes/docs-2562-gh-secret/` (`skip_specs: true`) | written |
| Branch | `cursor/docs-gh-secret-de2d` | created |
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
| Both docs name the secret and the insteadOf, with no token prefix | `workspace/tests/test_draclab_checkout_secret.py` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `AGENTS.md` | yes | pending |
| `docs/300-development/304-ai-sdlc-cloud/ENVIRONMENT-CHECKLIST.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | #2562, CU-76 | passed |
| Gate 2 | test failed on missing name, then passed | passed |
| Gate 3 | preflight --full | pending |
| Gate 4 | submit-maven success before merge | pending |
| Gate 5 | unit test | pending |

## Exceptions

`skip_specs: true`. No Constitution §12 exception. `AGENTS.md` is an owner path; merge waits for green required checks.
