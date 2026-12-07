## ADDED Requirements

### Requirement: A folio-linked create runs numbering validation before save

The system MUST copy the folio id from a create command onto the deed before
saving it, so duplicate and gap checks see that folio. The system MUST NOT
store the deed when those checks reject the number.

#### Scenario: Duplicate number on a folio-linked create

- **WHEN** a client creates a deed whose number is already used in the folio's protocol, year and notary, and the request includes that folio id
- **THEN** the system rejects the create and does not store a second deed with that number
