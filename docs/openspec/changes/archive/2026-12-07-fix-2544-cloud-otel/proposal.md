# OTEL del compose cloud apunta a 127.0.0.1

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2544 |
| Use Case | CU-77 |
| Branch | `cursor/fix-2544-cloud-otel-de2d` |
| Gate 1 status | passed |

## Objetivo

`docker-compose.cloud.yml` usa la red del host. El nombre `devsecops-otel-collector` es DNS del bridge y no resuelve. Las trazas y métricas OTLP no llegan al collector.

## What Changes

- El override fija `OTEL_METRICS_URL`, `OTEL_TRACES_URL` y `OTEL_EXPORTER_OTLP_TRACES_ENDPOINT` en `127.0.0.1:4318`.
- El compose de bridge no cambia.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| En el boot cloud, OTLP sale por localhost:4318 | CU-77; #2544 | Made explicit |

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- Ninguna. `skip_specs: true`.

## Impact Analysis

### Módulos afectados

| Module | Touched | What changes |
|--------|---------|--------------|
| `backend-api` | no | |
| `frontend` | no | |
| `frontend-swing` | no | |
| `infra` / observability | no | el collector sigue en infra |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno. OpenAPI no cambia.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna clave nueva. El override de compose fija las URLs.
- Dependencies: ninguna.

### Write set

- `docker-compose.cloud.yml`
- `workspace/tests/test_cloud_otel_host.py`
- `docs/200-architecture/209-deployment/README.md`
- `CHANGELOG.md`
- `docs/openspec/changes/fix-2544-cloud-otel/**`

### Architecture review

No hay ADR. El bridge sigue con el nombre DNS.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `docs/200-architecture/209-deployment/README.md` | las dos URLs del override cloud |
| `CHANGELOG.md` | `[Unreleased]` |

## Out of Scope

- Publicar el collector. Eso ya lo hace infrastructure con `INFRA_CLOUD=1`.
