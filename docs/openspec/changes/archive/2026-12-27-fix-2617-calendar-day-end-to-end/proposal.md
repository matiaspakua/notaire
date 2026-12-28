# The date typed on a deed is the date stored, on every server and in every browser (#2617)

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.
> The full plan (scenarios, tests, write set, decision, threats) is the change record
> [`../../deed-date-is-the-day-typed.md`](../../deed-date-is-the-day-typed.md) (factory intent NOTA-7).

| Field | Value |
|-------|-------|
| GitHub Issue | #2617 |
| Use Case | CU05 – Preparar escritura |
| Branch | `factory/NOTA-7` |
| Gate 1 status | passed |

## Objetivo

With the server in Argentine time, Notaire can store the day before the one typed. Jackson reads `"2026-06-16"` as midnight UTC, which is 21:00 of the 15th in Buenos Aires, and a `@Temporal(DATE)` field keeps that day. A deed, a testimony or a sworn statement then carries a day nobody typed, and nobody is told. Servers in UTC hide the fault. Issue #1339 corrected the web application; the server's part was left as a follow-up.

## What Changes

- The 26 `DATE` columns stay `DATE`. The fields that carry them become `LocalDate` from the request to the column. No conversion through a zone is left.
- A date in a JSON body or a query parameter is `yyyy-MM-dd` text and a real day. A time, a zone, a number, an array or an impossible day such as `2026-02-30` gets a 400 that names the field, and nothing is saved. Absent, `null` or empty means no date. **BREAKING** for a client that sends a date with a time.
- Where the server fills in "today", it uses the day in `America/Argentina/Buenos_Aires` of the instant from `ClockPort` (owner decision on #1339).
- These fields, and `startDate`/`endDate` of `GET /api/v1/payments/date`, become `format: date` in `openapi.yaml`. Only `DtoAuditRecord.date` stays `date-time`.
- The HTTP gateways turn each date they read, in the old form or the new one, into `yyyy-MM-dd`, so an untouched or hidden value is sent back as the stored day.
- Date filters, due dates, substitution periods, the protocol index and both sworn statements (CU25, CU50) compare calendar days.
- `CalendarDateDeclarationTest` fails and names the field when a mapped `DATE` column is not a `LocalDate`, or when a new date-only field is declared as a moment in time.
- The end-to-end suite runs with server and browser in UTC and again in Buenos Aires time. `TS-0161` types a deed date and reads it back.

Unchanged: the database schema and the stored dates (no Flyway migration), real moments (`audit.date`, sessions, account locks), and how dates look on screen.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| The date typed on a deed is the date stored, on every server and in every browser | CU05, #2617 | Made explicit |
| Every date without a time is one calendar day, with no time zone conversion | CU05, #2617 | New |
| The office's day is the day in America/Argentina/Buenos_Aires | Owner decision on #1339 | Made explicit |
| A date that carries a time or a zone, or that does not exist, is refused and nothing is saved | #2617 | New |

## Capabilities

### New Capabilities

- `calendar-dates`: a date without a time is one calendar day from the form to the database and the reports. It takes in the requirement of the archived #1339 change, which was never made permanent.

### Modified Capabilities

- (none)

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | `LocalDate` on the 23 mapped date fields, strict parser, `OfficeCalendar`, 400 naming the field, OpenAPI `format: date` |
| `frontend` | yes | Gateways send and read `yyyy-MM-dd`; generated types follow the contract |
| `frontend-swing` | no | Retired |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | yes | The e2e suite of `notaire-testing` runs in UTC and in Buenos Aires time |

### Surface area

- Entities: Deed, Person, DeedManagement, History, Budget, Payment, Copy, SubmittedDocument, Substitution, TestimonyMovement, RegistrationDraft and their DTOs, ports and repositories
- Endpoints: every write and read that carries one of the 26 dates; `GET /api/v1/payments/date` query parameters. **BREAKING**: a date with a time or a zone is refused
- Database (Flyway `V{n}`): none. The 26 columns are already `DATE`. No stored date is changed
- Configuration / `.env`: none. The office zone is a constant
- Dependencies: none added

### Write set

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

### Architecture review

The rule is in the type: `LocalDate` from the request to the column, one strict parser at the HTTP border, and one `OfficeCalendar` for "today". Hibernate keeps its default mapping. No Flyway change. Recorded as ADR-038. LikeC4 is unchanged: no new container, route or store.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/202-ADR/ADR-038-calendar-dates.md` | New ADR: calendar days as `LocalDate`, strict parser, office zone |
| `docs/200-architecture/202-ADR/README.md` | Index row for ADR-038 |
| `docs/200-architecture/205-data-model/Diccionario de Datos.md` | The 26 `DATE` columns are calendar days, stored and read without a zone |
| `docs/100-business/102-use-cases/CU05 – Preparar escritura.md` | The date typed on a deed is the date stored |
| `docs/200-architecture/209-deployment/README.md` | The rule, and the operator's check after an update |
| `docs/300-development/303-testing/E2E-TEST-MAPPING.md` | `TS-0161` covers CU05 |
| `docs/openspec/specs/calendar-dates/spec.md` | New permanent specification, from this change's delta |
| `CHANGELOG.md` | Fixed: the typed day is stored. **BREAKING**: a date with a time is refused |

## Out of Scope

- Listing dates that may already be stored one day early, so the notary can review and correct each one
- The audit log filters by the office's day on every server (#1545, #2013)
- The history of a management keeps the time of each change (#946)
- No stored date is changed by this change
- Real moments in time, such as audit records, sessions and account locks, stay as they are
- How dates look in each language (#1355)
- An office time zone other than America/Argentina/Buenos_Aires
