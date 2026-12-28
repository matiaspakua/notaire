# Deed numbers, folio numbers and a folio's deed stay unique and are never lost

Issue: NOTA-4 (GitHub issue #2614). Use cases: CU28, CU81, CU86, CU87.
OpenSpec Gate 1 change: `docs/openspec/changes/fix-2614-deed-and-folio-numbers-stay-unique/`, seeded as the first build
step and archived as the last.

## Why

The protocol is the official record of which deed has which number and which folio. Today the backend reads, decides and
then writes, and the database has no rule of its own. The code shows these holes:

- Two requests at once both find a deed number free, and both save it. The same holds for folio numbers, which no path
  checks at all.
- `DeedOpsAdapter.linkFolio` overwrites the deed of a folio that is taken and ignores a folio that does not exist.
- Editing a deed checks its number against the folio in the request, not against the folio it has.
- Linking a folio, or changing the notary, year or type of a linked one, never looks at deed numbers.
- `Folio.isInUse()` reads only the status text. A linked folio with another status can be deleted or given away, and
  putting a folio in a notebook overwrites that text.
- The next auxiliary number is the highest one plus one, read without a lock.

## What changes

- **The database decides.** It refuses a second deed with a folio under the same number, and a second folio with the
  same number, within one notary, year and protocol (principal or auxiliary).
- **Every write path obeys and gives the reason:** create and edit a deed, create, edit and delete a folio, link a
  folio, start an auxiliary deed, and change a folio type between protocols.
- **A folio is taken only while it is free.** Deed and folio are saved together or not at all.
- **A linked folio is in use whatever its status says.** `Utilizado` without a deed keeps its protection.
- **Auxiliary deeds started at once** get consecutive numbers, with no repeat and no gap.
- **The refusal is a 409** that names the number or folio. The three pages show it, in Spanish and in English, and keep
  what was typed.
- **Operators get** a migration that stops on existing duplicates and lists them, a read-only check to run before the
  upgrade, a page that says what to do with the result, and a rollback script.

Unchanged: the gap rule and its 400, the notary types principal deed numbers, the routes and the permissions.

Out of scope: correcting existing duplicates; automatic principal numbers; signed deeds; outdated deed screens;
releasing a folio linked by mistake; offering only free folios on the deeds page; editing deeds that have several folios;
notebook and registration draft numbers; alerts for missing folio numbers (#95).

Size: the change passes the advisory 400 lines of review, mostly in tests. It is not split, because the database rule
without the named refusal would show people a general conflict, and the refusal without the rule would not hold.

### Database rule (V56)

| Piece | What it does |
|---|---|
| `folios.deed_number`, `folios.is_auxiliary` | Copies of `deeds.number` and `folio_types.is_auxiliary`, so one row holds all that a rule needs. Not mapped in JPA |
| `BEFORE INSERT OR UPDATE` trigger on `folios` | Fills both copies. No writer has to know them, not even the previous backend version. The function sets its own `search_path` |
| Foreign keys `(fk_id_deed, deed_number)` → `deeds (id, number)` and `(fk_id_folio_type, is_auxiliary)` → `folio_types (id, is_auxiliary)`, both `ON UPDATE CASCADE` | Keep the copies true. An edited deed number or a changed folio type reaches the folios and is judged there |
| Check: `deed_number` is null exactly when `fk_id_deed` is null | A half-filled key would escape the foreign key |
| Unique index `uq_folios_protocol_number` on notary, year, `is_auxiliary`, number | Folio numbers |
| Exclusion constraint `ex_folios_protocol_deed_number`: equal notary, year, `is_auxiliary` and `deed_number`, different `fk_id_deed` | Deed numbers. Several folios of one deed stay legal (CU87, 1.2). Needs the extension `btree_gist` |

V56 first locks `deeds`, `folios` and `folio_types` against writes. A `DO` block then looks for duplicates and, if there
are any, raises `V56 aborted` with one line per row: kind, number, notary id, year, protocol, folio id and deed id. The
whole migration is one transaction, so an abort leaves schema and data as they were.

**Proven on aadf8b4f.** The design ran on PostgreSQL there, `btree_gist` on `boolean` and with `<>` and the trigger
during a cascade included. V56 has not changed since. See "Evidence on PostgreSQL" under the Test plan.

### Build order

**Steps 1 to 13 are built and on the branch. What is left is step 14.** The steps stay here as the record of the design.

1. **Gate 1.** Seed `fix-2614-deed-and-folio-numbers-stay-unique` with `workspace/sdlc/seed-openspec-change.sh` (issue
   2614, CU86, branch `factory/NOTA-4`). Write the deltas for the specs named under Traceability. Validate with
   `openspec validate fix-2614-deed-and-folio-numbers-stay-unique --strict` in `docs/` and
   `workspace/sdlc/validate-sdlc-plan.sh`. No production code before this passes.
2. **Red, reproductions first.** On PostgreSQL: 20 equal deed numbers at once (scenario 1), a folio given to a second
   deed (8), 20 auxiliary starts (13), and direct SQL duplicates (3). Record the failures. If one does not fail, stop and
   write that down. Then write V56 and make scenario 3 pass alone. If a piece of the design does not work, use the
   claims table from the Decision and record the change in ADR-041.
3. **Migration.** V56, `R56__protocol_number_rules.sql` with the header of the other rollback scripts, and
   `backend-api/tools/check-protocol-numbers.sql`: plain SQL, `BEGIN READ ONLY`, the same query as V56.
4. **Refusal.** `ProtocolNumberRule` in `domain/folio`: `DEED_NUMBER_TAKEN`, `FOLIO_NUMBER_TAKEN`, `FOLIO_TAKEN`,
   `FOLIO_IN_USE`. `ProtocolNumberConflictException` (extends `NotaireException`, 409) replaces
   `DuplicateDeedNumberException` and `FolioInUseException`. Its handler in `GlobalExceptionHandler` answers
   `ErrorResponse` with `details` (`rule`, `number`, `notaryId`, `year`, `protocol`) and writes one WARN line with the
   same five fields. Follow `BudgetRuleViolationException`.
5. **Guard.** One class, `ProtocolNumberGuard` in `adapter/out/persistence/folio`, behind a port the folio use case can
   call. Inside the caller's transaction it:
   1. reads the notary ids involved (old and new) and locks their `people` rows in ascending order;
   2. locks the folio row and reads it again; if its notary changed meanwhile, answers the existing optimistic-lock 409;
   3. checks the rules and refuses by name;
   4. writes and flushes. A violation of one of the two named constraints becomes the same refusal; any other database
      error passes on untouched. The constraint name is read from the driver's error fields, not from its text.

   | Path | Rule at stake |
   |---|---|
   | Create a deed with a folio (`DeedOpsAdapter.create`) | Folio exists (400 if not) and is free; number free; gap rule as today |
   | Edit a deed (`DeedOpsAdapter.update`) | Number free for the folio the deed **has**, not the one in the request |
   | Create or edit a folio (`FolioManagementService`) | Folio number free; not another deed's folio; deed number free in the new notary, year and type |
   | Delete a folio (`FolioManagementService.delete`) | Not linked and not `Utilizado`, read under the lock |
   | Start an auxiliary deed (`AuxiliaryProtocolService.startDeed`) | Folio free (409; 400 today); next number read under the lock |
   | Change a folio type's protocol (`FolioTypePersistenceAdapter`) | No clash of folio or deed numbers in the new protocol |

   `Folio.isInUse()` becomes "has a deed, or is `Utilizado`". A form that names no deed for a linked folio, or another
   one, is then refused by the check that `update` already has.
6. **Auxiliary number.** The highest number of that notary, year and protocol plus one, with the existing
   `findMaxNumberDeedByNotaryYearAndType`. It is read and saved in one transaction, so a failure gives the number back.
7. **Search by number.** `DeedRepository.findByNumber` returns a list: a number may repeat between notaries, years and
   protocols, and the search fails today when it does.
8. **Contract.** Declare first: 400 and 409 on `PUT /deeds/{id}`, 409 on `DELETE /folios/{id}`, on
   `POST /auxiliary-protocol/deeds`, all with `ErrorResponse`. `PUT /folio-types/{id}` already declares its 409. Export with
   `backend-api/tools/export-openapi.sh --maven`, then `npm run openapi:types`. If `oasdiff` reports a break (the folio
   409 body changes shape), list it in `backend-api/openapi/accepted-breaking-changes.d/2614-protocol-numbers.txt` for
   the Owner's approval.
9. **Frontend.** `lib/mutation-error.ts` also gives the pages the numbers in `details`; sentences in both message files.
   - Deeds and folios pages: show the sentence, mark the number or folio field, and load the folios again.
   - Folios page: a row is in use when it has a deed or is `Utilizado`.
   - Auxiliary page: after a refusal the dialog stays open with its text, and another free folio can be chosen in it.
     Today the folio is fixed, and closing the dialog loses the text.

   Use the existing form components and design tokens.
10. **E2e** in `notaire-testing`: `TS-0164` and `TS-0165`, following that repository's record.
11. **Documents.** The use cases, the data dictionary, `THREAT-MODEL-SYSTEM.md`, ADR-041 and its index, the operator page
    `PROTOCOL-NUMBERS-UPGRADE.md` linked from the deployment README, `E2E-TEST-MAPPING.md` and `CHANGELOG.md`. The
    LikeC4 model does not change: no container, component or relation is added.
12. **Counts.** After the last test file is added, run in `notaire` `python3 workspace/sdlc/generate-repo-facts.py`, which
    rewrites only the generated blocks of the SAD and the test plan, and
    `python3 -m unittest docs.tests.test_repo_facts`.
13. **Archive.** `openspec archive fix-2614-deed-and-folio-numbers-stay-unique --yes` in `docs/`, without a commit.

14. **Corrections after the first build.** Nothing else of the branch is built again.
    1. *A refusal never names number 0.* Found by reading, not by a run. When the constraint alone refuses a **new**
       folio, `translate` receives the id of a folio that was never stored, so it finds no folio, and
       `GlobalExceptionHandler` writes `0` for number, notary and year. It needs a writer that skips the lock on the
       notary, for example SQL by hand that renumbers a folio at the same moment. No duplicate is stored; the answer is
       wrong (criterion 18). Correct it so:
       - `translate` takes the folio being written instead of its id, and the deed number being written when there is
         one. Notary and year are read before the write, so nothing asks the database after the failure.
       - The handler leaves out a field it does not know. `details` is a free map in the contract and `number` is
         optional in `mutation-error.ts`, so neither changes.
       - The second `catch` in `FolioCatalogPersistenceAdapter.save` goes: `saveFolio` has already translated the error.
       - Limit that stays: for a folio **type** change the constraint does not say which folio clashed. The answer is 409
         with the rule and without a number.
    2. *The same paths on the full system.* A second test in `TS-0164`, described in the record of `notaire-testing`.
    3. *Sharper PostgreSQL tests* (the notes of the fourth review):
       - `ProtocolNumberRefusalPgIntegrationTest`: today the forced case switches the triggers off, and the guard still
         refuses first, so the constraint is never reached. Replace it: a second connection renumbers a folio and does
         not commit; the request starts and waits; the connection commits; the answer is 409 with number, notary and
         year. The same for a deed: with deeds 1, 2 and 3, SQL moves 1 to 4 while the request moves 2 to 4. Wait for the
         blocked request by reading `pg_locks`, with a time limit, and not by a fixed pause.
       - `ProtocolNumberMigrationGuardIntegrationTest`: the rows are equal, not only contained, after V56 and again after
         R56; the rows of the check and of the V56 message are equal as sets, in both directions.
       - `DeedNumberTakenPgIntegrationTest`: a folio type changed to the other protocol over HTTP, with the helper
         `ProtocolNumberHttp.putFolioType` that nobody calls yet, answers 409 and changes nothing.
    4. *Counts and release.* Step 12 again, and `python3 workspace/release/product_release.py --write`.

### Engineering rules

- **Hot path (rule 1): none.** A numbering write adds a row lock on its notary, a short read and two index checks. Only
  writes of the same notary wait for each other. Reads take no lock. No measurement is added.
- **Less code (rule 2).** These go: `DuplicateDeedNumberException`, `FolioInUseException` and its handler method,
  `findMaxAuxiliaryDeedNumber`, `calculateNextAuxiliaryNumber`, `DeedOpsAdapter.linkFolio`, and the folio lookup by
  request in `DeedService`, and `FolioRepository.findByNumber`, which nobody calls. The build reports lines added and
  removed.
- **Bugs become tests (rule 3).** Number saved twice at once; folio taken from its deed; missing folio ignored; deed left
  behind; number checked against the wrong folio; linked folio deleted; link lost by an old form; auxiliary number
  repeated; search by a repeated number fails; a refusal that names number 0 (step 14). Deeds with several folios stay as
  they are: see Open questions.
- **Invariants (rule 4).** The repository has no `docs/INVARIANTS.md`, so no number is reserved. ADR-041 states them:
  1. Two deeds with a folio never share notary, year, protocol and number.
  2. Two folios never share notary, year, protocol and number.
  3. The number and protocol copied on a folio always equal those of its deed and its type.
  4. The deed of a folio, once set, does not change and does not vanish.
  5. No deed exists because of a request that was refused.
  6. Auxiliary numbers given by the system to one notary and year have no gap.
  7. The migration and the check before it list the same rows.

  Step 14 adds one for the answer: a refusal names the real number or leaves it out, and never gives a made-up one.

  1 to 3 are proved by a property test: generated sequences of inserts, number edits, links and type changes with a fixed
  seed, written by SQL, with the three statements checked by query after each step.

## Acceptance scenarios

1. WHEN 20 requests create the same deed number at once, on 20 free folios of one notary, year and protocol, THEN one is saved AND 19 answer 409 AND none answers 500.
2. WHEN another path would repeat a taken deed number (edit the number, link a folio, change a linked folio's notary, year or type) THEN the answer is 409 AND nothing changes.
3. WHEN a duplicate deed or folio number is written directly in the database THEN the database refuses it.
4. WHEN 20 requests create the same folio number at once for one notary, year and protocol THEN one is saved AND 19 answer 409.
5. WHEN the same deed or folio number is used for another notary, another year or the other protocol, or a record is saved again unchanged, THEN it is accepted.
6. WHEN a deed number leaves a gap THEN it answers 400 without a justification AND is saved with one.
7. WHEN two deeds ask for one free folio at once THEN exactly one gets it AND the other answers 409 AND no deed is left behind.
8. WHEN any path links a folio of deed A to deed B THEN the answer is 409 AND the folio, A and B do not change.
9. WHEN a deed is created with a folio that does not exist, or linking fails, THEN the request is refused AND no deed is stored.
10. WHEN a folio has a deed, in any status and also inside a notebook, THEN it reports in use AND deleting it answers 409.
11. WHEN a folio is deleted and linked to a deed at the same time THEN only one of the two succeeds AND no deed points to a missing folio.
12. WHEN an old folio form is saved without the deed the folio now has THEN the answer is 409 AND the link stays.
13. WHEN 20 auxiliary deeds are started at once on 20 free auxiliary folios THEN all are saved with 20 different consecutive numbers.
14. WHEN starting an auxiliary deed fails THEN the next one gets the number the failed one would have had.
15. WHEN the migration runs on existing duplicates THEN it stops with a list of every duplicated row AND the schema and the data are as before.
16. WHEN the migration runs on clean data THEN it applies and keeps every row AND the rollback script removes the rules and keeps every row.
17. WHEN the check before the upgrade runs on existing duplicates THEN it lists the same rows as the migration AND changes nothing.
18. WHEN a write is refused THEN the answer names the taken number or folio AND it is logged with its numbering data AND other database errors keep their present answer.
19. WHEN a save is refused THEN the page shows the reason and keeps the typed data AND the person can correct the number or folio and save.

## Test plan

Each test is written first and seen to fail for the reason given. Tests named `*PgIntegrationTest` or
`*MigrationGuardIntegrationTest` run on PostgreSQL with Flyway in Docker. Without Docker they are skipped, and a skip is
reported as a skip, never as a pass. H2 has none of the V56 rules, so it proves nothing about them.

### Evidence on PostgreSQL

**There is no PostgreSQL result for `notaire` 9df181f6, and this plan does not claim one.** The stages have no Docker, so no
agent can make it. The last run is the hand run on aadf8b4f: 108 tests in 31 classes, 0 failed, 0 skipped, with the seven
protocol-number classes in it.

**Decision: the line does not wait for another hand run.** Each part of the proof stands on this:

| What | Evidence | State |
|---|---|---|
| V56, R56, the check script, the lock order, and the folio, auxiliary and folio type paths | Hand run on aadf8b4f. The production Java changed since then only in `DeedService.save` and in `translate` | Proven on aadf8b4f; step 14 changes only their error answer |
| `DeedService.save`: create and edit a deed (scenarios 1, 2, 5, 6, 7, 9) | The full-system check of the factory on the final commits. It runs on PostgreSQL, with the new test in `TS-0164`; `TS-0160` covers the gap of scenario 6 | Open until that check passes |
| An edit without a date answers 400 and changes nothing | `TS-0164`. `DeedNumberTakenPgIntegrationTest` has the case too, and it has never been recorded as run | Open until that check passes |
| `translate` and the handler (scenario 18) | `ProtocolNumberTranslationTest`, which needs no Docker | Open until step 14 is built |
| The PostgreSQL cases that step 14 adds or changes | None until someone runs the profile with Docker | Unproven, and reported so |

What this means for the later stages:

- A review names the commit each result comes from. For the first four rows it judges the evidence in the table; a
  missing hand run on the final commit is not a finding by itself. A failure in any of these checks is.
- The full-system check cannot reach the constraint behind the guard, because the guard refuses first. The unit test and
  the last row cover that branch.
- `ci.yml` runs the PostgreSQL profile on a version tag. That is the next certain run of the last row.

| Scenario | Test that proves it | Fails first because |
|---|---|---|
| Scenario 1 | `ProtocolNumberConcurrencyPgIntegrationTest`: 20 threads released together, over HTTP; rows counted by SQL. `TS-0164` sends 20 requests at once to the full system | More than one is saved |
| Scenario 2 | `DeedNumberTakenPgIntegrationTest`: one case per path, folio type change over HTTP included; rows compared before and after. `TS-0164`: a deed edited to a taken number | Linking and folio changes are accepted |
| Scenario 3 | `ProtocolNumberSchemaPgIntegrationTest`: SQL insert and update of both kinds, number edit on `deeds`, flag edit on `folio_types`; the property test of the invariants. Also the SQL check in `notaire-testing` | The database accepts all of them |
| Scenario 4 | `ProtocolNumberConcurrencyPgIntegrationTest` | All 20 are saved |
| Scenario 5 | `DeedNumberTakenPgIntegrationTest`: three scopes × two kinds, unchanged saves, a deed with two folios, and the search by a repeated number | The search fails; the rest guards against a rule that is too wide |
| Scenario 6 | Same class; `TS-0160` stays green | It passes today: it guards against a regression |
| Scenario 7 | `ProtocolNumberConcurrencyPgIntegrationTest`, several rounds; `TS-0164`, one round | Both are saved |
| Scenario 8 | `FolioLinkPgIntegrationTest`: create a deed, edit the folio, start an auxiliary deed; three statuses each | Creating a deed takes the folio; the auxiliary start answers 400 |
| Scenario 9 | Same class: unknown folio, and a link made to fail after the deed is written. `TS-0164`: unknown folio | An unknown folio is ignored and the deed is stored |
| Scenario 10 | `FolioUseCasesTest`: every status × with and without a deed. `FolioLinkPgIntegrationTest`: a linked folio put in a notebook | It reports free and is deleted |
| Scenario 11 | `ProtocolNumberConcurrencyPgIntegrationTest`: both orders, forced by holding the lock in one transaction | The delete ignores the new link |
| Scenario 12 | `FolioLinkPgIntegrationTest`: a form without a deed, statuses other than `Utilizado` | The save is accepted |
| Scenario 13 | `ProtocolNumberConcurrencyPgIntegrationTest`: 20 folios of one notary and year | Numbers repeat |
| Scenario 14 | `AuxiliaryNumberPgIntegrationTest`: a start that fails after the deed is written, then one that works; two notaries keep separate sequences | The separate sequences fail; the reuse guards against a regression |
| Scenario 15 | `ProtocolNumberMigrationGuardIntegrationTest`: migrate to V55, add two groups of each kind (one of three rows), run V56; compare the message, the schema and the rows | V56 does not exist |
| Scenario 16 | Same class: clean data, V56, row contents compared, R56, contents compared, a duplicate accepted again | V56 and R56 do not exist |
| Scenario 17 | Same class: the check script and the V56 message give the same set of rows; table contents equal before and after | The script does not exist |
| Scenario 18 | `ProtocolNumberRefusalPgIntegrationTest`: one refusal per rule, body and whole log captured, one line with the five fields and no name or deed text; a refusal forced through the constraint alone gives the same body. `ProtocolNumberTranslationTest` (new, in `unit/folio`, no Docker): each named constraint gives its rule and the number, notary and year of the folio being written, a new one included; any other error comes back as it was; no repository is called. `GlobalExceptionHandlerProtocolNumberTest`: another unique violation and a foreign key error answer as today, and an unknown field is left out, not 0 | No rule or number in the answer, no log line |
| Scenario 19 | `deeds-page-actions.test.tsx`, `folios-page-actions.test.tsx` and a new `auxiliary-protocol-page.test.tsx`: refusal shown in both languages, fields kept, corrected save sent. E2e `TS-0164` and `TS-0165` | The reason is English text only, and the auxiliary dialog cannot change folio |

`ProtocolNumberWritePathsArchitectureTest` fails and names the class when a class saves or deletes a folio, or saves a
deed's number, without the guard. A bad sample must be caught. `NotebookService` and `DeedSigningService` write neither
numbers nor links and are listed there with that reason.

Existing tests change where they name a removed class or method, where they expect 400 for a linked auxiliary folio, or
where their data repeats a number the rule now refuses. That data gets different numbers; no assertion is weakened. The
known ones are `AuxiliaryProtocolServiceTest`, both `DeedServiceTest`, `FolioUseCasesTest`, `FolioExceptionHandlerTest`
and `AuxiliaryProtocolStartDeedControllerTest`.

The factory's gates run the suites and the full system with e2e. The build runs only the tests of the files it touches. For
step 14, the two tests without Docker must fail before the correction, for the reason given in the step.

## Traceability

- Issue #2614 → CU28, CU81, CU86, CU87 → scenarios 1 to 19 → the tests above → commit and pull request made by the
  factory → e2e report.
- Specifications changed by the delta: `numeracion-escrituras`, `folio-vinculacion-escritura`, `folio-instance-hexagon`
  and `protocolo-auxiliar`.
- Earlier work kept: PR #942 and #2545 (numbering), #838 (folio link).
- Decision: ADR-041. Threats T1 to T7 → scenarios 1 to 4, 7, 8, 10 to 12, 15, 17 and 18.
- E2e: `TS-0164` → CU86 and CU87; `TS-0165` → CU28 and CU81.
- Order: `notaire` pins `notaire-testing` by commit. That repository merges first and the pin moves after it.
- Rollback: the previous images run on the new schema, because the trigger fills the new columns. `R56` is needed only to
  remove the rules.

## Decision

**Chosen:** rules in PostgreSQL over copies that PostgreSQL itself keeps true, and one guard in the application that locks
the notary first. The database gives the guarantee for every writer, SQL by hand included. The guard gives the named
answer, the auxiliary number without gaps, and one order of locks. Recorded as ADR-041 (the next free number today) with
its context, options and consequences.

**Chosen for the evidence:** the full-system check proves the paths changed after the hand run, and each result keeps the
name of its commit. The company asks for proof on the full system as the last step, that check runs on PostgreSQL, and it
runs again on every final commit. Not chosen: asking a person for one more hand run, because every later correction would
make it old again; and carrying the result of aadf8b4f over to 9df181f6, because the changed method is on the path of
six scenarios.

| Not chosen | Reason |
|---|---|
| Only a lock in the application | Direct writes and a forgotten path escape it, and criterion 3 asks for the database |
| Only database rules | They cannot say which number is taken in the person's language, nor number auxiliary deeds without gaps |
| A plain unique index on deed numbers | A deed may have several folios, so its number is legally repeated in `folios` |
| Notary, year and protocol as columns of `deeds` | A deed without a folio has none, and every folio change would have to rewrite the deed |
| A table of claimed numbers kept by triggers | More code, and a claim can outlive its deed. It is the fallback if step 2 disproves the design; it needs no extension |
| A trigger that looks for duplicates | Two transactions at once do not see each other's rows |
| A sequence for auxiliary numbers | A sequence does not give a number back after a failure |
| `SERIALIZABLE` transactions | Failures appear at commit and need a retry on every path |

## Threats

| Id | Threat | Control | Proof |
|---|---|---|---|
| T1 | Requests sent together give two deeds one number, or one folio two deeds | Database rules, and one lock per notary | Scenarios 1, 4, 7, 13 |
| T2 | The rule is avoided through another path: folio edit, type change, direct SQL | The rule sits on the table; the architecture test names a new writer | Scenarios 2, 3 |
| T3 | A folio is taken from its deed, unlinked or deleted, and the record of the deed is lost | In use follows the link; the row is locked before it is judged | Scenarios 8, 10, 11, 12 |
| T4 | A refusal shows SQL, names a wrong number, or a name or deed text reaches the log | Fixed sentences; five numbering fields only; an unknown one is left out | Scenario 18 |
| T5 | The upgrade hides or alters duplicates that already exist | It stops before any change and lists them; the check is read-only | Scenarios 15, 17 |
| T6 | Two writes wait for each other for ever | Locks always in the order notaries ascending, folio, deed | `ProtocolNumberConcurrencyPgIntegrationTest`: folios moved between two notaries in both directions at once, with a time limit |
| T7 | The trigger function runs with someone else's objects | Fixed `search_path`; it runs with the caller's rights | `ProtocolNumberSchemaPgIntegrationTest` reads both settings |

The change opens no route and changes no permission. A refusal tells a signed-in user that a number exists, which the
lists already show to the same users.

Remaining risks:

- A write waits while another one of the same notary runs. No lock timeout is set today and none is added.
- An owner of the database can still drop the rules.
- The PostgreSQL cases of step 14 can hold a mistake that shows only when the profile runs with Docker.
- `btree_gist` ships with the PostgreSQL images in use. A managed database must allow it; the operator page says how to
  check that before the upgrade.
- V56 blocks writes on three tables while it runs. The operator page says to upgrade outside office hours.

## Write set

Paths without a prefix are in `notaire`; the others name their repository.

- `backend-api/src/main/java/com/licensis/notaire/adapter/in/web/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/deed/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/folio/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/notebook/**`
- `backend-api/src/main/java/com/licensis/notaire/application/**`
- `backend-api/src/main/java/com/licensis/notaire/business/Folio.java`
- `backend-api/src/main/java/com/licensis/notaire/config/GlobalExceptionHandler.java`
- `backend-api/src/main/java/com/licensis/notaire/domain/folio/**`
- `backend-api/src/main/java/com/licensis/notaire/exception/**`
- `backend-api/src/main/java/com/licensis/notaire/repository/**`
- `backend-api/src/main/resources/db/migration/V56__protocol_number_rules.sql`
- `backend-api/src/main/resources/db/migration/R56__protocol_number_rules.sql`
- `backend-api/tools/check-protocol-numbers.sql`
- `backend-api/src/test/java/com/licensis/notaire/**`
- `backend-api/src/test/resources/**`
- `backend-api/openapi/openapi.yaml`
- `backend-api/openapi/accepted-breaking-changes.d/2614-protocol-numbers.txt`
- `frontend/src/types/**`
- `frontend/src/lib/mutation-error.ts`
- `frontend/src/hooks/**`
- `frontend/src/app/dashboard/deeds/**`
- `frontend/src/app/dashboard/administration/folios/**`
- `frontend/src/app/dashboard/protocol/auxiliary/**`
- `frontend/src/tests/unit/**`
- `frontend/messages/es.json`
- `frontend/messages/en.json`
- `docs/openspec/changes/deed-and-folio-numbers-stay-unique.md`
- `docs/openspec/changes/fix-2614-deed-and-folio-numbers-stay-unique/**`
- `docs/openspec/changes/archive/*-fix-2614-deed-and-folio-numbers-stay-unique/**`
- `docs/openspec/specs/**`
- `docs/100-business/102-use-cases/CU28 – Ingresar nuevos folios.md`
- `docs/100-business/102-use-cases/CU81 – Gestión de Trámites en Protocolo Auxiliar.md`
- `docs/100-business/102-use-cases/CU86 – Controlar Numeración Correlativa de Escrituras.md`
- `docs/100-business/102-use-cases/CU87 – Vincular Escritura a Folio y Copia a Testimonio.md`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/200-architecture/202-ADR/ADR-041-protocol-number-rules.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/205-data-model/Diccionario de Datos.md`
- `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md`
- `docs/200-architecture/206-security/threat-model/notaire-system.threat-dragon.json`
- `docs/200-architecture/206-security/threat-model/system.stride.yml`
- `docs/200-architecture/209-deployment/README.md`
- `docs/200-architecture/209-deployment/PROTOCOL-NUMBERS-UPGRADE.md`
- `docs/300-development/303-testing/**`
- `docs/tests/test_numbering_names_english.py`
- `github-page/lib/releases.json`
- `release/product-release.json`
- `CHANGELOG.md`
- `notaire-testing/.aisdlc/changes/deed-and-folio-numbers-stay-unique.md`
- `notaire-testing/e2e/tests/**`
- `notaire-testing/database/run.sh`
- `notaire-testing/database/checks/90_protocol_numbers.sql`
- `notaire-testing/docs/test-specs/**`
- `notaire-testing/tests/test_e2e_reliability.py`
- `notaire-testing/COMPATIBILITY.md`

## Open questions

- [not blocking] Do auxiliary deeds count per notary and year, or in one sequence for the whole office as today? Default:
  per notary and year, as the numbering specification and the uniqueness rule say. A notary whose auxiliary folios have
  no deed yet that year starts at 1.
- [not blocking] A deed without a folio is linked and its number leaves a gap. Must that be justified too? Default: no,
  only duplicates are refused at that moment, and the gap rule applies where it does today.
- [not blocking] May a new deed take a folio marked `Utilizado` that has no deed? Creating a deed allows it today, and
  editing the folio does not. Default: no, it is in use and answers 409.
- [not blocking] CU87 says a linked folio becomes `Utilizado`, but creating a deed with a folio leaves its status alone.
  Default: the status stays as it is; "in use" no longer depends on it.
- [not blocking] Editing a deed that has several folios fails today, because the backend expects one. The intent leaves
  such edits to another intent. Default: it still fails and changes nothing, and the database rule covers those deeds.
- [not blocking] Who moves the pin of `notaire-testing` in the workflows of `notaire` after that repository is merged?
  Until then `R56` is not in the list of known rollback scripts and the pinned database check reports it.
- [not blocking] Who runs the PostgreSQL profile on the final commit before release? Default: nobody has to for this
  intent; the profile runs on the version tag, and the review reports the cases of step 14 as unproven until then.
- [not blocking] Who regenerates the ERD from a database with V56? `generate_erd.py` needs one, and the stages have none.
  Until then the ERD and `Diccionario de Datos.md` leave out `folios.deed_number` and `folios.is_auxiliary`, which
  ADR-041 names. Default: the Owner, from the running stack, with both columns added to the dictionary again.
