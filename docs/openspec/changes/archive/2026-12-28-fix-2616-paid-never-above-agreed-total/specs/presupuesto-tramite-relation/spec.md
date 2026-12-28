# presupuesto-tramite-relation — delta

## ADDED Requirements

### Requirement: Unlinking a procedure cannot go below paid

The system SHALL refuse moving or unlinking a procedure when that would
take a budget's total below what is already paid. The refusal SHALL answer
HTTP 409 with `details.rule = TOTAL_BELOW_PAID` and SHALL change nothing.

#### Scenario: Unlinking a procedure below paid is refused

- **WHEN** unlinking a procedure would take the total of a paid budget
  below what is paid
- **THEN** the answer is 409 and nothing changes
