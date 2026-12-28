# Traceability

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — P4 Traceability.
> This is the change's ledger. It is created during planning with the upstream
> links filled in, and completed as the change moves through the gates. Rows below
> Tasks stay `pending` until the corresponding step actually happens — never
> pre-fill them.

## Chain

```text
Issue → Specification → Tasks → Commits → PR → Merge → Release
```

| Link | Reference | Status |
|------|-----------|--------|
| Issue | #2616 | open |
| Use Case | CU15 – Procesar pago; CU45 – Modificar presupuesto; CU71 – Gestión de Items | updated |
| Specification | `docs/openspec/changes/fix-2616-paid-never-above-agreed-total/` | Gate 1 draft |
| Branch | `factory/NOTA-6` | created by the factory |
| Tasks | `tasks.md` | implementation and documents written; factory gates pending |
| Commits | — | pending |
| Pull Request | — | pending |
| CI run | — | pending |
| Merge commit | — | pending |
| Release / tag | — | pending |
| Smoke test | — | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| Edit 100 to 999 is refused | `PaymentLimitIntegrationTest`; `PaymentLimitPgIntegrationTest` | pending |
| Edit 30 to 60 on 40+30 is accepted | `PaymentLimitIntegrationTest`; `EditPaymentServiceTest` | pending |
| Overpaid budget can lower, cannot raise | `PaymentLimitIntegrationTest` | pending |
| Eight payments at once accept one | `BudgetMoneyConcurrencyPgIntegrationTest` | pending |
| Mixed edits and payments never exceed the total | `BudgetMoneyConcurrencyPgIntegrationTest` | pending |
| Refusal body and page message | `PaymentControllerTest`; `payments-page-actions.test.tsx`; `TS-0162` | pending |
| Agreed items stay fixed | `AgreedBudgetItemsIntegrationTest`; `AgreedBudgetItemsPgIntegrationTest` | pending |
| Note, name and reason stay editable | `AgreedBudgetItemsIntegrationTest` | pending |
| Reopen, change, approve again | `AgreedBudgetItemsIntegrationTest`; `TS-0163` | pending |
| Approve while an item is changing | `BudgetMoneyConcurrencyPgIntegrationTest` | pending |
| Total cannot fall below paid | `BudgetBelowPaidIntegrationTest` | pending |
| Document cost and procedure unlink | `BudgetBelowPaidIntegrationTest` | pending |
| Payment and price cut at once | `BudgetMoneyConcurrencyPgIntegrationTest` | pending |
| Delete with a payment is refused | `BudgetDeletionIntegrationTest` | pending |
| Delete without payments is accepted | `BudgetDeletionIntegrationTest` | pending |
| Payment and delete at once | `BudgetMoneyConcurrencyPgIntegrationTest` | pending |
| Total 1210 in any read order | `BudgetTotalOrderIntegrationTest`; `BudgetTotalOrderPgIntegrationTest` | pending |
| Three readings agree | `BudgetFiguresAgreeIntegrationTest` | pending |
| Agreed budget offers no item change | `budgets-page-actions.test.tsx`; `TS-0163` | pending |
| One log line per refusal | `BudgetRefusalLogIntegrationTest` | pending |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/202-ADR/ADR-039-budget-money-rules.md` | yes | pending |
| `docs/200-architecture/202-ADR/README.md` | yes | pending |
| `docs/200-architecture/203-design/CICLO-DE-VIDA.md` | yes | pending |
| `docs/200-architecture/205-data-model/Diccionario de Datos.md` | yes | pending |
| `docs/100-business/102-use-cases/CU15 – Procesar pago.md` | yes | pending |
| `docs/100-business/102-use-cases/CU45 – Modificar presupuesto.md` | yes | pending |
| `docs/100-business/102-use-cases/CU71 – Gestión de Items.md` | yes | pending |
| `docs/300-development/303-testing/E2E-TEST-MAPPING.md` | yes | pending |
| `CHANGELOG.md` | yes | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | pending | this change folder |
| 2 | Failing tests written, test cases designed | pending | Red stage of NOTA-6 |
| 3 | Suite green, coverage held, docs updated | pending | factory gates |
| 4 | CI green, review approved, no conflicts | pending | |
| 5 | Deployed, smoke test passed, Issue closed | pending | |

## Exceptions

None.
