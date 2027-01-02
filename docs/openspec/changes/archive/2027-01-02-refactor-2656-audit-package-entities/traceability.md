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
| Issue | #2656 | open |
| Use Case | CU76 | exists |
| Specification | `docs/openspec/changes/refactor-2656-audit-package-entities/` | Gate 1 passed |
| Branch | `factory/NOTA-26` | created from the factory base |
| Tasks | `tasks.md` | in progress |
| Commits | see branch | pending |
| Pull Request | — | pending |
| CI run | — | pending |
| Merge commit | — | pending |
| Release / tag | — | pending |
| Smoke test | — | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| No compiled class of the audit package depends on an old entity or repository | `AuditPackageLegacyEntityTest::auditPackageDependsOnNoOldEntityOrRepository` | passing |
| The R8 list lost its three AuditAspect lines | `LegacyPackageArchitectureTest`, `model.test.mjs` | passing |
| A source of the audit package names no old entity or repository | `AuditPackageLegacyEntityTest::auditSourcesNameNoOldEntityOrRepository` | passing |
| Every way of naming an old entity is reported | `AuditPackageLegacyEntityTest::everyWayOfNamingAnOldEntityIsReported` | passing |
| A create through the API writes exactly one record with its content | `AuditFlowIntegrationTest::createWritesExactlyOneRecordWithItsContent` | passing |
| The service records module, detail, date and user id | `AuditRecordServiceTest::shouldSaveAndReturnRecord`, `shouldSaveRecord` | passing |
| A name that differs only in capital letters names the stored user | `AuditAspectTest::shouldNameTheStoredUserWhenOnlyCapitalLettersDiffer` | passing |
| A people search holds no search term; a repeated list inside the window adds none | `AuditPersonalDataReadTest` | passing |
| A failed save or lookup leaves the answer and logs a warning | `AuditAspectTest::shouldSwallowAuditFailuresWithoutThrowing`, `shouldLogAWarningWhenTheUserLookupFails` | passing |
| Every way of reading a stored record keeps its JSON | `AuditLogUserDateFilterIntegrationTest::everyWayOfReadingAStoredRecordKeepsItsJson` | passing |
| A person read on PostgreSQL writes exactly one record | `AuditPersonalDataReadPgIntegrationTest` | not run: Tests run: 2, Skipped: 2 (Docker socket not permitted) |
| The write still opens its own transaction | `AuditPersonalDataReadTest::shouldWriteTheAuditRowInItsOwnTransaction` | passing |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/openspec/specs/hexagon-architecture-guard/spec.md` | yes | — |
| `docs/200-architecture/201-SAD/sad.md` | yes | — |
| `docs/300-development/303-testing/TEST-PLAN.md` | yes | — |
| `CHANGELOG.md` | yes | — |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | this change folder |
| 2 | Failing tests written, test cases designed | yes | `AuditPackageLegacyEntityTest` failed on the old code and named AuditAspect with User, AuditRecord and UserRepository |
| 3 | Suite green, coverage held, docs updated | pending | named classes passed; PostgreSQL class skipped; factory runs the full suite |
| 4 | CI green, review approved, no conflicts | <!-- --> | <!-- --> |
| 5 | Deployed, smoke test passed, Issue closed | <!-- --> | <!-- --> |

## Exceptions

The factory commits, pushes and opens the pull request. This stage does not.
