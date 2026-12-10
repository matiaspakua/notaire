# Testimony ports speak domain views

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2485 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/refactor-2485-testimony-de2d` |
| Gate 1 status | passed |

## Objetivo

Testimony ports and use cases return `DtoTestimony` and `DtoTestimonyMovement`. They should return domain views. The HTTP JSON stays the same document.

## What Changes

- Add `TestimonyView` and `TestimonyMovementView`.
- Application testimony types use those views.
- Adapters that already depend on the DTOs convert at the edge.
- Remove the application R8 lines for those DTOs.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Ports speak domain types, never a web DTO | ADR-030, #2485 | Made explicit |
| Testimony JSON stays the existing document | existing clients | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | testimony port types |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: none
- Endpoints: testimony routes still serialize the existing DTOs
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `backend-api/src/main/java/com/licensis/notaire/domain/testimony/TestimonyView.java`
- `backend-api/src/main/java/com/licensis/notaire/domain/testimony/TestimonyMovementView.java`
- `backend-api/src/main/java/com/licensis/notaire/application/**/testimony/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/**/testimony/**`
- `backend-api/src/test/**`
- `backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/refactor-2485-testimony-view/**`

### Architecture review

Follows ADR-030. R8 shrinks. No new class outside `dto` gains a dependency on `dto`.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| SAD and TEST-PLAN facts blocks | regenerated counts |
| `CHANGELOG.md` | n/a - not user visible |

## Out of Scope

- procedure, management, history, concept, registrationdraft
