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
| Issue | #2617 | in-progress |
| Use Case | CU05 – Preparar escritura | updated |
| Specification | `docs/openspec/changes/fix-2617-calendar-day-end-to-end/` | Gate 1 draft |
| Branch | `factory/NOTA-7` | created by the factory |
| Tasks | `tasks.md` | implementation and documents written; factory gates pending |
| Commits | — | pending |
| Pull Request | — | pending |
| CI run | — | pending |
| Merge commit | — | pending |
| Release / tag | — | pending |
| Smoke test | — | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| The typed day is the stored day | `DeedDateBuenosAiresPgIntegrationTest`; `TS-0161` | pending |
| Every date keeps its day in four zones | `CalendarDatesRoundTripPgIntegrationTest` | pending |
| An empty optional date stays empty | `CalendarDatesRoundTripPgIntegrationTest` | pending |
| A date with a time or an impossible day is refused | `CalendarDateRejectionPgIntegrationTest`; `CalendarDayParserTest` | pending |
| Three untouched saves keep the day | gateway tests; `calendar-day-untouched-save.test.tsx`; `TS-0161` | pending |
| The old form and the new form give one day | `dates.test.ts` and one table test per gateway | pending |
| A deed of the first of the month stays in that month | `SwornStatementCalendarDaysPgIntegrationTest` | pending |
| A range holds its first and last day | `DateFiltersPgIntegrationTest` | pending |
| A management opened after 21:00 keeps the office's day | `ManagementStartDateOfficeDayIntegrationTest`; `OfficeCalendarTest` | pending |
| The suite passes in Buenos Aires and in UTC | the whole Playwright suite in both zones | pending |
| A date-only field declared as a moment fails the check | `CalendarDateDeclarationTest` | pending |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/202-ADR/ADR-038-calendar-dates.md` | yes | pending |
| `docs/200-architecture/202-ADR/README.md` | yes | pending |
| `docs/200-architecture/205-data-model/Diccionario de Datos.md` | yes | pending |
| `docs/100-business/102-use-cases/CU05 – Preparar escritura.md` | yes | pending |
| `docs/200-architecture/209-deployment/README.md` | yes | pending |
| `docs/300-development/303-testing/E2E-TEST-MAPPING.md` | yes | pending |
| `docs/openspec/specs/calendar-dates/spec.md` | after archive | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | yes | this change folder |
| 2 | Failing tests written, test cases designed | yes | Red stage of NOTA-7 |
| 3 | Suite green, coverage held, docs updated | pending | factory gates |
| 4 | CI green, review approved, no conflicts | pending | — |
| 5 | Deployed, smoke test passed, Issue closed | pending | — |

## Exceptions

No exception was taken. PostgreSQL tests that need Docker are skipped only when Docker is not reachable; a skip is not a pass.
