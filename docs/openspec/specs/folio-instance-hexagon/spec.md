# folio-instance-hexagon Specification

## Purpose
TBD - created by archiving change refactor-1727-folio-instance-hexagon. Update Purpose after archive.
## Requirements
### Requirement: Folio instances are managed through domain-typed ports

The folio HTTP adapter MUST call inbound ports only. Use cases MUST own the in-use lock and deed-link protection. A folio is in use when it has a deed or its status is `Utilizado`.

#### Scenario: CRUD and search keep the wire contract

- **WHEN** a client creates, lists, searches, gets, updates, or deletes a folio
- **THEN** status codes and JSON fields match the pre-refactor contract, except a uniqueness or in-use refusal which answers 409 with `ErrorResponse`

#### Scenario: Utilizado cannot be modified or deleted except same-deed re-save

- **WHEN** a folio is Utilizado or linked to a deed and the client updates to another deed or deletes
- **THEN** the response is 409 with `ErrorResponse`

#### Scenario: linking a deed forces Utilizado

- **WHEN** create or update supplies a deedId
- **THEN** the folio is saved linked to that deed

#### Scenario: in-use endpoint reports Utilizado

- **WHEN** GET /{id}/in-use runs
- **THEN** inUse is true when the folio has a deed or its status is Utilizado

#### Scenario: controller has no persistence imports

- **WHEN** ArchUnit R1 runs after the slice
- **THEN** FolioController has no baseline edges to repository or business entities

#### Scenario: Twenty equal folio numbers at once

- **WHEN** 20 requests create the same folio number at once for one notary, year and protocol
- **THEN** one is saved and 19 answer 409

#### Scenario: Database refuses a duplicate folio number

- **WHEN** a duplicate folio number is written directly in the database
- **THEN** the database refuses it

#### Scenario: Linked folio is in use and cannot be deleted

- **WHEN** a folio has a deed, in any status and also inside a notebook
- **THEN** it reports in use and deleting it answers 409

