# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.
> This is the change's ledger. It is created during planning with the upstream
> links filled in, and completed as the change moves through the gates. Rows below
> Tasks stay `pending` until the corresponding step actually happens — never
> pre-fill them.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #<!-- number --> | <!-- open / in-progress / closed --> |
| Use Case | CU76 — Quality Assurance and Testing Infrastructure | exists |
| Specification | `docs/openspec/changes/chore-2493-fast-pr-preflight/` | passed |
| Branch | `chore/2493_fast_pr_preflight` | created |
| Tasks | `tasks.md` | in progress |
| Commits | pending | pending |
| Pull Request | pending | pending |
| CI run | pending | pending |
| Merge commit | pending | pending |
| Release / tag | pending | pending |
| Smoke test | pending | pending |

## Requirement coverage

<!-- Every `#### Scenario:` in the delta spec is an Acceptance Criterion and must
     appear here with the test that proves it. Requirement coverage is not code
     coverage: a green suite with an unmapped scenario means the criterion is
     unverified. -->

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| A docs-only branch pushes without the server-backed suites | test_preflight_release_gate / test_preflight_hook_cache / test_preflight_affected | pending |
| A change to the gate runs its own tests only | test_preflight_release_gate / test_preflight_hook_cache / test_preflight_affected | pending |
| The release guide names the gate | test_preflight_release_gate / test_preflight_hook_cache / test_preflight_affected | pending |
| A manual run covers the push | test_preflight_release_gate / test_preflight_hook_cache / test_preflight_affected | pending |

## Permanent documentation updated

<!-- Mirror of proposal.md — Documentation Impact, confirmed at Gate 3.
     Reference the documents; do not restate their content. -->

| Document | Updated | Commit |
|----------|---------|--------|
| `CONSTITUTION.md` | no | pending |
| `CONSTITUTION-AGENT-CARD.md` | no | pending |
| `AGENTS.md` | no | pending |
| `.claude/rules/ai-agent-workflow.md` | no | pending |
| `.claude/rules/hooks.md` | no | pending |
| `docs/300-development/CI-PREFLIGHT.md` | no | pending |
| `docs/300-development/RELEASE.md` | no | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | #2493, this folder |
| 2 | Failing tests written, test cases designed | pending | pending |
| 3 | Suite green, coverage held, docs updated | pending | pending |
| 4 | CI green, review approved, no conflicts | pending | pending |
| 5 | Deployed, smoke test passed, Issue closed | pending | pending |

## Exceptions

None.
