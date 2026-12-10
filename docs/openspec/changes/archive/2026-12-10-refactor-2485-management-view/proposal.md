# Management ports speak domain views

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2485 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/refactor-2485-management-de2d` |
| Gate 1 status | passed |

## Objetivo

Management ports return `DtoManagementSummary`, `DtoManagementCaseSummary`, `DtoManagementFinancialSummary`, and `DtoHistorySummary`. They should return domain views. The HTTP JSON stays the same document.

## What Changes

- Add `ManagementSummaryView`, `ManagementCaseSummaryView`, `ManagementFinancialSummaryView`, and `HistorySummaryView`.
- Application management types use those views. History ports keep `DtoHistorySummary` until the history slice, and will reuse `HistorySummaryView`.
- Adapters and controllers that already depend on the DTOs convert at the edge.
- Remove the twelve application R8 lines for those DTOs.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Ports speak domain types, never a web DTO | ADR-030, #2485 | Made explicit |
| Management JSON stays the existing document | existing clients | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | management port types |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: none
- Endpoints: management routes still serialize the existing DTOs
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `backend-api/src/main/java/com/licensis/notaire/domain/management/*View.java`
- `backend-api/src/main/java/com/licensis/notaire/domain/history/HistorySummaryView.java`
- `backend-api/src/main/java/com/licensis/notaire/application/**/management/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/**/management/**`
- `backend-api/src/test/**`
- `backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/refactor-2485-management-view/**`

### Architecture review

Follows ADR-030. R8 shrinks. No new class outside `dto` gains a dependency on `dto`.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| SAD and TEST-PLAN facts blocks | regenerated counts |
| `CHANGELOG.md` | n/a - not user visible |

## Out of Scope

- history, concept, registrationdraft
- history application ports, which still return `DtoHistorySummary`
