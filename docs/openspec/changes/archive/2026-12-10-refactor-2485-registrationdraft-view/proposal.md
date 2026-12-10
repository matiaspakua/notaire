# Registration-draft ports speak a domain view

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2485 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/refactor-2485-registrationdraft-de2d` |
| Gate 1 status | passed |

## Objetivo

Registration-draft ports return `DtoRegistrationDraft`. They should return a domain view. The HTTP JSON stays the same document. This is the last #2485 context.

## What Changes

- Add `RegistrationDraftView`.
- Application registration-draft types use that view.
- The controller and the persistence adapter that already depend on the DTO convert at the edge.
- Remove the three application R8 lines for that DTO.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Ports speak domain types, never a web DTO | ADR-030, #2485 | Made explicit |
| Registration-draft JSON stays the existing document | existing clients | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | registration-draft port types |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: none
- Endpoints: registration-draft routes still serialize `DtoRegistrationDraft`
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `backend-api/src/main/java/com/licensis/notaire/domain/registrationdraft/RegistrationDraftView.java`
- `backend-api/src/main/java/com/licensis/notaire/application/**/registrationdraft/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/**/registrationdraft/**`
- `backend-api/src/test/**`
- `backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/refactor-2485-registrationdraft-view/**`

### Architecture review

Follows ADR-030. R8 shrinks. No new class outside `dto` gains a dependency on `dto`.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| SAD and TEST-PLAN facts blocks | regenerated counts |
| `CHANGELOG.md` | n/a - not user visible |

## Out of Scope

- none for #2485. This closes the last context.
