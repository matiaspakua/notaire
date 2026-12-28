# item-servererror-errorresponse — delta

## ADDED Requirements

### Requirement: Item money-rule refusal returns ErrorResponse

When a money rule refuses an item write, the API SHALL respond HTTP 409
with the standard `ErrorResponse` JSON body and `details.rule`.

#### Scenario: Agreed item change returns ErrorResponse

- **WHEN** an item of a budget in `APROBADO` is repriced
- **THEN** the response is HTTP 409 with a standard `ErrorResponse` body
  and `details.rule = AGREED_BUDGET_FIXED`
