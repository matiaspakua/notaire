# numeracion-escrituras Specification

## Purpose

Controls that the deed number assigned when preparing or signing a
deed is unique and consecutive within the corresponding protocol, year, and
notary (Escribano), with no unjustified gaps and no duplicates (CU86).
## Requirements
### Requirement: Validate the sequence when saving a deed
The system SHALL calculate the next expected consecutive number within
the protocol (principal or auxiliary), year, and notary (Escribano) of the deed, and
compare the proposed number with that sequence before saving.

#### Scenario: The number matches the expected sequence
- **WHEN** a deed is saved whose number matches the expected sequence
  for its protocol, year, and notary (Escribano)
- **THEN** the system saves the deed as usual

### Requirement: Reject duplicate numbers
The system SHALL reject saving a deed whose number was already
used by another deed of the same protocol, year, and notary (Escribano).
The database SHALL refuse a second deed with a folio under that number.
Every path that would repeat it SHALL answer HTTP 409 with the standard
`ErrorResponse`, `details.rule = DEED_NUMBER_TAKEN` and the taken number.
A refused write SHALL change nothing.

#### Scenario: Number already used
- **WHEN** saving a deed is attempted with a number already used by another
  deed of the same protocol, year, and notary (Escribano)
- **THEN** the system rejects the save and reports the duplicate number

#### Scenario: Twenty equal deed numbers at once
- **WHEN** 20 requests create the same deed number at once, on 20 free folios of one notary, year and protocol
- **THEN** one is saved, 19 answer 409 and none answers 500

#### Scenario: Other paths that would repeat a taken deed number
- **WHEN** another path would repeat a taken deed number (edit the number, link a folio, change a linked folio's notary, year or type)
- **THEN** the answer is 409 and nothing changes

#### Scenario: Database refuses a duplicate deed number
- **WHEN** a duplicate deed number is written directly in the database
- **THEN** the database refuses it

#### Scenario: Same deed number for another notary, year or protocol
- **WHEN** the same deed number is used for another notary, another year or the other protocol, or a record is saved again unchanged
- **THEN** it is accepted

#### Scenario: Gap without justification still 400
- **WHEN** a deed number leaves a gap
- **THEN** it answers 400 without a justification and is saved with one

#### Scenario: Refusal names the number and is logged
- **WHEN** a write is refused because a deed number is taken
- **THEN** the answer names the taken number and it is logged with its numbering data

#### Scenario: Page shows the reason and keeps typed data
- **WHEN** a save is refused on the deeds page
- **THEN** the page shows the reason and keeps the typed data and the person can correct the number or folio and save

### Requirement: Require a justification for a numbering gap
The system SHALL require a recorded justification when the proposed
number leaves a gap against the expected sequence, and SHALL store
that justification with the deed.

#### Scenario: Gap without a justification
- **WHEN** saving a deed is attempted whose number leaves a gap
  against the expected sequence, without a justification
- **THEN** the system rejects the save and asks for the justification of the
  gap

#### Scenario: Gap with a justification
- **WHEN** a deed is saved whose number leaves a gap against the
  expected sequence, with a justification (for example,
  a voided deed or "no pasó")
- **THEN** the system saves the deed together with the recorded
  justification

### Requirement: Protocolo Auxiliar numbering is independent of Protocolo Principal
The system SHALL check the sequence of Protocolo Auxiliar
independently from that of Protocolo Principal.

#### Scenario: A Protocolo Auxiliar deed does not affect Protocolo Principal numbering
- **WHEN** a deed is saved on a Protocolo Auxiliar folio
- **THEN** the system calculates and validates its sequence only against
  other Protocolo Auxiliar deeds of the same year and notary (Escribano), without
  considering the Protocolo Principal numbering

### Requirement: A folio-linked create runs numbering validation before save

The system MUST copy the folio id from a create command onto the deed before
saving it, so duplicate and gap checks see that folio. The system MUST NOT
store the deed when those checks reject the number.

#### Scenario: Duplicate number on a folio-linked create

- **WHEN** a client creates a deed whose number is already used in the folio's protocol, year and notary, and the request includes that folio id
- **THEN** the system rejects the create and does not store a second deed with that number

### Requirement: Migration and pre-upgrade check list existing duplicates

The system SHALL stop V56 when existing data already repeats a deed or folio number, list every duplicated row, and leave schema and data as they were. The read-only check before the upgrade SHALL list the same rows and change nothing.

#### Scenario: Migration stops on duplicates
- **WHEN** the migration runs on existing duplicates
- **THEN** it stops with a list of every duplicated row and the schema and the data are as before

#### Scenario: Clean migration and rollback keep every row
- **WHEN** the migration runs on clean data
- **THEN** it applies and keeps every row and the rollback script removes the rules and keeps every row

#### Scenario: Pre-upgrade check lists the same rows
- **WHEN** the check before the upgrade runs on existing duplicates
- **THEN** it lists the same rows as the migration and changes nothing

