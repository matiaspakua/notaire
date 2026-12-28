> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md) — §6 Quality Gates,
> §7 Testing Rules, §11 Release Rules.

## Context

The backend reads a deed number or a folio, decides, then writes. The database has no uniqueness rule of its own. `linkFolio` overwrites a taken folio and ignores a missing one. `isInUse` reads only the status text. The next auxiliary number is the highest plus one, read without a lock.

## Goals / Non-Goals

**Goals:**

- The database refuses a repeated deed or folio number in one notary, year and protocol.
- A folio is taken only while it is free; a refused write stores no deed.
- A linked folio stays with its deed and cannot be deleted.
- Auxiliary starts at once get consecutive numbers.
- A refusal names the number or folio; the pages show it and keep typed data.

**Non-Goals:**

- Correcting duplicates that already exist.
- Automatic principal deed numbers.
- Signed deeds, outdated screens, releasing a folio, multi-folio edits.

## Decisions

Chosen: rules in PostgreSQL over copies that PostgreSQL itself keeps true, and one guard that locks the notary first. Recorded as ADR-041.

Not chosen:

- Only a lock in the application.
- Only database rules, with no named refusal.
- A plain unique index on deed numbers.
- Notary, year and protocol as columns of `deeds`.
- A table of claimed numbers kept by triggers.
- A trigger that looks for duplicates.
- A sequence for auxiliary numbers.
- `SERIALIZABLE` transactions.

## Riesgos / Trade-offs

- A write waits while another one of the same notary runs. No lock timeout is added.
- An owner of the database can still drop the rules.
- `btree_gist` must be allowed on a managed database; the operator page says how to check.
- V56 blocks writes on three tables while it runs. Upgrade outside office hours.
- H2 has none of the V56 rules. Without Docker the PostgreSQL tests are skipped, and a skip is not a pass.

## Testing Strategy

Each test is written first and seen to fail for the reason given. Tests named `*PgIntegrationTest` or `*MigrationGuardIntegrationTest` run on PostgreSQL with Flyway in Docker.

| Scenario (spec) | Test level | Test class / file |
|-----------------|------------|-------------------|
| Twenty equal deed numbers at once | integration | `ProtocolNumberConcurrencyPgIntegrationTest` |
| Other paths that would repeat a taken deed number | integration | `DeedNumberTakenPgIntegrationTest` |
| Database refuses a duplicate deed or folio number | integration | `ProtocolNumberSchemaPgIntegrationTest`; `90_protocol_numbers.sql` |
| Twenty equal folio numbers at once | integration | `ProtocolNumberConcurrencyPgIntegrationTest` |
| Same number for another notary, year or protocol | integration | `DeedNumberTakenPgIntegrationTest` |
| Gap without justification still 400 | integration | `DeedNumberTakenPgIntegrationTest` |
| Two deeds ask for one free folio at once | integration | `ProtocolNumberConcurrencyPgIntegrationTest` |
| Folio of deed A is not given to deed B | integration | `FolioLinkPgIntegrationTest` |
| Missing folio stores no deed | integration | `FolioLinkPgIntegrationTest` |
| Linked folio is in use and cannot be deleted | unit / integration | `FolioUseCasesTest`; `FolioLinkPgIntegrationTest` |
| Delete and link at the same time | integration | `ProtocolNumberConcurrencyPgIntegrationTest` |
| Old form without the deed keeps the link | integration | `FolioLinkPgIntegrationTest` |
| Twenty auxiliary starts get consecutive numbers | integration | `ProtocolNumberConcurrencyPgIntegrationTest` |
| Failed start gives the number back | integration | `AuxiliaryNumberPgIntegrationTest` |
| Migration stops on duplicates | integration | `ProtocolNumberMigrationGuardIntegrationTest` |
| Clean migration and rollback keep every row | integration | `ProtocolNumberMigrationGuardIntegrationTest` |
| Pre-upgrade check lists the same rows | integration | `ProtocolNumberMigrationGuardIntegrationTest` |
| Refusal names the number and is logged | integration | `ProtocolNumberRefusalPgIntegrationTest`; `GlobalExceptionHandlerProtocolNumberTest` |
| Page shows the reason and keeps typed data | unit / E2E | `deeds-page-actions.test.tsx`; `folios-page-actions.test.tsx`; `auxiliary-protocol-page.test.tsx`; `TS-0164`; `TS-0165` |

- New unit tests: `FolioUseCasesTest` (linked folio in use), `ProtocolNumberWritePathsArchitectureTest`, `GlobalExceptionHandlerProtocolNumberTest`
- New integration tests: the `*PgIntegrationTest` and `*MigrationGuardIntegrationTest` classes above
- Coverage impact: new classes are covered by the tests named here; the JaCoCo floor only rises

## Regression Strategy

- Existing tests affected: `AuxiliaryProtocolServiceTest`, both `DeedServiceTest`, `FolioUseCasesTest`, `FolioExceptionHandlerTest`, `AuxiliaryProtocolStartDeedControllerTest` — they named a removed class, expected 400 for a linked auxiliary folio, or repeated a number the rule now refuses. Data gets different numbers; assertions are not weakened.
- Full suite command: `mvn verify -pl backend-api`
- HTTP/Bruno API suite: `cd backend-api/api-test && npx @usebruno/cli run --env Development`
- Legacy paths at risk: none; `frontend-swing` is retired

## Playwright Strategy

- Specs to add/update under `$NOTAIRE_TESTING_ROOT/e2e/tests/`: `TS-0164-deed-number-or-folio-taken.spec.ts`, `TS-0165-folio-and-auxiliary-refusals.spec.ts`
- Golden path covered: a taken deed number or folio is refused; the typed data stays; the corrected save succeeds
- Edge / error paths covered: repeated folio number; auxiliary folio taken meanwhile; linked folio offers no delete
- Viewports: 320px (mobile) / 768px (tablet) / 1024px (desktop)
- Command: `cd "$NOTAIRE_TESTING_ROOT/e2e" && npx playwright test` (`BASE_URL` defaults to `http://localhost:3000`)

## Deployment Strategy

- Flyway migration required: yes (`V56__protocol_number_rules.sql`)
- Deployment order / coupling: `notaire-testing` merges first; `notaire` pins that commit after. Run the pre-upgrade check, then migrate, then deploy the new images.
- Configuration or `.env` keys to add: none
- Feature flag: no
- Smoke test after deploy (Gate 5): create two deeds with the same number on two free folios of one notary; the second answers 409 and names the number

## Rollback Strategy

- Revert safe: yes for the images. The previous backend runs on the new schema, because the trigger fills the new columns.
- Database rollback: `R56__protocol_number_rules.sql` removes the rules and keeps every row
- Data written under the new behavior after revert: unique numbers stay unique; without the rules a later write can repeat them
- Blast radius if rollback is delayed: refusals stay; stored rows stay as they were accepted

## Migration Plan

1. Run `backend-api/tools/check-protocol-numbers.sql`. If it lists rows, stop and correct them outside this change.
2. Apply V56 outside office hours.
3. Deploy the new images.
4. `R56` is needed only to remove the rules.

## Open Questions

- Auxiliary numbers: default is per notary and year.
- A gap at link time is not justified; the gap rule applies where it does today.
- `Utilizado` without a deed is in use.
- Status stays as it is; "in use" no longer depends on it.
- A deed with several folios still fails to edit.
- Who moves the `notaire-testing` pin after that repository is merged.
