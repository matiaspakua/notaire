# HEALTHCHECK en la imagen del frontend

> Governed by [CONSTITUTION.md](../../../../../CONSTITUTION.md). This proposal documents only this change.

| Field | Value |
|-------|-------|
| GitHub Issue | #2548 |
| Use Case | CU-78 |
| Branch | `cursor/fix-2548-frontend-healthcheck-de2d` |
| Gate 1 status | passed |

## Objetivo

Trivy DS-0026 marca `frontend/Dockerfile` porque no tiene `HEALTHCHECK`. Compose ya prueba `wget` contra el puerto 3000.

## What Changes

- La etapa runner declara un `HEALTHCHECK` con el mismo intervalo, timeout, start period y reintentos que compose.

## Reglas de negocio

| Rule | Source | New / Changed / Made explicit |
|------|--------|-------------------------------|
| La imagen del frontend publica una señal de salud | CU-78; #2548 | Made explicit |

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
| `frontend` | yes | instrucción HEALTHCHECK de la imagen |
| `frontend-swing` | no | |
| `infra` / observability | no | |
| CI/CD (`.github/workflows`) | no | |

### Surface area

- Entities: ninguna.
- Endpoints: ninguno.
- Database (Flyway `V{n}`): no.
- Configuration / `.env`: ninguna.
- Dependencies: ninguna. `wget` ya se instala en la imagen.

### Write set

- `frontend/Dockerfile`
- `workspace/tests/test_frontend_image_healthcheck.py`
- `CHANGELOG.md`
- `docs/openspec/changes/fix-2548-frontend-healthcheck/**`

### Architecture review

No hay ADR. El probe es el que compose ya usa.

## Documentation Impact

| Permanent document | What must change |
|--------------------|------------------|
| `CHANGELOG.md` | entrada en `[Unreleased]` |

## Out of Scope

- Renunciar al hallazgo en el registro de seguridad. Se corrige la imagen.
