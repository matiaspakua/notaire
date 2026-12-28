# descuentos-recargos-presupuesto — delta

## ADDED Requirements

### Requirement: Agreed discounts and surcharges stay fixed

The system SHALL refuse adding, repricing, moving or removing a `DESCUENTO`
or `RECARGO` item on a budget whose status is `APROBADO` or `FACTURADO`.
The refusal SHALL answer HTTP 409 with `details.rule = AGREED_BUDGET_FIXED`.
A change that would take the total below what is paid SHALL answer 409 with
`details.rule = TOTAL_BELOW_PAID`.

#### Scenario: Discount on an agreed budget is refused

- **WHEN** a discount item is added to a budget in `APROBADO`
- **THEN** the answer is 409 and the total is unchanged

#### Scenario: Repricing a surcharge below paid is refused

- **WHEN** a surcharge change would take a paid budget's total below what
  is already paid
- **THEN** the answer is 409 and nothing changes
