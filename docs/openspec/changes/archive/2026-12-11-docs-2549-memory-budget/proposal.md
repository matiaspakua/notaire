# Name which process the CU74 300 MB line applies to

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2549 |
| Use Case | CU-74 — Performance and Caching Strategy |
| Branch | `cursor/docs-2549-memory-budget-de2d` |
| Gate 1 status | passed |

## Objetivo

The 2026-12-06 API sample is 674.1 MiB RSS. CU74 said 300 MB per process. ADR-035 says which process each number applies to, and the use case follows it. No new measurement is taken.

## What Changes

- CU74 step 3, requirement #70, and the SRS memory paragraph.
- ADR-035 and `docs/tests/test_memory_budget.py`.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| 300 MB binds a process on the notary's computer | #70, #88, #89 | Made explicit |
| The API is bounded by the 1024 MiB container limit | docker-compose memory limit, #2549 | Made explicit |

## Capabilities

### New Capabilities

- none

### Modified Capabilities

- none

## Impact Analysis

### Módulos afectados

| Module | Affected | Why |
|--------|----------|-----|
| docs | yes | CU74, the catalog, ADR-035 |

## Documentation Impact

- `docs/100-business/102-use-cases/CU74 – Performance and Caching Strategy.md`
- `docs/100-business/101-requirements/requerimientos.csv`
- `docs/100-business/101-requirements/SRS - Especificacion de Requerimientos.md`
- `docs/200-architecture/202-ADR/ADR-035-api-memory-budget.md`
- `CHANGELOG.md`
