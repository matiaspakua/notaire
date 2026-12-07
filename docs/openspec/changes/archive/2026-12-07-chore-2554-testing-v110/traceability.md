# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2554 | in-progress |
| Use Case | CU-77 | exists |
| Specification | `docs/openspec/changes/chore-2554-testing-v110/` (`skip_specs: true`) | written |
| Branch | `cursor/pin-testing-v1-1-0-de2d` | created |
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
| callers pin testing-v1.1.0 SHA | `workspace.tests.test_testing_workflow_pin` | passing |
| TS-0160 is on the tag and runs | `e2e/tests/TS-0160-deed-numbering-correlative.spec.ts` chromium, 741 ms, expected 1 | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `AGENTS.md` | yes | pending |
| `README.md` | yes | pending |
| `docs/300-development/MULTI-TEAM-CONTRACT.md` | yes | pending |
| `testing/README.md` | yes | pending |
| `github-page/lib/docs-content.ts` | yes | pending |
| `github-page/lib/testing-fleet-facts.json` | yes | pending |
| `github-page/app/docs/testing/page.tsx` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Status |
|------|-----------|--------|
| Gate 1 | Issue #2554, CU-77, skip_specs recorded | passed |
| Gate 2 | pin test failed on the old workflow file, then passed | passed |
| Gate 3 | living docs updated; preflight `--full` exit 0 | pending |
| Gate 4 | PR open; owner merges `AGENTS.md` | pending |
| Gate 5 | tag run uses the new SHA | pending |

## Exceptions

`skip_specs: true` because the existing requirement already demands a pinned SHA and does not name the tag. No Constitution §12 exception.
