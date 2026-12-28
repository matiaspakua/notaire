# presupuesto-reglas-dinero Specification

## Purpose

What a client owes and has paid always adds up: no payment above the budget, no change to an agreed price, and no deletion that erases a payment. Source: #2616, CU15, CU45, CU71.

## Requirements

### Requirement: The paid sum never exceeds the total

The system SHALL refuse a write that would raise the paid sum above the budget total, or lower the total below what is paid. The refusal SHALL answer HTTP 409 with the standard `ErrorResponse` and `details.rule`. A refused write SHALL change nothing.

#### Scenario: Edit 100 to 999 is refused

- **WHEN** a budget of 100 is paid with 100 and the payment is edited to 999
- **THEN** the answer is 409 and the payment is still 100

#### Scenario: Edit 30 to 60 on 40+30 is accepted

- **WHEN** a budget of 100 has payments of 40 and 30 and the 30 is edited to 60
- **THEN** the answer is 200 and the balance is 0

#### Scenario: Overpaid budget can lower, cannot raise

- **WHEN** a budget is already paid above its total
- **THEN** lowering a payment is accepted and raising it answers 409

#### Scenario: Eight payments at once accept one

- **WHEN** 8 payments of 100 arrive at once on PostgreSQL for a budget of 100
- **THEN** one is accepted, seven answer 409 and the balance is 0

#### Scenario: Mixed edits and payments never exceed the total

- **WHEN** edits and new payments on one budget arrive at once
- **THEN** the paid sum never exceeds the total

#### Scenario: Total cannot fall below paid

- **WHEN** a budget of 1000 has 800 paid and an item change would take the total to 700
- **THEN** the answer is 409 and nothing changes

#### Scenario: Document cost and procedure unlink

- **WHEN** lowering a document cost or unlinking a procedure would take the total of a paid budget below what is paid
- **THEN** the answer is 409 and nothing changes

#### Scenario: Payment and price cut at once

- **WHEN** a payment and a price reduction arrive at once
- **THEN** the paid sum does not exceed the resulting total

### Requirement: An agreed budget keeps its items

The system SHALL treat a budget as agreed while its status is `APROBADO` or `FACTURADO`. While it is agreed, an item SHALL NOT be added, repriced, moved or removed by any path. The name, notes and reason of an item MAY change. Setting the status back to `BORRADOR` or `PENDIENTE` SHALL reopen it.

#### Scenario: Agreed items stay fixed

- **WHEN** an item of a budget in `APROBADO` or `FACTURADO` is added, repriced, moved or removed by any path
- **THEN** the answer is 409 and the total is unchanged

#### Scenario: Note, name and reason stay editable

- **WHEN** only the note of an item of an agreed budget is edited
- **THEN** the edit is accepted and the total is unchanged

#### Scenario: Reopen, change, approve again

- **WHEN** an agreed budget is set back to `PENDIENTE`, its items are changed and it is approved again
- **THEN** the new total is fixed

#### Scenario: Approve while an item is changing

- **WHEN** a budget is approved while one of its items is being changed
- **THEN** the change is in the agreed total or is refused

#### Scenario: Agreed budget offers no item change

- **WHEN** an agreed budget is opened on the budgets page
- **THEN** it offers no item change and says why, in Spanish and in English

### Requirement: A budget with a payment cannot be deleted

The system SHALL refuse to delete a budget that has a payment, including when the person who holds it is deleted. The budget and the payment SHALL remain.

#### Scenario: Delete with a payment is refused

- **WHEN** a budget with a payment is deleted
- **THEN** the answer is 409 and the budget and the payment remain

#### Scenario: Delete without payments is accepted

- **WHEN** a budget without payments is deleted
- **THEN** the answer is 204

#### Scenario: Payment and delete at once

- **WHEN** a payment and the deletion of its budget arrive at once
- **THEN** an accepted payment still exists with its budget

### Requirement: The total does not depend on read order

The system SHALL compute a budget total from its items in creation order. Percentages SHALL keep compounding.

#### Scenario: Total 1210 in any read order

- **WHEN** items created as 1000, 100 and 10% are read in any order
- **THEN** the total is 1210

#### Scenario: Three readings agree

- **WHEN** the budget summary, the case financial summary and the budget PDF are read for one budget
- **THEN** they show the same total and balance and the total equals paid plus balance

### Requirement: A refusal is logged without personal data

The system SHALL write one log line per money-rule refusal, with the budget id and the rule, and with no name, amount or other personal data.

#### Scenario: One log line per refusal

- **WHEN** a write is refused by one of these rules
- **THEN** one log line has the budget id and the rule and no name, amount or other personal data

#### Scenario: Refusal body and page message

- **WHEN** a payment above the balance is created or edited
- **THEN** both answers carry the standard error body and a message and the payments page shows it
