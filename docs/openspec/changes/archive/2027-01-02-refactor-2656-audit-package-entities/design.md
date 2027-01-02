> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

`AuditAspect` is the only class of `com.licensis.notaire.audit` that uses the old
model. The R8 guard lists those three uses. It reads compiled classes, so it
cannot see an unused import. `UserCatalogPort.findAll` already returns domain
users in the same order as the repository. `findByName` is an exact match, so
it is not used.

## Goals / Non-Goals

**Goals:**

- No class of the audit package depends on the old business or repository packages.
- A test refuses those names in compiled classes and in source, with no exceptions.
- Audit records and API answers stay the same.

**Non-Goals:**

- Changing what is audited.
- Cleaning reports, start-up data or the persistence adapter.
- A new outbound port or an `AuditEvent` type.

## Decisions

Chosen: the aspect uses the existing `UserCatalogPort`, and the persistence
service offers one method in plain values.

Not chosen:

- A second method that calls `save` inside the service: a call inside the same
  object does not pass through Spring, so `REQUIRES_NEW` would not apply.
- Look the user up inside the service: that adds `UserRepository` to the
  service, a new R8 line, and moves the choice of user away from the
  repeated-read window.
- A new outbound port and an `AuditEvent` type: extra files for one caller and
  four values.
- A query that ignores capital letters: with two names that differ only in
  capital letters it could find another user than today.

The service names the user with `new User(userId)`. If Hibernate refuses that
as an unsaved object, the service uses `EntityManager.getReference`. It does
not inject `UserRepository`.

## Riesgos / Trade-offs

- The audit trail stops recording and nobody sees it, because the aspect turns
  every failure into a warning → scenarios 3 and 8 count the records on H2 and
  on PostgreSQL.
- A record names the wrong user → same lookup, same order; scenarios 3 and 4
  check the stored user.
- The password hash reaches the log, because the domain user is a record → the
  aspect logs only the name; scenario 6 checks the captured lines.
- Someone brings an old entity back through the R8 list → the new test does
  not read that list.

## Testing Strategy

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| No compiled class of the audit package depends on an old entity or repository | unit | `AuditPackageLegacyEntityTest::auditPackageDependsOnNoOldEntityOrRepository` |
| The R8 list lost its three AuditAspect lines | unit | `LegacyPackageArchitectureTest`, `model.test.mjs` |
| A source of the audit package names no old entity or repository | unit | `AuditPackageLegacyEntityTest::auditSourcesNameNoOldEntityOrRepository` |
| Every way of naming an old entity is reported | unit | `AuditPackageLegacyEntityTest::everyWayOfNamingAnOldEntityIsReported` |
| A create through the API writes exactly one record with its content | integration | `AuditFlowIntegrationTest::createWritesExactlyOneRecordWithItsContent` |
| The service records module, detail, date and user id | unit | `AuditRecordServiceTest::shouldSaveAndReturnRecord`, `shouldSaveRecord` |
| A name that differs only in capital letters names the stored user | unit | `AuditAspectTest::shouldNameTheStoredUserWhenOnlyCapitalLettersDiffer` |
| A people search holds no search term; a repeated list inside the window adds none | unit | `AuditPersonalDataReadTest` |
| A failed save or lookup leaves the answer and logs a warning | unit | `AuditAspectTest::shouldSwallowAuditFailuresWithoutThrowing`, `shouldLogAWarningWhenTheUserLookupFails` |
| Every way of reading a stored record keeps its JSON | integration | `AuditLogUserDateFilterIntegrationTest::everyWayOfReadingAStoredRecordKeepsItsJson` |
| A person read on PostgreSQL writes exactly one record | integration | `AuditPersonalDataReadPgIntegrationTest` |
| The write still opens its own transaction | unit | `AuditPersonalDataReadTest::shouldWriteTheAuditRowInItsOwnTransaction` |

- New unit tests: `AuditPackageLegacyEntityTest`; two cases in `AuditAspectTest`
- New integration tests: one case in `AuditFlowIntegrationTest`, one in
  `AuditLogUserDateFilterIntegrationTest`, and `AuditPersonalDataReadPgIntegrationTest`
- Coverage impact: two production classes change; the JaCoCo floor stays

## Regression Strategy

- Existing tests affected: `AuditAspectTest`, `AuditPersonalDataReadTest` and
  the two `AuditRecordServiceTest` classes change only in how they build the
  aspect and read the record. Every check stays.
- Full suite command: `mvn verify -pl backend-api`
- HTTP/Bruno API suite: `cd backend-api/api-test && npx @usebruno/cli run --env Development`
- Legacy paths at risk: the audit write on PostgreSQL (#1635) and the repeated
  list reads (#1664)

## Playwright Strategy

n/a - no UI surface. Screens and the audit JSON stay as they are.

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: none
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy (Gate 5): create a record through the API and read
  the audit log

## Rollback Strategy

- Revert safe: yes. No stored data, setting or schema changes.
- Database rollback: none needed
- Data written under the new behavior after revert: records of the same shape
- Blast radius if rollback is delayed: the audit package would keep using the
  old model

## Migration Plan

No staged rollout. Undo by reverting the pull request.

## Open Questions

- Docker may refuse the PostgreSQL test of scenario 8. Only
  `Tests run: 2, Skipped: 0` counts as a pass.
- Whether the committed `openapi.yaml` matches today's code is checked before
  the production change.
