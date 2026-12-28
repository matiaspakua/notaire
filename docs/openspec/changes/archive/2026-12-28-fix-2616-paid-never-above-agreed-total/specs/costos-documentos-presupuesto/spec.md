# costos-documentos-presupuesto — delta

## ADDED Requirements

### Requirement: Lowering a document cost cannot go below paid

The system SHALL refuse a document-cost change that would take a budget's
total below what is already paid. The refusal SHALL answer HTTP 409 with
`details.rule = TOTAL_BELOW_PAID` and SHALL change nothing.

#### Scenario: Lowering a document cost below paid is refused

- **WHEN** lowering a document cost would take the total of a paid budget
  below what is paid
- **THEN** the answer is 409 and nothing changes
