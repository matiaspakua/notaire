# item-servererror-errorresponse Specification

## Purpose

Item create/update ServerError arms return the standard ErrorResponse body via GlobalExceptionHandler.

## Requirements

### Requirement: Item ServerError returns ErrorResponse

When `ManageItemsUseCase` create returns `SaveResult.ServerError`, the API SHALL respond HTTP 500 with the standard `ErrorResponse` JSON body (not an empty body).

#### Scenario: Create ServerError returns ErrorResponse

- **GIVEN** create returns `SaveResult.ServerError`
- **WHEN** `POST /api/v1/items` is called with a valid body
- **THEN** the response is HTTP 500 with a standard `ErrorResponse` body

### Requirement: Item money-rule refusal returns ErrorResponse

When a money rule refuses an item write, the API SHALL respond HTTP 409
with the standard `ErrorResponse` JSON body and `details.rule`.

#### Scenario: Agreed item change returns ErrorResponse

- **WHEN** an item of a budget in `APROBADO` is repriced
- **THEN** the response is HTTP 409 with a standard `ErrorResponse` body
  and `details.rule = AGREED_BUDGET_FIXED`
