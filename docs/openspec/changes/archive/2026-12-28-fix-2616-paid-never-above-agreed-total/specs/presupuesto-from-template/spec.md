# presupuesto-from-template — delta

## ADDED Requirements

### Requirement: A template cannot be loaded onto an agreed budget

The system SHALL refuse loading template items onto a budget whose status
is `APROBADO` or `FACTURADO`. The refusal SHALL answer HTTP 409 with
`details.rule = AGREED_BUDGET_FIXED`.

#### Scenario: Template load on an agreed budget is refused

- **WHEN** template items are loaded onto a budget in `APROBADO` or
  `FACTURADO`
- **THEN** the answer is 409 and the total is unchanged
