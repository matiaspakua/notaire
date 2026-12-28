# presupuesto-catalogo-items — delta

## ADDED Requirements

### Requirement: Catalogue items cannot be added to an agreed budget

The system SHALL refuse adding catalogue items to a budget whose status is
`APROBADO` or `FACTURADO`. The refusal SHALL answer HTTP 409 with
`details.rule = AGREED_BUDGET_FIXED`.

#### Scenario: Catalogue add on an agreed budget is refused

- **WHEN** a catalogue item is added to a budget in `APROBADO` or
  `FACTURADO`
- **THEN** the answer is 409 and the total is unchanged
