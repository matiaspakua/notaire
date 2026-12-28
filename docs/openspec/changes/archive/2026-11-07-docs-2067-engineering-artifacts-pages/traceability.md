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
| Specification | `docs/openspec/changes/docs-2067-engineering-artifacts-pages/` | passed |
| Branch | `docs/2067_engineering-artifacts-pages` | created |
| Tasks | `tasks.md` | in progress |
| Commits | `8c62c268` (tests), `6cd01460` (docs and audit), `bda848cf` (artifacts page), `392181c0` (lifecycle figure and claims), archive commit | done |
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
| A reader looks for the threat model | artifacts.test.ts | passing |
| A use case is added | artifacts.test.ts | passing |
| Reduced motion | artifacts.test.ts | passing |
| Keyboard | artifacts.test.ts | passing |

## Permanent documentation updated

<!-- Mirror of proposal.md — Documentation Impact, confirmed at Gate 3.
     Reference the documents; do not restate their content. -->

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/300-development/DOCUMENTATION-AUDIT-2026-11.md` | no | pending |
| `docs/200-architecture/202-ADR/README.md` | no | pending |
| `docs/100-business/104-traceability/Matriz de Trazabilidad Requerimientos-Casos de Uso.md` | no | pending |
| `docs/100-business/101-requirements/SRS - Especificacion de Requerimientos.md` | no | pending |
| `docs/README.md` | no | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | #2067, this folder |
| 2 | Failing tests written, test cases designed | pending | pending |
| 3 | Suite green, coverage held, docs updated | pending | pending |
| 4 | CI green, review approved, no conflicts | pending | pending |
| 5 | Deployed, smoke test passed, Issue closed | pending | pending |

## Exceptions

None.
