# Audit ports speak a domain view

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2485 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/refactor-2485-audit-de2d` |
| Gate 1 status | passed |

## Objetivo

The audit ports and use case return `dto.DtoAuditRecord`. They should return a domain view. The HTTP JSON stays the same document.

## What Changes

- Add `domain.audit.AuditRecordView`.
- Ports and the query use case return that view.
- The web adapter converts the view back to `DtoAuditRecord` before writing the response.
- Remove the three R8 lines for the application types. Adapters that already depended on the DTO keep those lines.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Ports speak domain types, never a web DTO | ADR-030, #2485 | Made explicit |
| Audit JSON keys stay `idAuditRecord`, `module`, `operationDetail`, `users` | CU23 | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none. `skip_specs: true`. The HTTP document does not change.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | audit port types |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: none
- Endpoints: `GET /api/v1/audit-log` still serializes `DtoAuditRecord`
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `backend-api/src/main/java/com/licensis/notaire/domain/audit/**`
- `backend-api/src/main/java/com/licensis/notaire/application/**/audit/**`
- `backend-api/src/main/java/com/licensis/notaire/adapter/**/audit/**`
- `backend-api/src/test/java/com/licensis/notaire/unit/Audit*.java`
- `backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/refactor-2485-audit-view/**`

### Architecture review

Follows ADR-030. No new ADR. R8 shrinks by the three application lines.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/201-SAD/sad.md` | generated facts block |
| `docs/300-development/303-testing/TEST-PLAN.md` | the same block |
| `CHANGELOG.md` | n/a - not user visible |

## Out of Scope

- testimony, procedure, management, history, concept, registrationdraft
- Moving `business` entities (#2348, #2486)
