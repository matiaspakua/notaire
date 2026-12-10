# Item port speaks a domain type

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2485 |
| Use Case | CU-76 — Quality Assurance and Testing Infrastructure |
| Branch | `cursor/refactor-2485-item-type-de2d` |
| Gate 1 status | passed |

## Objetivo

The item outbound port typed its views with `dto.TypeItem`. That is the one application file in the item context that still speaks a legacy web DTO. The enum moves to the domain and keeps the stored names.

## What Changes

- Move `TypeItem` from `com.licensis.notaire.dto` to `com.licensis.notaire.domain.item`.
- Point the item port, the JPA item, the web adapter and the report at that enum.
- Remove the six R8 baseline lines that named `dto.TypeItem`. The generated facts block follows the file.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| Ports speak domain types, never a web DTO | ADR-030, #2485 | Made explicit |
| Item type codes stay `NORMAL`, `DESCUENTO`, `RECARGO` | CU45, CU71 | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none. `skip_specs: true`. The wire values do not change.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | yes | enum package and imports |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: `Item.type` still `@Enumerated(EnumType.STRING)` with the same constants
- Endpoints: none. The JSON values stay the enum names
- Database (Flyway `V{n}`): none
- Configuration / `.env`: none
- Dependencies: none

### Write set

- `backend-api/src/main/java/com/licensis/notaire/domain/item/TypeItem.java`
- `backend-api/src/main/java/com/licensis/notaire/dto/TypeItem.java`
- `backend-api/src/main/java/com/licensis/notaire/**/*.java`
- `backend-api/src/test/**/*.java`
- `backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt`
- `docs/200-architecture/201-SAD/sad.md`
- `docs/300-development/303-testing/TEST-PLAN.md`
- `docs/openspec/changes/refactor-2485-item-type/**`

### Architecture review

Follows ADR-030. No new ADR. R8 shrinks by six lines.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/201-SAD/sad.md` | the generated facts block (domain contexts 20, R8 lines 646) |
| `docs/300-development/303-testing/TEST-PLAN.md` | the same block |
| `CHANGELOG.md` | n/a - not user visible |

## Out of Scope

- The other seven contexts on #2485.
- Moving `business` entities (#2348, #2486).
