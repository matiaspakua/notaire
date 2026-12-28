# folio-vinculacion-escritura — delta

## MODIFIED Requirements

### Requirement: Reject linking a folio that is already in use
The system SHALL reject linking a folio to a deed when that folio is
already linked to another deed, whatever its `status` says, or when it is
marked `Utilizado`. The refusal SHALL answer HTTP 409 with the standard
`ErrorResponse` and `details.rule`. A folio that does not exist SHALL
refuse the request and store no deed. A folio is taken only if it is still
free when it is written.

#### Scenario: Folio already linked to another deed
- **WHEN** linking a folio to a deed is attempted and that folio is linked to a different deed
- **THEN** the system rejects the request with `409 Conflict` and the folio does not change

#### Scenario: Link the same folio to the same deed again
- **WHEN** a folio is edited with the same `deedId` it was already
  linked to
- **THEN** the system accepts the request without an error (it is not a conflict;
  it is an idempotent update)

#### Scenario: Two deeds ask for one free folio at once
- **WHEN** two deeds ask for one free folio at once
- **THEN** exactly one gets it and the other answers 409 and no deed is left behind

#### Scenario: Folio of deed A is not given to deed B
- **WHEN** any path links a folio of deed A to deed B
- **THEN** the answer is 409 and the folio, A and B do not change

#### Scenario: Missing folio stores no deed
- **WHEN** a deed is created with a folio that does not exist, or linking fails
- **THEN** the request is refused and no deed is stored

#### Scenario: Delete and link at the same time
- **WHEN** a folio is deleted and linked to a deed at the same time
- **THEN** only one of the two succeeds and no deed points to a missing folio

#### Scenario: Old form without the deed keeps the link
- **WHEN** an old folio form is saved without the deed the folio now has
- **THEN** the answer is 409 and the link stays
