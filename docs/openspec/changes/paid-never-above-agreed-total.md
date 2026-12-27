# A budget is never paid above its total, and an agreed total stays fixed

Issue: NOTA-6 (GitHub issue #2616). Use cases: CU15, Procesar pago; CU45, Modificar presupuesto; CU71, Gestión de
items.
OpenSpec Gate 1 change: `docs/openspec/changes/archive/<date>-fix-2616-paid-never-above-agreed-total/`.

## Why

The office can record more money than a budget is worth, and can change a price the client already agreed to:

- A payment is checked against the balance only when it is created. Editing 100 to 999 is accepted.
- The check takes no lock, so payments that arrive together can each see the full balance and all be accepted.
- Items, document costs and linked procedures can change after the agreement, or fall below what is already paid.
- Deleting a budget, or the person who holds it, deletes its payments without a word.
- Items are read in no stated order while percentages compound, so one budget can show two totals.
- A payment above the balance answers an empty 409, and the log line of that refusal carries the amounts.

The causes were read in the code. The first two tests of the build must confirm two of them before anything is
changed: simultaneous payments above the balance, and a total that depends on the order its items are read in.

## What changes

- **One lock per budget.** Every write that can change what a budget is worth or what is paid first locks the budget's
  row (`SELECT … FOR UPDATE`). Total and paid sum are read after the lock. Two budgets are locked in ascending id order.
- **Four rules, one place.** Each has a stable code and lives in `domain/payment`, without a framework:

  | Code | Refused with 409 |
  |---|---|
  | `PAYMENT_ABOVE_BALANCE` | A new payment above the balance; an edit that raises a payment so that the paid sum passes the total. The payment's own old amount does not count |
  | `AGREED_BUDGET_FIXED` | On a budget that is APROBADO or FACTURADO before and after the write: an item added, removed, moved in or out, or with another value, percentage or type |
  | `TOTAL_BELOW_PAID` | A write that lowers the total and leaves it below what is paid |
  | `BUDGET_HAS_PAYMENTS` | Deleting a budget that has a payment |

- **An overpaid budget can still improve.** Its payments can be lowered or keep their amount, and its total can be
  raised. No stored data is corrected.
- **Reopening.** Setting the status back to BORRADOR or PENDIENTE frees the items. Approving again fixes the new total.
  A `PUT` without a status on an agreed budget keeps the stored status, so nothing is reopened by omission.
- **Notes stay editable.** An item's name, notes and reason can change on an agreed budget; the total does not move.
- **One order.** Items are read in creation order (ascending id) for every total. Percentages keep compounding.
- **One reading of a budget's money.** The summary, the case summary and the PDF take total and paid sum from the same
  use case, and the balance is total minus paid.
- **A refusal says why.** The body is the standard `ErrorResponse` with a fixed English sentence per rule and the code
  in `details.rule`. The server has no translations, so the pages map the code to a sentence in Spanish or English, and
  show the server's sentence when there is no code they know.
- **One log line per refusal**, with the budget id and the rule only.
- **Pages.** The payments page shows the reason for a refused new or edited payment. In the budgets page, an agreed
  budget offers no template or catalogue control and says why and how to reopen it. The items and budgets pages show
  the reason for a refused change or deletion.

Unchanged: who may do what, the database schema (no migration), the free order of budget statuses, and deleting a
single payment.

Out of scope: correcting stored data, whether percentages compound, intentional overpayment, a full order of
statuses, the type and reason lost when a catalogue item is copied, a list of overpaid budgets, document costs shown
apart, and voiding a payment.

This change is larger than the 400-line guide. The rules, the lock and the paths only hold together: a path left for a
second pull request would be a way around the limit. The steps below can be reviewed one by one.

### Build order

1. **Gate 1.** Seed `fix-2616-paid-never-above-agreed-total` with `workspace/sdlc/seed-openspec-change.sh` (issue 2616,
   CU15, branch `factory/NOTA-6`). Write the deltas for the specs named under Traceability. Validate with
   `openspec validate fix-2616-paid-never-above-agreed-total --strict` in `docs/` and
   `workspace/sdlc/validate-sdlc-plan.sh`. No production code before this passes.
2. **Red, the two reproductions first.** Eight payments of 100 at once on PostgreSQL (scenario 4), and items 1000, 100
   and 10% where the first is updated before the total is read, so PostgreSQL returns it last (scenario 17: 1110 instead
   of 1210). Record both failures. If one does not fail, stop and write that down: the diagnosis is then wrong.
3. **Rules.** `BudgetMoneyRules` and `BudgetRule` in `domain/payment`, with their exhaustive and property tests.
4. **Refusal.** `BudgetRuleViolationException` (extends `NotaireException`, 409, budget id and rule) replaces
   `PendingBalanceExceededException`. Its own handler in `GlobalExceptionHandler` writes the body and the one log line.
   Adapters that turn any exception into a result (`ItemOpsAdapter`, `ProcedureOpsAdapter`, `PersonOpsAdapter`) let it
   through, without logging it themselves.
5. **Reading.** `ItemRepository` gets a query by budget ordered by id, and document costs one `SUM` query.
   `BudgetLookupAdapter` and the PDF use them. `BudgetSummaryService` and `ManagementFinancialSummaryService` take total
   and paid sum from one reading.
6. **Payments.** `BudgetLookupPort` gets a method that locks a budget and returns its charges. `ProcessPaymentService`
   and `EditPaymentService` call it first and read the payment and the paid sum after it. A budget deleted meanwhile
   gives the answer an unknown budget gives today.
7. **Every other write.** `BudgetMoneyGuard` in `adapter/out/persistence/budget` runs a write on a set of budget ids in
   one transaction: lock, read status, lines and total, write, flush, read again, apply the rules, roll back on a
   refusal. It joins a transaction that is already open and refreshes what that one had read. The paths are:

   | Path | Budgets locked |
   |---|---|
   | Item create, update, move, delete (`ItemOpsAdapter`) | The old and the new one |
   | Template load, catalogue add (`BudgetTemplateService`, `BudgetCatalogItemsService`) | The budget |
   | Budget update: status and property amount (`BudgetOpsAdapter`) | The budget |
   | Budget delete; person delete (`BudgetOpsAdapter`, `PersonOpsAdapter`) | The budget; all budgets of the person |
   | Document cost (`ExternalEntityDocumentService.registerMovement`) | The budget of its procedure |
   | Submitted document moved or deleted (`SubmittedDocumentPersistenceAdapter`) | The old and the new one |
   | Procedure update and delete (`ProcedureOpsAdapter`), complete case (`ManagementOpsAdapter.updateCompleteCase`) | The old and the new one, collected before the first write |

   For an item, a document or a procedure, its budget is read, locked, and its link read again; if it moved meanwhile,
   the write is refused with the existing optimistic-lock 409.
8. **Contract.** Declare the 409 with `ErrorResponse` and `details.rule` on every operation above in the annotations,
   export with `backend-api/tools/export-openapi.sh --maven`, then `npm run openapi:types`. If `oasdiff` reports a break,
   list it in `backend-api/openapi/accepted-breaking-changes.d/2616-money-rules.txt` for the Owner's approval.
9. **Frontend.** `isAgreedBudgetStatus` in `lib/budget-status.ts`; the rule code and its translated sentence in
   `lib/mutation-error.ts`; texts in `messages/es.json` and `messages/en.json`; the three pages. The notice uses design
   tokens and the existing form components, and is tied to the dialog for screen readers.
10. **E2e** in `notaire-testing`: `TS-0162` and `TS-0163`, following that repository's record.
11. **Documents.** The use cases, the lifecycle document, the data dictionary (deleting a budget no longer deletes
    payments), ADR-039 and its index, `docs/INVARIANTS.md`, `E2E-TEST-MAPPING.md` and `CHANGELOG.md`. Invariant numbers
    come from `factory invariant reserve --title "<text>"`, never by hand.
12. **Counts.** After the last test file is added, run in `notaire` `python3 workspace/sdlc/generate-repo-facts.py`, which
    rewrites only the generated blocks of the SAD and the test plan, and
    `python3 -m unittest docs.tests.test_repo_facts`.
13. **Archive.** `openspec archive fix-2616-paid-never-above-agreed-total --yes` in `docs/`, without a commit.

### Engineering rules

- **Hot path (rule 1): none.** Each money write adds one lock and two short reads for one budget. Reads take no lock.
  The document-cost loop over procedures becomes one query. No measurement is added.
- **Less code (rule 2).** These go: `PendingBalanceExceededException`; the catch with the empty 409 and the amounts in
  `PaymentController`; the PDF's own item sort; the document-cost loop in `BudgetLookupAdapter`; and the total rebuilt
  from balance plus payments in `BudgetSummaryService` and `ManagementFinancialSummaryService`. The build reports lines
  added and removed.
- **Bugs become tests (rule 3).** Edit above the balance; payments at once; total by read order; paid budget deleted,
  also through its person; empty 409; amounts in the log; status lost by a `PUT` without it.
- **Invariants (rule 4),** each written in `docs/INVARIANTS.md` with the test that proves it:
  1. No accepted write raises the paid sum above the total or lowers the total below the paid sum.
  2. The items of an agreed budget do not change until it is reopened.
  3. Total equals paid plus balance, the same in the summary, the case summary and the PDF.
  4. The total does not depend on the order in which items are read.
  5. A payment never exists without its budget, and no budget deletion removes one.
  6. A refused write changes nothing.

## Acceptance scenarios

1. WHEN a budget of 100 is paid with 100 and the payment is edited to 999 THEN the answer is 409 AND the payment is still 100.
2. WHEN a budget of 100 has payments of 40 and 30 and the 30 is edited to 60 THEN the answer is 200 AND the balance is 0.
3. WHEN a budget is already paid above its total THEN lowering a payment is accepted AND raising it answers 409.
4. WHEN 8 payments of 100 arrive at once on PostgreSQL for a budget of 100 THEN one is accepted, seven answer 409 AND the balance is 0.
5. WHEN edits and new payments on one budget arrive at once THEN the paid sum never exceeds the total.
6. WHEN a payment above the balance is created or edited THEN both answers carry the standard error body and a message AND the payments page shows it.
7. WHEN an item of a budget in APROBADO or FACTURADO is added, repriced, moved or removed by any path THEN the answer is 409 AND the total is unchanged.
8. WHEN only the note of an item of an agreed budget is edited THEN the edit is accepted AND the total is unchanged.
9. WHEN an agreed budget is set back to PENDIENTE, its items are changed and it is approved again THEN the new total is fixed.
10. WHEN a budget is approved while one of its items is being changed THEN the change is in the agreed total or is refused.
11. WHEN a budget of 1000 has 800 paid and an item change would take the total to 700 THEN the answer is 409 AND nothing changes.
12. WHEN lowering a document cost or unlinking a procedure would take the total of a paid budget below what is paid THEN the answer is 409 AND nothing changes.
13. WHEN a payment and a price reduction arrive at once THEN the paid sum does not exceed the resulting total.
14. WHEN a budget with a payment is deleted THEN the answer is 409 AND the budget and the payment remain.
15. WHEN a budget without payments is deleted THEN the answer is 204.
16. WHEN a payment and the deletion of its budget arrive at once THEN an accepted payment still exists with its budget.
17. WHEN items created as 1000, 100 and 10% are read in any order THEN the total is 1210.
18. WHEN the budget summary, the case financial summary and the budget PDF are read for one budget THEN they show the same total and balance AND the total equals paid plus balance.
19. WHEN an agreed budget is opened on the budgets page THEN it offers no item change AND says why, in Spanish and in English.
20. WHEN a write is refused by one of these rules THEN one log line has the budget id and the rule AND no name, amount or other personal data.

## Test plan

Each test is written first and seen to fail for the reason given. Tests named `*PgIntegrationTest` extend
`BaseIntegrationTest` (PostgreSQL and Flyway in Docker). Without Docker they are skipped, and a skip is reported as a
skip, never as a pass. H2 proves nothing about the lock.

| Scenario | Test that proves it | Fails first because |
|---|---|---|
| Scenario 1 | `PaymentLimitPgIntegrationTest`, over HTTP, amount read back | The edit answers 200 and stores 999 |
| Scenario 2 | Same class; `EditPaymentServiceTest` for the old amount left out of the sum | It passes today: it guards against counting the old amount twice |
| Scenario 3 | Same class, with an overpaid budget written by SQL: lower, same amount, raise | Raising is accepted |
| Scenario 4 | `BudgetMoneyConcurrencyPgIntegrationTest`: 8 threads released together | More than one is accepted |
| Scenario 5 | Same class: edits and new payments mixed, several rounds, the sum checked by SQL after each | The sum passes the total |
| Scenario 6 | `PaymentLimitPgIntegrationTest` and `PaymentControllerTest` for the body; `payments-page-actions.test.tsx` in both languages; e2e `TS-0162` | The 409 of a new payment is empty and an edit is not refused |
| Scenario 7 | `AgreedBudgetItemsPgIntegrationTest`: 2 statuses × every path (items API add, value, percentage, type, move in, move out, delete; template load; catalogue add); total read before and after | All are accepted |
| Scenario 8 | Same class: note, name and reason | It passes today: it guards against a rule that is too wide |
| Scenario 9 | Same class: reopen, change, approve, then a refused change; also a `PUT` without a status; e2e `TS-0163` | The last change is accepted |
| Scenario 10 | `BudgetMoneyConcurrencyPgIntegrationTest`, both orders, forced by holding the lock in one transaction | The change lands after the approval |
| Scenario 11 | `BudgetBelowPaidPgIntegrationTest`: value, percentage, type, removal and move | The total falls to 700 |
| Scenario 12 | Same class: document cost lowered and cleared, document moved and deleted, procedure relinked and deleted, complete case with another budget | All are accepted |
| Scenario 13 | `BudgetMoneyConcurrencyPgIntegrationTest`, both orders | Both are accepted |
| Scenario 14 | `BudgetDeletionPgIntegrationTest`; the same for a person who holds the budget | The payment is deleted |
| Scenario 15 | Same class | It passes today: it guards against a regression |
| Scenario 16 | `BudgetMoneyConcurrencyPgIntegrationTest`, both orders | An accepted payment is gone |
| Scenario 17 | `BudgetTotalOrderPgIntegrationTest`: the first item updated before reading, so it is stored last | The total is 1110 |
| Scenario 18 | `BudgetFiguresAgreePgIntegrationTest`: summary, case summary and PDF text for no items, discount, percentage, document costs, partly paid and overpaid | The order case differs; the others guard |
| Scenario 19 | `budgets-page-actions.test.tsx`: five statuses × two languages; `budget-status.test.ts`; e2e `TS-0163` | The controls are offered |
| Scenario 20 | `BudgetRefusalLogPgIntegrationTest`: one refusal per rule and path, whole log captured, one line with the id and the rule, none with the amounts or the name used | Amounts are logged |

The rules alone are in `BudgetMoneyRulesTest`: every status pair, before and after, for the agreed rule, and generated
amounts with a fixed seed for the limits, zero and one cent either side included. `BudgetWritePathsArchitectureTest`
fails and names the class when a new class writes an item, a procedure link, a document cost or a budget without the
guard; a bad sample must be caught.

Existing tests change only where they name the old exception or the empty body: `PaymentUseCaseTest`,
`PaymentUseCaseIntegrationTest`, `PaymentControllerTest` and `ProcessPaymentServiceTest`. No assertion is weakened.
`BudgetDeleteCascadeIntegrationTest` deletes through the repository and stays as it is.

The factory's gates run the suites and the full system with e2e. The build runs only the tests of the files it touches.

## Traceability

- Issue #2616 → CU15, CU45, CU71 → scenarios 1 to 20 → the tests above → commit and pull request made by the factory →
  e2e report.
- Specifications changed by the delta: `pago-limite-saldo-pendiente`, `descuentos-recargos-presupuesto`,
  `costos-documentos-presupuesto`, `presupuesto-tramite-relation`, `presupuesto-catalogo-items`,
  `presupuesto-from-template`, `item-servererror-errorresponse` and `api-error-toasts`. New: `presupuesto-reglas-dinero`.
- Decision: ADR-039. Threats T1 to T6 → scenarios 4, 5, 7, 12, 14, 16 and 20.
- E2e: `TS-0162` → CU15; `TS-0163` → CU45 and CU71.
- Order: `notaire` pins `notaire-testing` by commit. That repository merges first and the pin moves after it.
- Rollback: deploy the previous images. No data or schema changes, so nothing is undone in the database.

## Decision

**Chosen:** a row lock on the budget, taken first by every money write, and one guard that compares the budget before
and after the write. A new kind of change is then judged by its effect, not by a list of fields. It is recorded as
ADR-039 with its context, options and consequences.

| Not chosen | Reason |
|---|---|
| Optimistic lock on the budget's version, with a retry | A payment does not change the budget row, so each one would have to bump the version. Eight at once would end in retries or in a 409 with the wrong reason |
| `SERIALIZABLE` transactions | Failures appear at commit and need a retry on every path; one path left out breaks the guarantee in silence |
| A database trigger or a stored total | The total compounds percentages over items and adds document costs. The rule would live twice, and it needs a migration |
| A check in each controller | About ten paths today, and the next one forgets |
| Take the delete cascade off payments | The foreign key would also protect them, but the answer would be a general conflict, and an existing specification and its test ask for the cascade. The guard gives the reason |
| Messages translated by the server | It has no language handling today; a stable code keeps texts in the frontend |

## Threats

| Id | Threat | Control | Proof |
|---|---|---|---|
| T1 | Requests sent together pass a limit that each one respects alone | One lock per budget, figures read after it | Scenarios 4, 5, 10, 13, 16 |
| T2 | The rule is avoided through another path: moving an item, a complete-case update, a document moved, a `PUT` without a status, deleting the person | One guard on every path, and an architecture test that names a new writer | Scenarios 7, 9, 12, 14 |
| T3 | Payments disappear with their budget, and with them the proof of what was collected | Deletion refused while a payment exists | Scenarios 14, 16 |
| T4 | Amounts, names or notes reach the log (SR-08 is about the same data) | Fixed sentences without amounts; two fields in the log line | Scenario 20 |
| T5 | Two writes wait for each other for ever | Ids collected first and locked in ascending order | A test that moves items between two budgets in both directions at once |
| T6 | A signed-in user slows others down by many writes on one budget (AT-6) | Short transactions without outside calls; the existing API quota | Remaining risk, below |

The change opens no route and changes no permission.

Remaining risks:

- A write waits while another one on the same budget runs. No lock timeout is set today and none is added.
- A user can still reopen a budget, change it and approve it again. That is asked for; the audit record shows who did.
- Someone with direct access to the database is not bound by these rules.

## Write set

Paths without a prefix are in `notaire`; the others name their repository.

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
- `notaire-testing/e2e/tests/**`
- `notaire-testing/docs/test-specs/**`
- `notaire-testing/COMPATIBILITY.md`

## Open questions

- [not blocking] May the total of an agreed budget still rise through a document cost or a linked procedure? The
  criteria fix only its items. Default: yes, and it may fall as long as it stays at or above what is paid.
- [not blocking] A budget without items is worth its property amount. Is that amount fixed once it is agreed? Default:
  yes, because it is the agreed total; the budgets page shows the same reason when it is refused.
- [not blocking] Does RECHAZADO reopen a budget? The intent names only BORRADOR and PENDIENTE. Default: a rejected
  budget is not agreed, so its items can change, as today; no order of statuses is added.
- [not blocking] May the name and the reason of an item change on an agreed budget, as its note may? Default: yes, the
  total does not move.
- [not blocking] Deleting a person deletes their budgets. Default: refused with the same 409 when one of them has a
  payment; otherwise as today.
- [not blocking] Who moves the pin of `notaire-testing` in `playwright-e2e.yml` after that repository is merged? Until
  then the pull request in `notaire` runs the older suite, without `TS-0162` and `TS-0163`.
