# calendar-dates — delta

## Purpose

A date without a time is one calendar day from the form to the database and the reports, on every server and in every browser. Source: #2617, CU05; it takes in the requirement of the archived #1339 change.

## ADDED Requirements

### Requirement: The typed day is the stored day

The system SHALL store, return and show the calendar day that was typed, independently of the server and browser time zones. A date-only field SHALL travel as `yyyy-MM-dd`. The 26 `DATE` columns SHALL keep that type. No stored date SHALL be changed by this requirement.

#### Scenario: The typed day is the stored day

- **WHEN** a deed is saved with the date 2026-06-16 on a server in Buenos Aires time
- **THEN** the database, the API and the deeds page all give 2026-06-16

#### Scenario: Every date keeps its day in four zones

- **WHEN** any of the 26 dates is saved and read on a server in Buenos Aires, UTC, Madrid or UTC+14
- **THEN** the day is the same, also for 2024-02-29 and 2008-10-19

#### Scenario: An empty optional date stays empty

- **WHEN** a record is saved and read with an optional date left empty
- **THEN** the date is still empty

### Requirement: An unreadable date is refused

The system SHALL refuse a date that carries a time or a zone, or that does not exist, with a 400 that names the field. Nothing SHALL be saved. The 400 SHALL NOT echo the value or a parser name. Absent, `null` or empty SHALL mean no date.

#### Scenario: A date with a time or an impossible day is refused

- **WHEN** a date with a time or a zone, or an impossible one such as 2026-02-30, is sent
- **THEN** the API answers 400 naming the field and the record stays unchanged

### Requirement: An untouched date does not move

The web application SHALL send the stored day as `yyyy-MM-dd`, also for a date the user did not touch, and SHALL read an answer in the old form or in the new one as the same stored day.

#### Scenario: Three untouched saves keep the day

- **WHEN** a record with a stored date is opened and saved three times without touching the date, in a browser in Buenos Aires, Madrid or UTC
- **THEN** the day has not moved

#### Scenario: The old form and the new form give one day

- **WHEN** the web application reads an answer in the old form or in the new one
- **THEN** it shows the same stored day

### Requirement: Filters and statements compare calendar days

Date filters, due dates, substitution periods, the protocol index and both sworn statements (CU25, CU50) SHALL compare calendar days, with no zone conversion. A range SHALL include its first and last day.

#### Scenario: A deed of the first of the month stays in that month

- **WHEN** the CU25 and CU50 statements are made on a server in Buenos Aires with a deed dated 2026-06-01
- **THEN** June lists it and May does not

#### Scenario: A range holds its first and last day

- **WHEN** payments on several days are filtered by a date range
- **THEN** the first and the last day are included and no day outside it is

### Requirement: Today is the office's day

When the server fills in today's date, it SHALL use the day in America/Argentina/Buenos_Aires of the instant from the clock, never the server's own zone.

#### Scenario: A management opened after 21:00 keeps the office's day

- **WHEN** a management is opened at 22:00 in Buenos Aires on a server in UTC
- **THEN** its start date is that day in Buenos Aires and not the next one

### Requirement: The suite runs in two zones

The end-to-end tests SHALL run with the server and the browser in Buenos Aires time, and SHALL still pass in UTC.

#### Scenario: The suite passes in Buenos Aires and in UTC

- **WHEN** the end-to-end tests run with the server and the browser in Buenos Aires time
- **THEN** the eleven tests that failed on 2026-12-26 pass, and the whole suite still passes in UTC

### Requirement: A date-only field is declared as a calendar day

A check SHALL fail and name the field when a mapped `DATE` column is not a `LocalDate`, or when a new date-only field is declared as a moment in time. The only business `date-time` left in the contract SHALL be `DtoAuditRecord.date`.

#### Scenario: A date-only field declared as a moment fails the check

- **WHEN** a new date-only field is declared as a moment in time and the checks run
- **THEN** they fail and name the field
