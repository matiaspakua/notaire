# ADR-039: Budget money rules

- Status: Accepted
- Date: 2026-12-28
- Issue: #2616
- Scope: Payments, budgets, items, document costs and procedure links

## Context

A payment was checked against the outstanding balance only when it was created. Editing a payment could raise it above the budget. Concurrent payments could each see the same balance. Items, document costs and linked procedures could change after a budget was agreed, or lower the total below what was already paid. Deleting a budget, or the person who holds it, deleted its payments. Items were read in no stated order while percentages compound, so one budget could show two totals.

## Decision

Every write that can change what a budget is worth, or what is paid, first locks that budget row (`SELECT … FOR UPDATE`). Two budgets are locked in ascending id order. Total and paid sum are read after the lock.

Four rules live in `domain.payment`, each with a stable code:

| Code | Refused with 409 |
|---|---|
| `PAYMENT_ABOVE_BALANCE` | A new payment above the balance, or an edit that raises the paid sum above the total. The edited payment's own old amount does not count. |
| `AGREED_BUDGET_FIXED` | On a budget that is `APROBADO` or `FACTURADO` before and after the write: an item added, removed, moved, or with another value, percentage or type. A budget without items keeps its property amount fixed. |
| `TOTAL_BELOW_PAID` | A write that lowers the total below what is paid. |
| `BUDGET_HAS_PAYMENTS` | Deleting a budget that has a payment, including through the person who holds it. |

`BudgetMoneyGuard` runs the write, flushes, reads again and applies the last three rules. Payment create and edit lock through `BudgetLookupPort.lockCharges`. A refusal answers the standard `ErrorResponse` with the code in `details.rule` and writes one log line with the budget id and the rule.

Items are read in creation order (ascending id). Percentages keep compounding. The budget summary, the case financial summary and the budget PDF take total and paid sum from the same reading; the balance is total minus paid.

An agreed budget is reopened by setting its status back to `BORRADOR` or `PENDIENTE`. A `PUT` without a status keeps the stored status. An item's name, notes and reason may still change on an agreed budget.

## Options weighed

| Option | Why it was not chosen |
|---|---|
| Optimistic lock on the budget version, with a retry | A payment does not change the budget row, so each payment would have to bump the version. Concurrent payments would retry or answer 409 with the wrong reason. |
| `SERIALIZABLE` transactions | Failures appear at commit and need a retry on every path. |
| A database trigger or a stored total | The total compounds percentages and adds document costs. The rule would live twice and would need a migration. |
| A check in each controller | About ten paths today, and the next one forgets. |
| Take the delete cascade off payments | The answer would be a general conflict, and an existing specification asks for the cascade. The guard gives the reason. |
| Messages translated by the server | The server has no language handling; a stable code keeps texts in the frontend. |

## Consequences

- No accepted write leaves a client having paid more than the budget total, and the items of an agreed budget stay fixed until it is reopened.
- A budget already paid above its total stays readable; its payments can only be lowered.
- A write waits while another write on the same budget runs. No lock timeout is added.
- Direct database access is not bound by these rules.
- No schema change.

## Requirements

CU15, CU45, CU71. Issue #2616.
