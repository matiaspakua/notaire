# protocolo-auxiliar — delta

## MODIFIED Requirements

### Requirement: Start a Protocolo Auxiliar deed with its own numbering
The system SHALL start a Protocolo Auxiliar deed on an available auxiliary
folio (`POST /api/v1/auxiliary-protocol/deeds` with `idFolio`), assigning
the next consecutive number of that notary, year and Protocolo Auxiliar,
independent of Protocolo Principal numbering. Concurrent starts SHALL each
get their own next number, with no repeat and no gap. A taken folio SHALL
answer 409. A start that fails SHALL give the number back.

#### Scenario: Start an auxiliary deed on an available folio
- **WHEN** a Protocolo Auxiliar deed is started with an available auxiliary
  `idFolio`
- **THEN** the system creates the deed, assigns the next consecutive
  Protocolo Auxiliar number, and links it to the chosen folio

#### Scenario: Attempt to start a deed when no auxiliary folio is available
- **WHEN** starting a Protocolo Auxiliar deed is attempted and no auxiliary
  folio is available
- **THEN** the system rejects the request, reports the lack of folios, and
  creates no deed

#### Scenario: Protocolo Auxiliar numbering is independent of Protocolo Principal
- **WHEN** a new Protocolo Auxiliar deed is started and numbered deeds
  already exist in Protocolo Principal
- **THEN** the assigned consecutive number continues the Protocolo Auxiliar
  sequence and is not affected by Protocolo Principal numbering

#### Scenario: Twenty auxiliary starts get consecutive numbers
- **WHEN** 20 auxiliary deeds are started at once on 20 free auxiliary folios
- **THEN** all are saved with 20 different consecutive numbers

#### Scenario: Failed start gives the number back
- **WHEN** starting an auxiliary deed fails
- **THEN** the next one gets the number the failed one would have had

#### Scenario: Taken auxiliary folio answers 409
- **WHEN** an auxiliary deed is started on a folio that already has a deed
- **THEN** the answer is 409 and no second deed is stored
