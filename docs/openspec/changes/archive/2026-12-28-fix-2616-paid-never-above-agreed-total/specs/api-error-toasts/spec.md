# api-error-toasts — delta

## ADDED Requirements

### Requirement: Budget money refusals show the translated rule

The payments, budgets and items pages SHALL map a known `details.rule` to
a sentence in the active language. An unknown code SHALL keep the server
message.

#### Scenario: Payment above the balance shows the translated reason

- **WHEN** a payment create or edit is refused with
  `details.rule = PAYMENT_ABOVE_BALANCE`
- **THEN** the payments page shows the translated reason, in Spanish and
  in English

#### Scenario: Agreed budget change shows the translated reason

- **WHEN** an item change on an agreed budget is refused with
  `details.rule = AGREED_BUDGET_FIXED`
- **THEN** the budgets or items page shows the translated reason
