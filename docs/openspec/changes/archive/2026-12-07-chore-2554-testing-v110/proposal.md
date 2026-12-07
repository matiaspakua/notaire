# Pin de los workflows de testing a testing-v1.1.0

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2554 |
| Use Case | CU-77 |
| Branch | `cursor/pin-testing-v1-1-0-de2d` |
| Gate 1 status | passed |

## Objetivo

Los callers de E2E y database V&V siguen en `testing-v1.0.2` (`1d7e6a19c99eff084b76b068f4a9c7bb6197168b`). El tag `testing-v1.1.0` ya existe y pela a `769896822a658bd5d87a8b0b91054977ca617a6c`, que incluye TS-0160.

## What Changes

- `playwright-e2e.yml` y `database-vv.yml` usan ese SHA en `uses` y en `testing-ref`.
- El README de `testing/`, AGENTS, README, el contrato multi-equipo y Pages nombran `testing-v1.1.0`.
- `testing-fleet-facts.json` cuenta 108 specs `*.spec.ts` en ese tag.
- No se reabre #2545. El arreglo ya está en `main` por #2553.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| E2E y database V&V se invocan por un SHA fijo del repo de QA, ahora el de `testing-v1.1.0` | CU-77; spec `testing-reusable-workflows` | Made explicit |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- Ninguna. El requisito vigente ya exige un SHA fijo, no un tag concreto. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | yes | SHA de los dos callers |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno. OpenAPI no cambia.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna.
- Dependencies: el pin de notaire-testing. No hay dependencia Maven ni npm nueva.

### Write set

- `.github/workflows/playwright-e2e.yml`
- `.github/workflows/database-vv.yml`
- `testing/README.md`
- `AGENTS.md`
- `README.md`
- `CHANGELOG.md`
- `docs/300-development/MULTI-TEAM-CONTRACT.md`
- `github-page/lib/docs-content.ts`
- `github-page/lib/testing-fleet-facts.json`
- `github-page/app/docs/testing/page.tsx`
- `workspace/tests/test_testing_workflow_pin.py`
- `docs/openspec/changes/chore-2554-testing-v110/**`

### Architecture review

Mismo patrón de workflows reutilizables (#2514). No hace falta un ADR. `AGENTS.md` es ruta del owner: este PR no lo fusiona el worker.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `AGENTS.md` | pin `testing-v1.1.0` y el SHA |
| `README.md` | el mismo pin |
| `docs/300-development/MULTI-TEAM-CONTRACT.md` | fila QA |
| `testing/README.md` | ejemplo de callers |
| `github-page/lib/docs-content.ts` | pin visible |
| `github-page/lib/testing-fleet-facts.json` | pin y 108 specs |
| `github-page/app/docs/testing/page.tsx` | tag y enlace al árbol |
| `CHANGELOG.md` | entrada en `[Unreleased]` |

## Out of Scope

- Reabrir #2545. TS-0160 solo se ejecuta para comprobar que el tag lo trae y que pasa contra `main`.
- Reescribir el archivo histórico `docs/plan.d/maintenance/2026-12-05-ci-submodules-v1-0-2-pins.md` ni el OpenSpec archivado de #2551.
