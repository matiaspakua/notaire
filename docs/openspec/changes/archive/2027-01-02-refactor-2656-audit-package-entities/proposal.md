# The audit package no longer uses the old business entities

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2656 |
| Use Case | CU76 |
| Branch | `factory/NOTA-26` |
| Gate 1 status | passed |

## Objetivo

`AuditAspect` still uses `business.User`, `business.AuditRecord` and the old
`UserRepository`. That tie makes every later move of the shared model a risk to
the legal audit trail. This change cuts the tie for the audit package and keeps
the records and the API answers the same. It refers to #2351, which stays open.

## What Changes

- `AuditAspect` looks users up through `UserCatalogPort` and works with
  `domain.user.User`. The lookup stays: all users, name compared without regard
  to capital letters, first match.
- `AuditRecordService.save(AuditRecord)` becomes
  `record(module, operationDetail, date, userId)`. The service builds the entity
  and keeps `@Transactional(propagation = REQUIRES_NEW)`.
- A new test, `AuditPackageLegacyEntityTest`, refuses the old entities and
  repositories in the audit package, with no exception list.
- The R8 list loses its three `AuditAspect` lines, from 460 to 457, by the
  shrink command.
- The permanent specification `hexagon-architecture-guard` gains the audit
  package rule.

No **BREAKING** change: the API, screens and database stay as they are.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| The audit package uses no old business entity or repository | CU76, #2351, #2656 | New |
| An audit record still names the stored user, module, detail and time | CU23, ADR-013 | Unchanged |
| A failed audit never changes the answer of the operation | ADR-013 | Unchanged |
| The audit write opens its own transaction | #1635 | Unchanged |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- `hexagon-architecture-guard`: the audit package uses no old entity or
  repository, with no exceptions.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | `AuditAspect` and `AuditRecordService`; new and adapted tests |
| `frontend` | no | none |
| `frontend-swing` | no | none |
| `infra` / observability | no | none |
| CI/CD (`.github/workflows`) | no | none |

### Surface area

- Entities: none moved. The persistence adapter still uses `Person`, `User` and `AuditRecord`.
- Endpoints: none. The audit JSON stays the same.
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `backend-api/src/main/java/com/licensis/notaire/audit/AuditAspect.java`
- `backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence/audit/AuditRecordService.java`
- `backend-api/src/test/java/com/licensis/notaire/architecture/AuditPackageLegacyEntityTest.java`
- `backend-api/src/test/java/com/licensis/notaire/unit/AuditAspectTest.java`
- `backend-api/src/test/java/com/licensis/notaire/unit/AuditPersonalDataReadTest.java`
- `backend-api/src/test/java/com/licensis/notaire/unit/AuditRecordServiceTest.java`
- `backend-api/src/test/java/com/licensis/notaire/service/unit/AuditRecordServiceTest.java`
- `backend-api/src/test/java/com/licensis/notaire/integration/AuditFlowIntegrationTest.java`
- `backend-api/src/test/java/com/licensis/notaire/integration/AuditLogUserDateFilterIntegrationTest.java`
- `backend-api/src/test/java/com/licensis/notaire/integration/AuditPersonalDataReadPgIntegrationTest.java`
- `backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt`
- `architecture/likec4/scripts/model.test.mjs`
- `architecture/likec4/src/facts.c4`
- `architecture/likec4/generated/**`
- `github-page/lib/architecture-model.json`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/specs/hexagon-architecture-guard/spec.md`
- `docs/openspec/changes/audit-package-without-old-entities.md`
- `docs/openspec/changes/refactor-2656-audit-package-entities/**`
- `docs/openspec/changes/archive/*-refactor-2656-audit-package-entities/**`
- `CHANGELOG.md`

### Architecture review

This applies ADR-030 and ADR-013 and adds no component or contract, so no new
ADR is due. Ports speak domain types. The persistence adapter may keep the old
entities.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/openspec/specs/hexagon-architecture-guard/spec.md` | The audit package uses no old entity or repository |
| `docs/200-architecture/201-SAD/sad.md` | Generated counts |
| `docs/300-development/303-testing/TEST-PLAN.md` | Generated counts |
| `CHANGELOG.md` | Changed entry, `Refs #2351`, `Refs #2656` |

## Out of Scope

- The persistence adapter of audit keeps using Person, User and AuditRecord (#2351).
- Report builders of `adapter.out.report` (#2351).
- Start-up data of `DataInitializer` (#2351).
- One rule that refuses the old business package everywhere outside persistence (#2351).
- Moving User and AuditRecord into their persistence adapters (#2348, #2486).
- Taking the audit answer classes out of the old dto package (#2350).
- Any change to what is audited (NOTA-8, #2618).
