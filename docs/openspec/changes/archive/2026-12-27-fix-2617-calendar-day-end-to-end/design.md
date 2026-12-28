> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

`java.util.Date` plus `@Temporal(DATE)` is filled by Jackson from `"2026-06-16"` as midnight UTC. With the JVM in `America/Argentina/Buenos_Aires` that instant is 21:00 of the previous day, and the entity keeps that day. The web application already recovers the stored day from the old answer form (#1339). The 26 columns are already `DATE`. Surefire runs with `TZ=UTC`, which hides the fault.

## Goals / Non-Goals

**Goals:**

- The day stored is the day sent, in every server zone.
- A date that carries a time or a zone, or that does not exist, is refused with a 400 that names the field.
- "Today" is the office's day in America/Argentina/Buenos_Aires.
- The contract declares these fields as `format: date`.

**Non-Goals:**

- Changing a stored date, or listing dates already stored a day early.
- Audit, session and lock moments.
- Another office zone, or how dates look in each language (#1355).

## Decisions

Chosen: `LocalDate` from the request to the column, a strict parser at the border (`uuuu-MM-dd`, `ResolverStyle.STRICT`) and one `OfficeCalendar` for "today" over `ClockPort`. The rule is in the type, so no layer can apply a zone. Recorded as ADR-038.

Not chosen:

- Run every server in UTC. It hides the error, depends on each installation, and leaves "today" wrong after 21:00.
- Set Jackson's zone to Buenos Aires and keep `Date`. It breaks as soon as the server's zone is another one, and still accepts times.
- Jackson's own `LocalDate` reading. It accepts some texts with a time, numbers and arrays; the tests of scenario 4 settle it.
- Accept the old form in the API for a while. A moment without its zone does not say which day was typed.
- Clean the dates in each form. The gateway is one place per resource.

Hibernate keeps its default mapping. `hibernate.type.java_time_use_direct_jdbc` is set only if the 2008-10-19 case fails.

## Riesgos / Trade-offs

- A page loaded before the update can hold an old value and gets a 400 naming the field until it is reloaded. Nothing is saved and no day moves.
- An outside client that sends a date with a time now gets a 400. This is an intended contract break, listed for `oasdiff` and noted in the CHANGELOG.
- Dates already stored a day early stay as they are.
- An old-form answer from a server in UTC+13 or UTC+14 does not say which day it means. The new form has no such case.

## Testing Strategy

Each test is written first and seen to fail for the reason given. Backend tests with a database extend `BaseIntegrationTest`. Without Docker they are skipped, and a skip is not a pass. The stored day is read as text by SQL.

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| The typed day is the stored day | integration / E2E | `DeedDateBuenosAiresPgIntegrationTest`; `TS-0161` |
| Every date keeps its day in four zones | integration | `CalendarDatesRoundTripPgIntegrationTest` |
| An empty optional date stays empty | integration | `CalendarDatesRoundTripPgIntegrationTest` |
| A date with a time or an impossible day is refused | integration / unit | `CalendarDateRejectionPgIntegrationTest`; `CalendarDayParserTest` |
| Three untouched saves keep the day | unit / E2E | gateway and `calendar-day-untouched-save.test.tsx`; `TS-0161` |
| The old form and the new form give one day | unit | `dates.test.ts` and one table test per gateway |
| A deed of the first of the month stays in that month | integration | `SwornStatementCalendarDaysPgIntegrationTest` |
| A range holds its first and last day | integration | `DateFiltersPgIntegrationTest` |
| A management opened after 21:00 keeps the office's day | integration / unit | `ManagementStartDateOfficeDayIntegrationTest`; `OfficeCalendarTest` |
| The suite passes in Buenos Aires and in UTC | E2E | the whole Playwright suite in both zones |
| A date-only field declared as a moment fails the check | unit | `CalendarDateDeclarationTest` |

- New unit tests: `CalendarDayParserTest`, `OfficeCalendarTest`, `CalendarDateDeclarationTest`, gateway tests, `dates.test.ts`.
- New integration tests: the six PostgreSQL classes above.
- Coverage impact: new tests cover the new parser, calendar and declaration check. The JaCoCo floor is raise-only.

## Regression Strategy

Tests that built a `Date` move to `LocalDate`. No assertion is weakened. The existing payment, substitution, expiration and report tests use H2 and stay in UTC; they are not the proof for another zone. `DtoAuditRecord.date` stays a moment.

- Existing tests affected: entity, mapper, controller and report tests that constructed `java.util.Date` for a calendar day.
- Full suite command: `mvn verify -pl backend-api`
- HTTP/Bruno API suite: `cd backend-api/api-test && npx @usebruno/cli run --env Development`
- Legacy paths at risk: none. `frontend-swing` is retired.

## Playwright Strategy

- Specs to add/update under `$NOTAIRE_TESTING_ROOT/e2e/tests/`: `TS-0161-deed-date-calendar-day.spec.ts`; `TS-0103` header; office-day helper where a test took "today" from the UTC day.
- Golden path covered: type 2026-06-16 on a deed, read it from the API and the page.
- Edge / error paths covered: three saves that do not touch the date, in Buenos Aires, Madrid and UTC browsers.
- Viewports: 320px (mobile) / 768px (tablet) / 1024px (desktop) as the existing suite already does.
- Command: `cd "$NOTAIRE_TESTING_ROOT/e2e" && npx playwright test` (`BASE_URL` defaults to `http://localhost:3000`)

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: `notaire-testing` merges first; `notaire` pins that commit after it. Until then the pull request in `notaire` runs the older suite, in UTC only.
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy (Gate 5): save a record with a known date and read the same day back.

## Rollback Strategy

- Revert safe: yes. Deploy the previous images.
- Database rollback: none needed. No data or schema changes.
- Data written under the new behavior after revert: dates stored as the typed day stay that day. The old backend brings the bug back for new writes.
- Blast radius if rollback is delayed: a date with a time is refused until the previous images are deployed. The new frontend also reads the old answers.

## Migration Plan

No staged data migration. Ship the backend and the frontend together. The frontend reads both answer forms during an update.

## Open Questions

- Which eleven e2e tests failed on 2026-12-26? Neither repository records it. Default: the whole suite in Buenos Aires time contains them and must pass.
- In which zone does the factory's full-system check run its stack? If only in UTC, the Buenos Aires run is proved by the zone legs of the `notaire-testing` workflow.
