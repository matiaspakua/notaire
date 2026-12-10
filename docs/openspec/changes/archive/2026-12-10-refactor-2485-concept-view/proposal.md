# Concept ports speak a domain view

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2485 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/refactor-2485-concept-de2d` |
| Gate 1 status | passed |

## Objetivo

Concept ports return `DtoConcept`. They should return a domain view. The HTTP JSON stays the same document.

## What Changes

- Add `ConceptView`.
- Application concept types use that view.
- The controller and the persistence adapter that already depend on the DTO convert at the edge. The caching catalog only delegates, so it drops its DTO import.
- Remove the six R8 lines for those types.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Ports speak domain types, never a web DTO | ADR-030, #2485 | Made explicit |
| Concept JSON stays the existing document | existing clients | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | concept port types |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: none
- Endpoints: concept routes still serialize `DtoConcept`
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `backend-api/src/main/java/com/licensis/notaire/domain/concept/ConceptView.java`
- `backend-api/src/main/java/com/licensis/notaire/application/**/concept/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/**/concept/**`
- `backend-api/src/test/**`
- `backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/refactor-2485-concept-view/**`

### Architecture review

Follows ADR-030. R8 shrinks. No new class outside `dto` gains a dependency on `dto`.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| SAD and TEST-PLAN facts blocks | regenerated counts |
| `CHANGELOG.md` | n/a - not user visible |

## Out of Scope

- registrationdraft
