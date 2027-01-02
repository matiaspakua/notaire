# The audit package no longer uses the old business entities, and a test keeps it so

Issue: #2656 (factory intent NOTA-26). Refs #2351, which stays open. Use case: CU76.
OpenSpec Gate 1 change, to be seeded by the build: `refactor-2656-audit-package-entities`.

## Why

`AuditAspect` decides what the audit trail records. It is the only class of `com.licensis.notaire.audit` that still uses the
old model: `business.User`, `business.AuditRecord` and the old `UserRepository`. Issue #2351 asks for its removal. The R8
guard tolerates these three uses in its list, and it reads compiled classes, so it cannot see an unused import.

## What changes

- **`AuditAspect`** takes `UserCatalogPort` in place of `UserRepository`, and works with `domain.user.User`. It keeps the same
  lookup: all users, name compared without regard to capital letters, first match. The adapter behind the port reads the same
  `findAll()` in the same order, so the same user is found. `findByName` is not used: it is an exact match.
- **`AuditRecordService`**: `save(AuditRecord)` becomes `record(String module, String operationDetail, Date date, Integer userId)`.
  It returns nothing, so no entity is visible to the audit package. It builds the entity itself and keeps
  `@Transactional(propagation = REQUIRES_NEW)` and the comment that explains it (#1635). `AuditAspect` is the only production
  caller of `save`.
- **A new test about the audit package alone**, `AuditPackageLegacyEntityTest`, with no exception list. It has two parts:
  1. *Compiled classes:* no class of the package depends on `..notaire.business..` or `..notaire.repository..`.
  2. *Source files:* no `.java` file of the package names them by import (also static, wildcard or unused) or by full name in
     code. Comments do not count; `//` inside a text literal does not start a comment.

  Each failure names the class and the entity. Both parts fail when they find no class or no file to read.
- **The R8 list** goes from 460 to 457 lines with the shrink command. The typed `460` checks in `model.test.mjs` change by
  hand; every other count is regenerated.
- **Permanent specification** `hexagon-architecture-guard` gains one requirement: the audit package uses no old entity or
  repository, with no exceptions. `CHANGELOG.md` gets an entry under Changed (`Refs #2351`, `Refs #2656`).

Unchanged: what is audited, the API, the database, settings, and the reading side of `AuditRecordService`. ADR-013 and the
audit threat model were read: no sentence in them becomes untrue, so they are not edited.

### Build order

1. Gate 1: seed the OpenSpec change with `workspace/sdlc/seed-openspec-change.sh` (`--issue 2656`, CU76, `--branch factory/NOTA-26
   --create`), fill it from this record, validate with `openspec validate … --strict` (in `docs/`) and
   `workspace/sdlc/validate-sdlc-plan.sh`.
2. **Today's behaviour first**, on the old code: add the `keeps-passing` tests marked *new* below, and see them pass. Export
   the API contract once (step 7), to know whether the committed file matches before the change.
3. **Red:** `AuditPackageLegacyEntityTest`. It must fail on today's code and name `AuditAspect` with `User`, `AuditRecord` and
   `UserRepository`.
4. **Green:** the service method, then the aspect. Adapt the four existing unit test classes: only how they build the aspect and
   read the record. Every check stays.
5. Shrink the list: `mvn test -pl backend-api -Dtest=LegacyPackageArchitectureTest -Darchitecture.baseline=shrink`. The diff must
   be three removed lines and no added one.
6. Counts, in this order: `python3 workspace/sdlc/generate-repo-facts.py`; then in `architecture/likec4` `npm run generate`; then
   edit `model.test.mjs` and run `node --test scripts/model.test.mjs`. The new test files also move the number of test classes.
7. Once: `bash backend-api/tools/export-openapi.sh --maven`, then `git diff --exit-code backend-api/openapi/openapi.yaml`.
8. Once: the PostgreSQL test of scenario 8, with its command below. Record the "Tests run" and "Skipped" numbers.
9. Specification and changelog. Then `openspec archive refactor-2656-audit-package-entities --yes` in `docs/`, without a commit.

Steps 7 and 8 are long checks that the ordinary test run does not include: give each a limit of 10 minutes.

**One thing to watch.** The service names the user with `new User(userId)`, without reading it again. This was read, not run.
If Hibernate refuses it as an unsaved object, use `EntityManager.getReference(User.class, userId)` in the service. Do not
inject `UserRepository` there: that adds a line to the R8 list. The H2 test of scenario 3 shows which case holds.

### Engineering rules

Complexity S, so rules 2 and 3 apply; the rest is stated for the reviewer.

- **Hot path:** none is made faster. Each audited operation already reads all users, and still does.
- **Less code:** `save(AuditRecord)`, three imports in the aspect and three R8 lines go. Most added lines are tests.
- **Bugs to pin:** no open bug is fixed. Two fixed ones must stay fixed: the 500 on every audited read on PostgreSQL (#1635)
  and the repeated list reads (#1664).
- **Invariants:** an audited operation adds at most one record; a record names a stored user; a failed audit never changes the
  answer; the write opens its own transaction, in the method the aspect calls; the R8 list only shrinks.

## Acceptance scenarios

1. WHEN the architecture tests run THEN no class of `com.licensis.notaire.audit` depends on `com.licensis.notaire.business`, and
   the R8 list has lost its three `AuditAspect` lines and gained none.
2. WHEN a class of the audit package names Person, User or AuditRecord, by import (even unused) or by full name in code THEN one
   test fails and names the class and the entity, even if the R8 list holds that line.
3. WHEN a signed-in user creates a record through the API THEN exactly one audit record is added, with the same module, detail
   and user as before and the time of the operation.
4. WHEN the signed-in name differs from the stored one only in capital letters THEN the record names the stored user; and WHEN
   the name is unknown or nobody is signed in THEN no record is added.
5. WHEN a user searches people THEN the record holds no search term; and WHEN the same user lists people again inside the window
   THEN no record is added, while another user's list adds one.
6. WHEN the audit record cannot be saved, or its user cannot be looked up THEN the operation's answer is unchanged and a warning
   is logged.
7. WHEN the audit log is read as a list, by page with filters, by id and by user THEN status and JSON are the same as before,
   and the exported API contract has no difference.
8. WHEN a person is read by id on real PostgreSQL, also inside a read-only transaction THEN the answer is 200 and exactly one
   audit record is added; this test is run and not skipped.

## Test plan

Each scenario has one kind of proof, written straight after its number: the kit reads it only there. Tests marked *new* have proposed names.

- Scenario 1 [fails-then-passes]: `backend-api/src/test/java/com/licensis/notaire/architecture/AuditPackageLegacyEntityTest.java::auditPackageDependsOnNoOldEntityOrRepository`. *New.*
  With it, `LegacyPackageArchitectureTest` on the smaller list: it fails on a line that no longer applies and on a new one.
- Scenario 1 [fails-then-passes]: `architecture/likec4/scripts/model.test.mjs::the R8 baseline is the generated line count, not 652`. It expects 457.
- Scenario 2 [fails-then-passes]: `backend-api/src/test/java/com/licensis/notaire/architecture/AuditPackageLegacyEntityTest.java::auditSourcesNameNoOldEntityOrRepository`. *New.*
- Scenario 2 [fails-then-passes]: `backend-api/src/test/java/com/licensis/notaire/architecture/AuditPackageLegacyEntityTest.java::everyWayOfNamingAnOldEntityIsReported`. *New.*
  Sample source texts for each of the three entities: unused import, static import, full name in code, each
  reported with class and entity; a wildcard import, reported as the whole business package. Not reported: a name in a comment,
  the `User` of the domain package, `AuditRecordService`.
- Scenario 3 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/integration/AuditFlowIntegrationTest.java::createWritesExactlyOneRecordWithItsContent`. *New.*
  A POST to the management-statuses API: count plus one; exact module and detail as the old code writes them; the signed-in
  user; a time between the moments before and after the call.
- Scenario 3 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/unit/AuditRecordServiceTest.java::shouldSaveAndReturnRecord`.
- Scenario 3 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/service/unit/AuditRecordServiceTest.java::shouldSaveRecord`.
  Both read the saved entity with a captor and check the same module, detail and single save, and also date and user id.
  The docs test about English fixture names reads both files, so the other names in them stay.
- Scenario 4 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/unit/AuditAspectTest.java::shouldNameTheStoredUserWhenOnlyCapitalLettersDiffer`. *New.*
  With the existing `shouldSkipAuditWhenUserNotFound`, `shouldSkipAuditWhenNoActingUser`, `shouldSkipAuditWhenAnonymousUser`
  and `shouldNotTrustSpoofedHeaderWhenNoSecurityContext`.
- Scenario 5 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/unit/AuditPersonalDataReadTest.java`.
  The cases are `shouldWriteOneRowWithoutSearchTermsOnSearch`, `shouldWriteOneRowForRepeatedListReadsInsideTheWindow`,
  `shouldWriteANewRowAfterTheWindow` and `shouldNotSuppressAnotherUsersListRead`. `AuditPersonalDataReadIntegrationTest`
  stays unchanged and green.
- Scenario 6 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/unit/AuditAspectTest.java::shouldSwallowAuditFailuresWithoutThrowing`. It now also checks the warning.
- Scenario 6 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/unit/AuditAspectTest.java::shouldLogAWarningWhenTheUserLookupFails`. *New.*
  The log is captured with a `ListAppender` at DEBUG, and no captured line may hold the stored password hash.
- Scenario 7 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/integration/AuditLogUserDateFilterIntegrationTest.java::everyWayOfReadingAStoredRecordKeepsItsJson`. *New.*
  It compares the whole JSON of one stored record in strict mode: list, page with filters, by id, by user. The other tests
  of that class and `AuditRecordControllerTest` stay green. The export test of build step 7 is skipped in the ordinary run,
  so the reviewer also checks that the exported contract (openapi.yaml) is not in the diff and that the execution log holds
  the comparison.
- Scenario 8 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/integration/AuditPersonalDataReadPgIntegrationTest.java::readByIdWritesExactlyOneRecord`. *New.*
- Scenario 8 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/integration/AuditPersonalDataReadPgIntegrationTest.java::readByIdInsideAReadOnlyTransactionWritesExactlyOneRecord`. *New.*
  The class extends `BaseIntegrationTest` like its neighbours; this case wraps the request in a `TransactionTemplate` set to
  read-only. Command: `mvn test -pl backend-api -Ppg-integration -Dtest=AuditPersonalDataReadPgIntegrationTest`. Only
  "Tests run: 2, Skipped: 0" counts as a pass: without Docker the class is skipped and the build is still green.
- Scenario 8 [keeps-passing]: `backend-api/src/test/java/com/licensis/notaire/unit/AuditPersonalDataReadTest.java::shouldWriteTheAuditRowInItsOwnTransaction`. It now looks at `record`.

## Traceability

#2656, #2351 and CU76 → scenarios 1 to 8 → the tests above → one pull request with `Refs #2351` (the issue stays open) → the
full-system check as the last step. Undo: revert that pull request; there is no migration, setting or data change.

## Decision

**Chosen:** the aspect uses the existing `UserCatalogPort`, and the persistence service offers one method in plain values.

- *A second method that calls `save` inside the service:* refused. A call inside the same object does not pass through Spring, so
  `REQUIRES_NEW` on `save` would not apply.
- *Look the user up inside the service:* refused. It adds `UserRepository` to the service, a new R8 line, and it would move the
  choice of user away from the repeated-read window, which needs the stored name.
- *A new outbound port and an `AuditEvent` type, as #2351 suggests:* refused here. It adds files for one caller and four values.
- *A query that ignores capital letters:* refused here. With two names that differ only in capital letters it could find another
  user than today.

No ADR: this applies ADR-030 and ADR-013 and adds no component or contract.

## Threats

- *The audit trail stops recording and nobody sees it,* because the aspect turns every failure into a warning. Scenarios 3 and 8
  count the records on H2 and on PostgreSQL.
- *A record names the wrong user.* Same lookup, same order; scenarios 3 and 4 check the stored user.
- *The password hash reaches the log.* The domain user is a record, so printing it prints the hash. The aspect logs only the name;
  scenario 6 checks the captured lines.
- *Someone brings an old entity back through the R8 list.* The new test does not read that list.

## Write set

- `backend-api/src/main/java/com/licensis/notaire/audit/AuditAspect.java`
- `backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/audit/AuditRecordService.java`
- `backend-api/src/test/java/com/licensis/notaire/architecture/AuditPackageLegacyEntityTest.java`
- `backend-api/src/test/java/com/licensis/notaire/unit/AuditAspectTest.java`
- `backend-api/src/test/java/com/licensis/notaire/unit/AuditPersonalDataReadTest.java`
- `backend-api/src/test/java/com/licensis/notaire/unit/AuditRecordServiceTest.java`
- `backend-api/src/test/java/com/licensis/notaire/service/unit/AuditRecordServiceTest.java`
- `backend-api/src/test/java/com/licensis/notaire/integration/AuditFlowIntegrationTest.java`
- `backend-api/src/test/java/com/licensis/notaire/integration/AuditLogUserDateFilterIntegrationTest.java`
- `backend-api/src/test/java/com/licensis/notaire/integration/AuditPersonalDataReadPgIntegrationTest.java`
- `backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt`
- `architecture/likec4/scripts/model.test.mjs`
- `architecture/likec4/src/facts.c4`
- `architecture/likec4/generated/**`
- `github-page/lib/architecture-model.json`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/specs/hexagon-architecture-guard/spec.md`
- `docs/openspec/changes/audit-package-without-old-entities.md`
- `docs/openspec/changes/refactor-2656-audit-package-entities/**`
- `docs/openspec/changes/archive/*-refactor-2656-audit-package-entities/**`
- `CHANGELOG.md`

## Open questions

- [not blocking] Docker refused this stage ("permission denied" on its socket), so the PostgreSQL test of scenario 8 may not run in
  the build either. Then the build says so and leaves the scenario unproven; it does not count the skip as a pass. A person, or
  the full-system check, runs the command above before the merge.
- [not blocking] Whether the committed `openapi.yaml` matches today's code was not checked. If build step 2 shows a difference,
  that difference is older than this change: report it and compare the two exports with each other.

## What was taken from each reference

- r1: the goal, and its audit box only; the issue stays open. r15: the size of a slice, the guard seen failing first, `Refs`.
- r2, r3, r8, r25: the code above, the lookup order, the exact match of `findByName`, and the hash in the domain user.
- r4, r17: how R8 finds dependencies, what it cannot see, the three lines, the shrink command.
- r5, r13, r18: where the counts are typed and where they are generated.
- r6, r7: the checks that stay, and what is missing (capital letters, failed lookup, the warning).
- r9, r10: ports speak domain types, tests of today's behaviour first, no list line by hand.
- r11, r12: who is named and SR-07, SR-08, SR-10; they still hold.
- r14: the specification that gains the rule. r16: changes to what is recorded belong to NOTA-8; none is made here.
- r19: that class is out of scope. r20: the search description, which is not touched.
- r21, r22, r26: the four ways to read the log, the export that is skipped unless asked for, and the view that keeps the JSON.
- r23, r24: why a PostgreSQL test can be skipped in silence, and its profile.

Wiki pages used: none (those offered are runbooks for infrastructure alerts).

## For a later intent

- Find the acting user with one query instead of reading all users on every audited operation.
- ADR-013 and `docs/200-architecture/206-security/README.md` say that reads are not audited. That is untrue since #1635.
