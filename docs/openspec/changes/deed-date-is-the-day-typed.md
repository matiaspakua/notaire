# The date typed on a deed is the date stored, on every server and in every browser

Issue: NOTA-7 (GitHub issue #2617). Use case: CU05, Preparar escritura; the same rule holds in every other use
case with a date without a time.
OpenSpec Gate 1 change: `docs/openspec/changes/archive/2026-12-27-fix-2617-calendar-day-end-to-end/`.

## Why

With the server in Argentine time, Notaire can store the day before the one typed. The backend reads
`"2026-06-16"` into a `java.util.Date`, which is midnight in UTC: 21:00 of the 15th in Buenos Aires. The entity
then keeps the day the server's zone gives, 2026-06-15. A wrong day on a deed, a testimony or a sworn statement
is a legal error, and nobody is told. The unit tests run with `TZ=UTC`, which hides it.

The cause was read in the code; the first test of the build confirms it before anything is changed.

## What changes

- **One calendar day, everywhere.** The 26 columns are already `DATE`. The fields that carry them become
  `LocalDate` in entities, repositories, ports, use cases, records and DTOs. No conversion through a zone is left.
- **Strict input.** A date in a JSON body or a query parameter is `yyyy-MM-dd` text and a real day. Anything else
  (a time, a zone, a number, 2026-02-30) gets a 400 that names the field, and nothing is saved. Absent, `null` or
  empty means no date.
- **The office's day.** Where the server fills in "today", it uses the day in America/Argentina/Buenos_Aires
  (Owner decision, #1339), from the instant of the existing `ClockPort`.
- **The contract says it.** These fields and `startDate`/`endDate` of `GET /api/v1/payments/date` become
  `format: date` in `openapi.yaml`, and the frontend's types are generated from it.
- **The web application sends the day.** The HTTP gateways turn each date they read, in the old form or the new
  one, into `yyyy-MM-dd`, so a list, a form and an untouched or hidden value all hold the day that is sent back.
- **Filters and reports compare days**: payments, substitutions, due dates, protocol index, CU25 and CU50.
- **A check** fails and names the field when a new date-only field is declared as a moment in time.
- **E2e in two zones.** The suite runs with server and browser in UTC and again in Buenos Aires time.

Unchanged: the database schema and the stored dates (no Flyway migration), real moments (`audit.date`, sessions,
account locks), and how dates look on screen.

Out of scope: listing dates already stored a day early; the audit log by office day (#1545, #2013); the time of
each history change (#946); dates per language (#1355); another office zone.

This change is larger than the 400-line guide. One type goes through every layer, and half of it does not compile
or converts twice. The build order keeps each step reviewable.

### Build order

1. **Gate 1.** Seed `fix-2617-calendar-day-end-to-end` with `workspace/sdlc/seed-openspec-change.sh` (issue 2617,
   CU05, branch `factory/NOTA-7`) and fill it from this record. Its delta adds the permanent specification
   `calendar-dates`: the requirement of the archived #1339 change was never made permanent. Validate it with
   `openspec validate … --strict` (in `docs/`) and `workspace/sdlc/validate-sdlc-plan.sh`. No production code before.
2. **Red, the deed first.** `DeedDateBuenosAiresPgIntegrationTest`: default zone Buenos Aires, save a deed dated
   2026-06-16 through the API, read `CAST(deed_date AS VARCHAR)` by SQL. It must fail with 2026-06-15. If it fails
   for another reason, or passes, stop and correct the diagnosis in the execution log.
3. **Red, the rest.** The backend tests of the test plan. They go through HTTP and SQL, so they compile before and
   after the type change.
4. **Green, the type.** `LocalDate` from entity to controller, then the reports. Keep Hibernate's default mapping;
   set `hibernate.type.java_time_use_direct_jdbc` only if the 2008-10-19 case fails (that midnight does not exist in
   Buenos Aires).
5. **Green, strict input.** One parser (`uuuu-MM-dd`, `ResolverStyle.STRICT`), used by the HTTP JSON deserializer
   (Spring Boot 4 uses Jackson 3, `tools.jackson`), by the query parameters and by `SubmittedDocumentController`.
   The static Jackson 2 mappers used for `convertValue` need `JavaTimeModule`. `GlobalExceptionHandler` answers an
   unreadable body and a wrong parameter with the field's path, never with the parser's message.
6. **Green, today.** One `OfficeCalendar` (zone and `today()` over `ClockPort`) replaces each `new Date()` that
   means a day: `ManagementStatusLogService`, `ManagementOpsAdapter` (224, 282, 493), `RegistrationDraftService`,
   `HistoryOpsAdapter`, `TestimonyMovementService` (73, 94, 116, 145), `AuxiliaryProtocolController`,
   `ProcessPaymentService`, `UpcomingExpirationController`, `ReportDocumentFactory` (322). `JwtTokenService`,
   `AuditAspect`, `AuditRecordService` and the print time in `PdfBoxReportRenderer` are moments and stay.
7. **Contract.** Export `openapi.yaml` with `backend-api/tools/export-openapi.sh --maven`, generate the types with
   `npm run openapi:types`, and list the lines `oasdiff` prints in
   `accepted-breaking-changes.d/2617-calendar-dates.txt`.
   Only `DtoAuditRecord.date` stays `date-time`.
8. **Frontend.** Red then green for the gateways: deed, budget, payment, person, substitution, copy, management,
   external-entity-document, registration-draft. An empty date is sent as absent or `null`.
9. **E2e (notaire-testing).** `TS-0161`, the time zone in `playwright.config.ts` and in the workflow, and one
   office-day helper where a test takes "today" from the UTC day.
10. **Documents.** ADR-038 and its index, data dictionary, CU05, deployment guide with the operator's check, CHANGELOG.
11. **Last step of Green: archive without a commit.** In `docs/`, run
    `openspec archive fix-2617-calendar-day-end-to-end --yes`. The pre-push gate fails while the change is active;
    the factory commits.

### Engineering rules

- **Hot path (rule 1):** none. No measurement is added. Date queries keep their columns and indexes.
- **Less code (rule 2):** these go: the `toDate`/`toLocalDate` pairs in `UpcomingExpirationService`,
  `ManagementCaseSummaryService`, `SubmittedDocumentPersistenceAdapter` and `ReportDocumentFactory`; the `Date`
  overloads of `ReportLocaleFormats`; one of the two office-zone constants (`ReportLocaleFormats`, `ReportTheme`);
  `parseDate` of `SubmittedDocumentController`; defensive `Date` copies; per-form date clean-up the gateways replace.
- **Bugs to pin (rule 3):** the deed stored a day early (scenario 1); the management opened after 21:00 with the next
  day's date (scenario 9); the raw old value sent back untouched by deeds, budgets, payments, substitutions,
  external documents and, hidden, by people (scenario 5).
- **Invariants (rule 4).** `docs/INVARIANTS.md` does not exist here, so none is reserved. They are proved by tests:
  1. The day stored is the day sent, in every server zone.
  2. The day in the API is the day in the database.
  3. A rejected date changes nothing.
  4. A range holds its first and last day, and no day outside it.
  5. The office's day depends only on the instant, never on the server's zone.
  6. Every `DATE` column with a mapped field is a `LocalDate`, and is `format: date` in the contract.

## Acceptance scenarios

1. WHEN a deed is saved with the date 2026-06-16 on a server in Buenos Aires time THEN the database, the API and the deeds page all give 2026-06-16.
2. WHEN any of the 26 dates is saved and read on a server in Buenos Aires, UTC, Madrid or UTC+14 THEN the day is the same, also for 2024-02-29 and 2008-10-19.
3. WHEN a record is saved and read with an optional date left empty THEN the date is still empty.
4. WHEN a date with a time or a zone, or an impossible one such as 2026-02-30, is sent THEN the API answers 400 naming the field AND the record stays unchanged.
5. WHEN a record with a stored date is opened and saved three times without touching the date, in a browser in Buenos Aires, Madrid or UTC, THEN the day has not moved.
6. WHEN the web application reads an answer in the old form or in the new one THEN it shows the same stored day.
7. WHEN the CU25 and CU50 statements are made on a server in Buenos Aires with a deed dated 2026-06-01 THEN June lists it AND May does not.
8. WHEN payments on several days are filtered by a date range THEN the first and the last day are included AND no day outside it is.
9. WHEN a management is opened at 22:00 in Buenos Aires on a server in UTC THEN its start date is that day in Buenos Aires and not the next one.
10. WHEN the end-to-end tests run with the server and the browser in Buenos Aires time THEN the eleven tests that failed on 2026-12-26 pass AND the whole suite still passes in UTC.
11. WHEN a new date-only field is declared as a moment in time and the checks run THEN they fail and name the field.

## Test plan

Each test is written first and seen to fail for the reason given. Backend tests with a database extend
`BaseIntegrationTest` (PostgreSQL and Flyway in Docker). Without Docker they are skipped, and a skip is reported as
a skip, never as a pass. A zone test sets the JVM's default zone, drops pooled connections and always restores the
zone. The stored day is read as text by SQL, never through a Java date. Surefire keeps `TZ=UTC`.

| Scenario | Test that proves it | Fails first because |
|---|---|---|
| Scenario 1 | `DeedDateBuenosAiresPgIntegrationTest` (database and API); e2e `TS-0161` (deeds page) | 2026-06-15 is stored |
| Scenario 2 | `CalendarDatesRoundTripPgIntegrationTest`: 26 columns × 4 zones (UTC+14 is `Pacific/Kiritimati`) × 3 days. HTTP where a request carries the date, the entity otherwise, SQL for the three unmapped `testimonies` columns. The column list is compared with the `DATE` columns of the migrated schema | The day moves in Buenos Aires |
| Scenario 3 | Same class: each optional date absent, `null` and `""`, read back as SQL `NULL` and empty in the API; gateway tests send no empty text | `""` or the new parser is not handled yet |
| Scenario 4 | `CalendarDateRejectionPgIntegrationTest`: per writing endpoint, `2026-06-16T00:00:00Z`, `2026-06-16T22:00-03:00`, `2026-02-30`, `16/06/2026`, a number and an array; 400 with the field, row unchanged. Also the query parameters; `CalendarDayParserTest` for the parser alone | Dates with a time are accepted today |
| Scenario 5 | Gateway and page tests for deeds, budgets, payments, substitutions, external documents and people (hidden `birthDate`), old and new form; `TS-0161` opens and saves three times in Buenos Aires, Madrid and UTC browsers | The raw old value is sent back |
| Scenario 6 | `dates.test.ts` and one table test per gateway: old forms of servers in Buenos Aires, UTC and Madrid, and the new form, give one day | Gateways pass the raw value |
| Scenario 7 | `SwornStatementCalendarDaysPgIntegrationTest`, both statements in Buenos Aires time: 2026-06-01 in June and not in May, 2026-06-30 in June and not in July | The deed falls in May |
| Scenario 8 | `DateFiltersPgIntegrationTest`: payments on days before, first, inside, last and after, in the four zones; `payments-date-filter` in the frontend | The edges move in Buenos Aires |
| Scenario 9 | `ManagementStartDateOfficeDayIntegrationTest`: clock at 2026-06-17T01:00Z, server in UTC, start date 2026-06-16; `OfficeCalendarTest` for 02:59Z and 03:00Z in each server zone | The start date is 2026-06-17 |
| Scenario 10 | The whole Playwright suite with server and browser in Buenos Aires, and again in UTC | Date tests fail in Buenos Aires time |
| Scenario 11 | `CalendarDateDeclarationTest` in `architecture/`: every mapped `DATE` column is a `LocalDate`, every `date-time` in `openapi.yaml` is on a list of one (`DtoAuditRecord.date`). A bad sample of each kind must fail and be named | The fields are `Date` today |

Also covered by `DateFiltersPgIntegrationTest`, in Buenos Aires time: substitution periods (first and last day),
upcoming expirations and the protocol index. The existing payment, substitution, expiration and report tests use H2,
which can keep the zone it started with; they stay as they are, in UTC, and are not the proof for another zone. Tests
that build a `Date` move to `LocalDate`; no assertion is weakened.

The factory's gates run the suites and the full system with e2e. The build runs only the tests of the files it touches.

## Traceability

- Issue #2617 → CU05 → scenarios 1 to 11 → the tests above → commit and pull request made by the factory →
  e2e report in both zones.
- Specification: `docs/openspec/specs/calendar-dates/spec.md`, new, from the delta of the OpenSpec change. It takes in
  the requirement of `2026-10-11-fix-1339-calendar-dates`.
- Decision: ADR-038. Threats T1 to T4 → scenarios 4, 7 and 11.
- E2e: `TS-0161` → CU05, in the traceability files of `notaire-testing` and in `E2E-TEST-MAPPING.md`.
- Operator's check, in the deployment guide: after an update, save a record with a known date and read the same day
  back.
- Rollback: deploy the previous images. No data or schema changes, so nothing is undone in the database. The new
  frontend also reads the old answers. The old backend brings the bug back.

## Decision

**Chosen:** `LocalDate` from the request to the column, a strict parser at the border and one office calendar for
"today". The rule is in the type, so no layer can apply a zone. It is recorded as ADR-038.

| Not chosen | Reason |
|---|---|
| Run every server in UTC | It hides the error, depends on each installation, and leaves "today" wrong after 21:00 |
| Set Jackson's zone to Buenos Aires and keep `Date` | It breaks as soon as the server's zone is another one, and still accepts times |
| Jackson's own `LocalDate` reading | To my knowledge it accepts some texts with a time, numbers and arrays; the tests of scenario 4 settle it |
| Accept the old form in the API for a while | A moment without its zone does not say which day was typed; refusing is safer than guessing |
| Clean the dates in each form | Six forms today, and the next one forgets; the gateway is one place per resource |

## Threats

| Id | Threat | Control | Proof |
|---|---|---|---|
| T1 | A malformed date reveals parser or class names in the 400, or writes lines into the log | Fixed message with the field's path; the value is not echoed or logged | Scenario 4 checks the body and the log |
| T2 | A date read leniently becomes another legal day without notice | Strict parser, one for all inputs | Scenarios 2 and 4 |
| T3 | A deed falls out of a sworn statement at the edge of a month | Calendar days compared, no zone | Scenario 7 |
| T4 | A new field brings the fault back, or is hidden in the list of exceptions | The check names the field; the list has one entry and the test fixes its size | Scenario 11 |

The change opens no route and changes no permission.

Remaining risks:

- A page loaded before the update can hold an old value and gets a 400 naming the field until it is reloaded.
  Nothing is saved and no day moves.
- An outside client that sends a date with a time now gets a 400. This is an intended contract break: it is listed
  for `oasdiff`, noted in the CHANGELOG and needs the Owner's approval in review.
- Dates already stored a day early stay as they are.

## Write set

Paths without a prefix are in `notaire`; the others name their repository.

- `backend-api/src/main/java/com/licensis/notaire/adapter/**`
- `backend-api/src/main/java/com/licensis/notaire/application/**`
- `backend-api/src/main/java/com/licensis/notaire/business/**`
- `backend-api/src/main/java/com/licensis/notaire/config/**`
- `backend-api/src/main/java/com/licensis/notaire/domain/**`
- `backend-api/src/main/java/com/licensis/notaire/dto/**`
- `backend-api/src/main/java/com/licensis/notaire/repository/**`
- `backend-api/src/main/resources/application*`
- `backend-api/src/test/java/com/licensis/notaire/**`
- `backend-api/openapi/openapi.yaml`
- `backend-api/openapi/accepted-breaking-changes.d/2617-calendar-dates.txt`
- `frontend/src/types/**`
- `frontend/src/lib/dates.ts`
- `frontend/src/adapters/http/**`
- `frontend/src/app/dashboard/**`
- `frontend/src/tests/unit/**`
- `docs/openspec/changes/deed-date-is-the-day-typed.md`
- `docs/openspec/changes/fix-2617-calendar-day-end-to-end/**`
- `docs/openspec/changes/archive/*-fix-2617-calendar-day-end-to-end/**`
- `docs/openspec/specs/calendar-dates/spec.md`
- `docs/200-architecture/202-ADR/ADR-038-calendar-dates.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/205-data-model/Diccionario de Datos.md`
- `docs/200-architecture/209-deployment/README.md`
- `docs/100-business/102-use-cases/CU05 – Preparar escritura.md`
- `docs/300-development/303-testing/E2E-TEST-MAPPING.md`
- `CHANGELOG.md`
- `notaire-testing/e2e/playwright.config.ts`
- `notaire-testing/e2e/tests/**`
- `notaire-testing/.github/workflows/e2e.yml`
- `notaire-testing/tests/test_workflows_parse.py`
- `notaire-testing/docs/test-specs/**`
- `notaire-testing/COMPATIBILITY.md`

## Open questions

- [not blocking] Which eleven e2e tests failed on 2026-12-26? Neither repository records it. Default: the whole suite
  in Buenos Aires time contains them and must pass.
- [not blocking] In which zone does the factory's full-system check run its stack? If only in UTC, the Buenos Aires
  run is proved by the zone legs of the `notaire-testing` workflow, and the review must say which runs it saw.
- [not blocking] Three of the 26 columns (`testimonies.registration_date`, `pickup_date`, `book_entry_date`) have no
  field in the application. Default: prove them by SQL and add no field.
- [not blocking] `playwright-e2e.yml` in `notaire` pins `notaire-testing` by commit. Who moves the pin after that
  repository is merged? Until then the pull request in `notaire` runs the older suite, in UTC only.
- [not blocking] An old-form answer from a server in UTC+13 or UTC+14 does not say which day it means. Default: keep
  today's limit; the new form has no such case.
- [not blocking] Bug found, outside the criteria: `PUT /api/v1/managements/{id}` without `dateStart` moves the stored
  start date to today (`ManagementOpsAdapter.applyManagementRequest`, line 224). No screen calls it so. Default: not
  changed here; it needs its own issue.
- [not blocking] Does the Owner accept the contract break (a date with a time gets a 400)? The criteria ask for it;
  the approval belongs to the review.
