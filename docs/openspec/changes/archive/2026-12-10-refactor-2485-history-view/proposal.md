# History ports speak the domain history view

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2485 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/refactor-2485-history-de2d` |
| Gate 1 status | passed |

## Objetivo

History ports return `DtoHistorySummary`. They should return the existing `HistorySummaryView`. The HTTP JSON stays the same document.

## What Changes

- Application history types use `domain.history.HistorySummaryView`.
- The history controller and persistence adapter, which already depend on the DTO, convert at the edge.
- Remove the three application R8 lines for `DtoHistorySummary`.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Ports speak domain types, never a web DTO | ADR-030, #2485 | Made explicit |
| History JSON stays the existing document | existing clients | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | history port types |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: none
- Endpoints: history routes still serialize `DtoHistorySummary`
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `backend-api/src/main/java/com/licensis/notaire/application/**/history/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/**/history/**`
- `backend-api/src/test/**`
- `backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/refactor-2485-history-view/**`

### Architecture review

Follows ADR-030. R8 shrinks. No new class outside `dto` gains a dependency on `dto`.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| SAD and TEST-PLAN facts blocks | regenerated counts |
| `CHANGELOG.md` | n/a - not user visible |

## Out of Scope

- concept, registrationdraft
- a second history view; this slice reuses `HistorySummaryView`
