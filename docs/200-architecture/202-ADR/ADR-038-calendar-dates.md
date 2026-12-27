# ADR-038: Calendar dates are LocalDate from the request to the column

**Status:** Accepted — 2026-12-27
**Date:** 2026-12-27
**Deciders:** Factory intent NOTA-7. Issue #2617. Use case CU05. Owner decision on the office zone: #1339.
**Related:** ADR-007 (Flyway), ADR-020 (OpenAPI), ADR-030 (Ports and Adapters)

## Context

With the server in Argentine time, Notaire can store the day before the one typed. Jackson reads `"2026-06-16"` into a `java.util.Date` as midnight UTC, which is 21:00 of the 15th in Buenos Aires, and a `@Temporal(DATE)` field keeps that day. A deed, a testimony or a sworn statement then carries a day nobody typed. Servers in UTC hide the fault. Issue #1339 corrected the web application; the server's part was left as a follow-up. The 26 columns concerned are already `DATE`.

## Decision

1. A date without a time is `LocalDate` from the request to the column. No layer converts it through a zone.
2. One strict parser (`uuuu-MM-dd`, `ResolverStyle.STRICT`) reads a JSON body, a query parameter and the submitted-document form. A time, a zone, a number, an array or an impossible day is refused with a 400 that names the field. Absent, `null` or empty means no date.
3. One `OfficeCalendar` gives "today" as the day in `America/Argentina/Buenos_Aires` of the instant from `ClockPort`.
4. The contract declares these fields as `format: date`. Only `DtoAuditRecord.date` stays `date-time`.
5. The HTTP gateways turn each date they read, in the old form or the new one, into `yyyy-MM-dd`.
6. Hibernate keeps its default mapping. No Flyway migration. No stored date is changed.

## Options considered

| Option | Cost | Quality | Functionality | Verdict |
|--------|------|---------|---------------|---------|
| `LocalDate`, a strict parser and one office calendar | One type through every layer | The rule is in the type, so no layer can apply a zone | The typed day is stored on every server | Accepted |
| Run every server in UTC | Depends on each installation | Hides the error | "Today" is still wrong after 21:00 | Rejected |
| Set Jackson's zone to Buenos Aires and keep `Date` | Small change | Breaks as soon as the server's zone is another one | Still accepts times | Rejected |
| Jackson's own `LocalDate` reading | Small change | Accepts some texts with a time, numbers and arrays | A wrong day can still be stored | Rejected |
| Accept the old form in the API for a while | Two parsers | A moment without its zone does not say which day was typed | Guessing is less safe than refusing | Rejected |
| Clean the dates in each form | Six forms today, and the next one forgets | The gateway is one place per resource | Same screens | Rejected |

## Consequences

- A client that sends a date with a time now gets a 400. This is an intended contract break.
- A page loaded before the update can hold an old value and gets a 400 until it is reloaded. Nothing is saved.
- Dates already stored a day early stay as they are. Listing them is a later intent.
- Real moments (audit records, sessions, account locks) stay as they are.
- A new date-only field declared as a moment fails `CalendarDateDeclarationTest` and is named.

## Security

No new route and no change to who may write a date. A malformed date does not echo the value or a parser name (T1). A date read leniently cannot become another legal day (T2).

## Operational and testing

PostgreSQL tests set the JVM zone, drop pooled connections and read the stored day as text by SQL. The end-to-end suite runs in UTC and in Buenos Aires time. After an update, the operator saves a record with a known date and reads the same day back.
