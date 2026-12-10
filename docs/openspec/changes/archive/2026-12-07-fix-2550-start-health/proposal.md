# start.sh no sale 1 si el healthcheck del API parpadea antes de Flyway

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents
> **only this change**; permanent documentation remains the single source of truth.

| Field | Value |
|-------|-------|
| GitHub Issue | #2550 |
| Use Case | CU-77 |
| Branch | `cursor/fix-2550-start-health-de2d` |
| Gate 1 status | passed |

## Objetivo

`start.sh` tiene `set -e`. `docker compose up -d` sale 1 cuando el frontend espera `service_healthy` y el API aún no pasó Flyway. El script muere ahí, aunque el wait de `/actuator/health` no haya corrido y el frontend no se haya creado.

## What Changes

- El exit de `up -d --build` se guarda. El loop de actuator decide el exit del script.
- Después de que el API está UP, `up -d frontend` crea el frontend si el primer up lo dejó afuera.
- `start_period` del healthcheck del backend pasa de 90s a 180s, igual que 90 iteraciones × 2s.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| El exit de `start.sh` es el estado final del API, no el primer unhealthy de compose | #2550; CU-77 | Made explicit |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- Ninguna. `skip_specs: true`. No cambia un requisito de producto ya escrito.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | el compose de desarrollo, no el de infra |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna.
- Dependencies: ninguna.

### Write set

- `workspace/stack/start.sh`
- `docker-compose.yml`
- `workspace/tests/test_start_sh_health_wait.py`
- `CHANGELOG.md`
- `docs/openspec/changes/fix-2550-start-health/**`

### Architecture review

El stack de desarrollo sigue igual. No hay ADR.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CHANGELOG.md` | entrada en `[Unreleased]` |

## Out of Scope

- `docker-compose.prod.yml` (otro archivo; `start.sh` usa el compose de desarrollo).
- Arreglar el timeout de red de Flyway en sí (#2550 lo vio en un boot; el script ahora espera el estado final).
