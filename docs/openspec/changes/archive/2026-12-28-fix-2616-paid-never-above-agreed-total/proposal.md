# What a client owes and has paid always adds up (#2616)

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.
> The full plan (scenarios, tests, write set, decision, threats) is the change record
> [`../paid-never-above-agreed-total.md`](../../paid-never-above-agreed-total.md) (factory intent NOTA-6).

| Field | Value |
|-------|-------|
| GitHub Issue | #2616 |
| Use Case | CU15 – Procesar pago; CU45 – Modificar presupuesto; CU71 – Gestión de Items |
| Branch | `factory/NOTA-6` |
| Gate 1 status | passed |

## Objetivo

A client can be recorded as paying more than was agreed, an agreed price can move without anyone deciding it, and deleting a budget erases the record of money received. After this change the paid sum never exceeds the total, an agreed budget keeps its items until it is reopened, and a budget with payments cannot be deleted.

## What Changes

- Editing a payment obeys the same limit as creating one. The edited payment's own old amount does not count twice.
- Every money write locks the budget row first. Concurrent payments, edits, price cuts and deletions cannot leave the paid sum above the total.
- A budget in `APROBADO` or `FACTURADO` keeps its items fixed until it is set back to `BORRADOR` or `PENDIENTE`. Notes, name and reason may still change.
- No item, document-cost or procedure-link change may take the total below what is already paid.
- A budget that has a payment cannot be deleted, including through the person who holds it.
- Items are totalled in creation order. Percentages keep compounding.
- A refusal answers 409 with the standard `ErrorResponse` and `details.rule`. The pages show the reason in Spanish and English.
- Each refusal writes one log line with the budget id and the rule, without personal data.

Unchanged: the database schema (no Flyway migration), who may do what, the free order of budget statuses, and deleting a single payment.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| A payment, new or edited, cannot take the paid sum above the budget total | CU15, #848, #2616 | Changed |
| An agreed budget (`APROBADO` or `FACTURADO`) keeps its items until it is reopened | CU45, CU71, #2616 | New |
| No change of items, document costs or linked procedures may take the total below what is paid | CU45, CU71, #2616 | New |
| A budget that has a payment cannot be deleted | CU45, #2616 | New |
| The total is computed in creation order; percentages keep compounding | CU45, #2616 | Made explicit |
| Total equals paid plus balance, the same in the summary, the case summary and the PDF | CU47, #2616 | Made explicit |

## Capabilities

### New Capabilities

- `presupuesto-reglas-dinero`: the four money rules, the lock, creation order, and the shared reading of total and balance.

### Modified Capabilities

- `pago-limite-saldo-pendiente`: the limit also covers an edit, concurrent writes, the 409 body and the page message.
- `descuentos-recargos-presupuesto`: an agreed budget cannot change item type or value; the total cannot fall below paid.
- `costos-documentos-presupuesto`: lowering a document cost cannot take the total below paid.
- `presupuesto-tramite-relation`: unlinking a procedure cannot take the total below paid.
- `presupuesto-catalogo-items`: catalogue items cannot be added to an agreed budget.
- `presupuesto-from-template`: a template cannot be loaded onto an agreed budget.
- `item-servererror-errorresponse`: a money-rule refusal on items answers 409 with `ErrorResponse`.
- `api-error-toasts`: the payments, budgets and items pages show the translated rule reason.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | Lock, four rules, guard on every money write, 409 body, creation-order total |
| `frontend` | yes | Payments, budgets and items pages show the refusal; agreed budgets hide item actions |
| `frontend-swing` | no | Retired |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: Budget, Item, Payment, Procedure, SubmittedDocument, Person
- Endpoints: payment create and edit; item create, update, move and delete; budget update and delete; template load; catalogue add; document cost; procedure update and delete; complete case; person delete. A refusal is 409 with `ErrorResponse`. Not BREAKING: `oasdiff` reports no break.
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none added

### Write set

- `backend-api/src/main/java/com/licensis/notaire/adapter/**`
- `backend-api/src/main/java/com/licensis/notaire/application/**`
- `backend-api/src/main/java/com/licensis/notaire/business/**`
- `backend-api/src/main/java/com/licensis/notaire/config/GlobalExceptionHandler.java`
- `backend-api/src/main/java/com/licensis/notaire/domain/payment/**`
- `backend-api/src/main/java/com/licensis/notaire/exception/**`
- `backend-api/src/main/java/com/licensis/notaire/repository/**`
- `backend-api/src/test/java/com/licensis/notaire/**`
- `backend-api/src/test/resources/architecture/**`
- `backend-api/openapi/openapi.yaml`
- `backend-api/openapi/accepted-breaking-changes.d/2616-money-rules.txt`
- `frontend/src/types/**`
- `frontend/src/lib/**`
- `frontend/src/hooks/**`
- `frontend/src/app/dashboard/budgets/**`
- `frontend/src/app/dashboard/items/**`
- `frontend/src/app/dashboard/payments/**`
- `frontend/src/tests/unit/**`
- `frontend/messages/es.json`
- `frontend/messages/en.json`
- `docs/openspec/changes/paid-never-above-agreed-total.md`
- `docs/openspec/changes/fix-2616-paid-never-above-agreed-total/**`
- `docs/openspec/changes/archive/*-fix-2616-paid-never-above-agreed-total/**`
- `docs/openspec/specs/**`
- `docs/200-architecture/202-ADR/ADR-039-budget-money-rules.md`
- `docs/200-architecture/202-ADR/README.md`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/200-architecture/203-design/CICLO-DE-VIDA.md`
- `docs/200-architecture/205-data-model/Diccionario de Datos.md`
- `docs/INVARIANTS.md`
- `docs/100-business/102-use-cases/CU15 – Procesar pago.md`
- `docs/100-business/102-use-cases/CU45 – Modificar presupuesto.md`
- `docs/100-business/102-use-cases/CU71 – Gestión de Items.md`
- `docs/300-development/303-testing/**`
- `CHANGELOG.md`

### Architecture review

Every money write locks the budget, then applies four rules in `domain.payment`. `BudgetMoneyGuard` covers item, document, procedure and budget writes. No Flyway change. Recorded as ADR-039. LikeC4 is unchanged: no new container, route or store.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/202-ADR/ADR-039-budget-money-rules.md` | New ADR: lock, four refusals, creation order |
| `docs/200-architecture/202-ADR/README.md` | Index row for ADR-039 |
| `docs/200-architecture/203-design/CICLO-DE-VIDA.md` | Agreed lock; payment refusal body; deletion keeps payments |
| `docs/200-architecture/205-data-model/Diccionario de Datos.md` | Deleting a budget no longer deletes its payments through the API |
| `docs/100-business/102-use-cases/CU15 – Procesar pago.md` | Edit and create share the balance limit; 409 body |
| `docs/100-business/102-use-cases/CU45 – Modificar presupuesto.md` | Agreed items fixed; total stays at or above paid; no delete with payments |
| `docs/100-business/102-use-cases/CU71 – Gestión de Items.md` | Agreed lock covers template and catalogue |
| `docs/300-development/303-testing/E2E-TEST-MAPPING.md` | `TS-0162` and `TS-0163` |
| `docs/openspec/specs/presupuesto-reglas-dinero/spec.md` | New permanent specification, from this change's delta |
| `CHANGELOG.md` | Payments and budgets: paid sum never above the total; agreed items stay fixed |

## Out of Scope

- Correcting payments or budgets already stored; an overpaid budget stays readable and its payments can only be lowered
- Changing whether percentages compound
- Allowing an intentional overpayment such as rounding or a tip
- Enforcing the full order of the budget statuses
- Stopping the deletion of a single payment
- A discount or surcharge copied from the catalogue keeping its type and reason
- Listing budgets already paid above their total
- Showing document costs apart from the agreed price
- Voiding a payment with a reason instead of deleting it
