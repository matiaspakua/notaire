> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

A payment was checked against the balance only when it was created. The check took no lock. Items, document costs and linked procedures could change after agreement or fall below what was paid. Deleting a budget deleted its payments. Items were read in no stated order while percentages compound.

## Goals / Non-Goals

**Goals:**

- The paid sum never exceeds the total after any accepted write.
- An agreed budget keeps its items until it is reopened.
- A budget with payments cannot be deleted.
- The total does not depend on the order items are read in.
- A refusal answers 409 with a reason the pages can show.

**Non-Goals:**

- Correcting stored overpayments.
- Changing whether percentages compound.
- A full order of budget statuses.
- Voiding a payment instead of deleting it.

## Decisions

Chosen: a row lock on the budget, taken first by every money write, and one guard that compares the budget before and after the write. Recorded as ADR-039.

Not chosen:

- Optimistic lock on the budget version, with a retry.
- `SERIALIZABLE` transactions.
- A database trigger or a stored total.
- A check in each controller.
- Taking the delete cascade off payments.
- Messages translated by the server.

## Riesgos / Trade-offs

- A write waits while another one on the same budget runs. No lock timeout is added.
- A user can still reopen a budget, change it and approve it again.
- Someone with direct access to the database is not bound by these rules.
- H2 proves the rules; the lock under concurrent load is proved on PostgreSQL. Without Docker those tests are skipped, and a skip is not a pass.

## Testing Strategy

Each test is written first and seen to fail for the reason given. Backend tests with a database extend the H2 integration base, with PostgreSQL copies for the lock. Without Docker the PostgreSQL tests are skipped.

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Edit 100 to 999 is refused | integration | `PaymentLimitIntegrationTest`; `PaymentLimitPgIntegrationTest` |
| Edit 30 to 60 on 40+30 is accepted | integration / unit | `PaymentLimitIntegrationTest`; `EditPaymentServiceTest` |
| Overpaid budget can lower, cannot raise | integration | `PaymentLimitIntegrationTest` |
| Eight payments at once accept one | integration | `BudgetMoneyConcurrencyPgIntegrationTest` |
| Mixed edits and payments never exceed the total | integration | `BudgetMoneyConcurrencyPgIntegrationTest` |
| Refusal body and page message | unit / E2E | `PaymentControllerTest`; `payments-page-actions.test.tsx`; `TS-0162` |
| Agreed items stay fixed | integration | `AgreedBudgetItemsIntegrationTest`; `AgreedBudgetItemsPgIntegrationTest` |
| Note, name and reason stay editable | integration | `AgreedBudgetItemsIntegrationTest` |
| Reopen, change, approve again | integration / E2E | `AgreedBudgetItemsIntegrationTest`; `TS-0163` |
| Approve while an item is changing | integration | `BudgetMoneyConcurrencyPgIntegrationTest` |
| Total cannot fall below paid | integration | `BudgetBelowPaidIntegrationTest`; `BudgetBelowPaidPgIntegrationTest` |
| Document cost and procedure unlink | integration | `BudgetBelowPaidIntegrationTest` |
| Payment and price cut at once | integration | `BudgetMoneyConcurrencyPgIntegrationTest` |
| Delete with a payment is refused | integration | `BudgetDeletionIntegrationTest`; `BudgetDeletionPgIntegrationTest` |
| Delete without payments is accepted | integration | `BudgetDeletionIntegrationTest` |
| Payment and delete at once | integration | `BudgetMoneyConcurrencyPgIntegrationTest` |
| Total 1210 in any read order | integration | `BudgetTotalOrderIntegrationTest`; `BudgetTotalOrderPgIntegrationTest` |
| Three readings agree | integration | `BudgetFiguresAgreeIntegrationTest`; `BudgetFiguresAgreePgIntegrationTest` |
| Agreed budget offers no item change | unit / E2E | `budgets-page-actions.test.tsx`; `TS-0163` |
| One log line per refusal | integration | `BudgetRefusalLogIntegrationTest`; `BudgetRefusalLogPgIntegrationTest` |

- New unit tests: `BudgetMoneyRulesTest`, `BudgetWritePathsArchitectureTest`
- New integration tests: the `*IntegrationTest` and `*PgIntegrationTest` classes above
- Coverage impact: new classes are covered by the tests named here; the JaCoCo floor only rises

## Regression Strategy

- Existing tests affected: `PaymentUseCaseTest`, `PaymentUseCaseIntegrationTest`, `PaymentControllerTest`, `ProcessPaymentServiceTest`, `EditPaymentServiceTest` — they named the old exception or the empty 409. Assertions were not weakened.
- `BudgetDeleteCascadeIntegrationTest` deletes through the repository and stays as it is.
- Full suite command: `mvn verify -pl backend-api`
- HTTP/Bruno API suite: `cd backend-api/api-test && npx @usebruno/cli run --env Development`
- Legacy paths at risk: none; `frontend-swing` is retired

## Playwright Strategy

- Specs to add/update under `$NOTAIRE_TESTING_ROOT/e2e/tests/`: `TS-0162-payment-edit-above-balance.spec.ts`, `TS-0163-agreed-budget-reopen.spec.ts`
- Golden path covered: edit a payment above the balance is refused; agree, reopen and agree a budget again
- Edge / error paths covered: agreed budget offers no item change, in Spanish and in English
- Viewports: 320px (mobile) / 768px (tablet) / 1024px (desktop)
- Command: `cd "$NOTAIRE_TESTING_ROOT/e2e" && npx playwright test` (`BASE_URL` defaults to `http://localhost:3000`)

## Deployment Strategy

- Flyway migration required: no
- Deployment order / coupling: `notaire-testing` merges first; `notaire` pins that commit after
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy (Gate 5): create a budget of 100, pay 100, edit the payment to 999, expect 409

## Rollback Strategy

- Revert safe: yes. No data or schema changes.
- Database rollback: none needed
- Data written under the new behavior after revert: refusals stop; stored amounts stay as they were accepted
- Blast radius if rollback is delayed: payments and item changes stay limited

## Migration Plan

No staged rollout. Deploy the previous images to roll back.

## Open Questions

- `docs/INVARIANTS.md` is not in this repository, so invariant numbers could not be reserved.
- PostgreSQL reproductions were not observed here: Docker is denied.
