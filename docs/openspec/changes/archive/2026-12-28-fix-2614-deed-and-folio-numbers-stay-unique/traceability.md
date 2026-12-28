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
| Issue | #2614 | open |
| Use Case | CU28; CU81; CU86; CU87 | exists |
| Specification | `docs/openspec/changes/fix-2614-deed-and-folio-numbers-stay-unique/` | Gate 1 draft |
| Branch | `factory/NOTA-4` | created by the factory |
| Tasks | `tasks.md` | Gate 1 written; implementation pending |
| Commits | — | pending |
| Pull Request | — | pending |
| CI run | — | pending |
| Merge commit | — | pending |
| Release / tag | — | pending |
| Smoke test | — | pending |

## Requirement coverage

| Scenario (Acceptance Criterion) | Test | Status |
|---------------------------------|------|--------|
| Twenty equal deed numbers at once | `ProtocolNumberConcurrencyPgIntegrationTest` | pending |
| Other paths that would repeat a taken deed number | `DeedNumberTakenPgIntegrationTest` | pending |
| Database refuses a duplicate deed number | `ProtocolNumberSchemaPgIntegrationTest` | pending |
| Twenty equal folio numbers at once | `ProtocolNumberConcurrencyPgIntegrationTest` | pending |
| Same deed number for another notary, year or protocol | `DeedNumberTakenPgIntegrationTest` | pending |
| Gap without justification still 400 | `DeedNumberTakenPgIntegrationTest` | pending |
| Two deeds ask for one free folio at once | `ProtocolNumberConcurrencyPgIntegrationTest` | pending |
| Folio of deed A is not given to deed B | `FolioLinkPgIntegrationTest` | pending |
| Missing folio stores no deed | `FolioLinkPgIntegrationTest` | pending |
| Linked folio is in use and cannot be deleted | `FolioUseCasesTest`; `FolioLinkPgIntegrationTest` | pending |
| Delete and link at the same time | `ProtocolNumberConcurrencyPgIntegrationTest` | pending |
| Old form without the deed keeps the link | `FolioLinkPgIntegrationTest` | pending |
| Twenty auxiliary starts get consecutive numbers | `ProtocolNumberConcurrencyPgIntegrationTest` | pending |
| Failed start gives the number back | `AuxiliaryNumberPgIntegrationTest` | pending |
| Migration stops on duplicates | `ProtocolNumberMigrationGuardIntegrationTest` | pending |
| Clean migration and rollback keep every row | `ProtocolNumberMigrationGuardIntegrationTest` | pending |
| Pre-upgrade check lists the same rows | `ProtocolNumberMigrationGuardIntegrationTest` | pending |
| Refusal names the number and is logged | `ProtocolNumberRefusalPgIntegrationTest` | pending |
| Page shows the reason and keeps typed data | `deeds-page-actions.test.tsx`; `TS-0164`; `TS-0165` | pending |
| Number already used | `DeedNumberTakenPgIntegrationTest` | pending |
| Folio already linked to another deed | `FolioLinkPgIntegrationTest` | pending |
| Utilizado cannot be modified or deleted except same-deed re-save | `FolioUseCasesTest` | pending |
| in-use endpoint reports a linked folio | `FolioUseCasesTest`; `FolioLinkPgIntegrationTest` | pending |
| Database refuses a duplicate folio number | `ProtocolNumberSchemaPgIntegrationTest` | pending |
| Taken auxiliary folio answers 409 | `FolioLinkPgIntegrationTest` | pending |

## Permanent documentation updated

| Document | Updated | Commit |
|----------|---------|--------|
| `docs/200-architecture/202-ADR/ADR-041-protocol-number-rules.md` | no | pending |
| `docs/200-architecture/202-ADR/README.md` | no | pending |
| `docs/200-architecture/205-data-model/Diccionario de Datos.md` | no | pending |
| `docs/200-architecture/206-security/THREAT-MODEL-SYSTEM.md` | no | pending |
| `docs/200-architecture/209-deployment/PROTOCOL-NUMBERS-UPGRADE.md` | no | pending |
| `docs/200-architecture/209-deployment/README.md` | no | pending |
| `docs/100-business/102-use-cases/CU28 – Ingresar nuevos folios.md` | no | pending |
| `docs/100-business/102-use-cases/CU81 – Gestión de Trámites en Protocolo Auxiliar.md` | no | pending |
| `docs/100-business/102-use-cases/CU86 – Controlar Numeración Correlativa de Escrituras.md` | no | pending |
| `docs/100-business/102-use-cases/CU87 – Vincular Escritura a Folio y Copia a Testimonio.md` | no | pending |
| `docs/300-development/303-testing/E2E-TEST-MAPPING.md` | no | pending |
| `CHANGELOG.md` | no | pending |

## Gate log

| Gate | Condition | Passed | Evidence |
|------|-----------|--------|----------|
| 1 | Issue + Specification + Acceptance Criteria | pending | this change folder |
| 2 | Failing tests written, test cases designed | pending | Red stage of NOTA-4 |
| 3 | Suite green, coverage held, docs updated | pending | factory gates |
| 4 | CI green, review approved, no conflicts | pending | |
| 5 | Deployed, smoke test passed, Issue closed | pending | |

## Exceptions

None.
