# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.
> This is the change's ledger. It is created during planning with the upstream
> links filled in, and completed as the change moves through the gates. Rows below
> Tasks stay `pending` until the corresponding step actually happens — never
> pre-fill them.

## Chain

```
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #<!-- number --> | <!-- open / in-progress / closed --> |
| Use Case | CU77 – Operations Monitoring and Incident Management | exists |
| Specification | `docs/openspec/changes/fix-1707-obs-dashboard-wiring/` | passed |
| Branch | `cursor/obs-dashboards-quality-8563` | created |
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
| Extend path is configured | ObsDashboardWiringTest | passing |
| Queries file is extend-query format | ObsDashboardWiringTest | passing |
| Cache hit ratio | ObsDashboardWiringTest | passing |
| Tag and panels | ObsDashboardWiringTest | passing |
| Dashboard and Homer | ObsDashboardWiringTest | passing |
| Compose environment | ObsDashboardWiringTest | passing |

## Permanent documentation updated

<!-- Mirror of proposal.md — Documentation Impact, confirmed at Gate 3.
     Reference the documents; do not restate their content. -->

| Document | Updated | Commit |
|----------|---------|--------|
| `infra/MODULE.md` | no | pending |
| `infra/docs/DEFINITION.md` | no | pending |
| `infra/docs/OPERATION.md` | no | pending |
| `docs/200-architecture/207-monitoring/README.md` | no | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | #1707, this folder |
| 2 | Failing tests written, test cases designed | pending | pending |
| 3 | Suite green, coverage held, docs updated | pending | pending |
| 4 | CI green, review approved, no conflicts | pending | pending |
| 5 | Deployed, smoke test passed, Issue closed | pending | pending |

## Exceptions

None.

- Implementation commits: `32e3af46` (+ archive follow-up)
